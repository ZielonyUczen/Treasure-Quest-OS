package pl.treasurequest.player;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.File;
import java.io.OutputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/** Pobieranie pakietu do katalogu tymczasowego, weryfikacja SHA-256 i atomowa instalacja. */
final class OfflineDownloader {
    private OfflineDownloader() {}

    interface Source extends OfflinePackageSource {}

    static OfflineManifest inspect(OfflinePackageSource source, AtomicBoolean cancelled) throws OfflineException {
        byte[] bytes;
        try {
            bytes = readLimited(source.open("manifest.json"), OfflineLimits.MAX_MANIFEST_BYTES, "Manifest");
        } catch (IOException e) {
            throw new OfflineException("Nie można pobrać manifestu pakietu", e);
        }
        OfflineManifest manifest;
        try {
            manifest = OfflineManifest.parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        } catch (OfflineException e) {
            throw new OfflineException("Nie można odczytać manifestu pakietu: " + e.getMessage());
        }
        checkCancelled(cancelled);
        return manifest;
    }

    static OfflinePackage install(OfflinePackageSource source, OfflineStore store, AtomicBoolean cancelled,
                                 long nowMillis) throws OfflineException {
        File staging = new File(store.root(), OfflineStore.STAGING + "/" + store.packagesDir().getName()
                + "-" + UUID.randomUUID());
        try {
            byte[] manifestBytes = readLimited(source.open("manifest.json"), OfflineLimits.MAX_MANIFEST_BYTES, "Manifest");
            final OfflineManifest manifest;
            try {
                manifest = OfflineManifest.parse(new String(manifestBytes, java.nio.charset.StandardCharsets.UTF_8));
            } catch (OfflineException e) {
                throw new OfflineException("Nie można odczytać manifestu pakietu: " + e.getMessage());
            }
            checkCancelled(cancelled);
            if (manifest.isExpired(nowMillis))
                throw new OfflineException("Pakiet wygasł (" + manifest.expiresUtc() + ") · nie instaluję");
            if (!store.canInstall(manifest.totalBytes(), nowMillis))
                throw new OfflineException("Brak miejsca lub osiągnięto limit 2 pakietów / 250 MB");

            Files.createDirectories(staging.toPath());
            Files.write(new File(staging, "manifest.json").toPath(), manifestBytes);
            byte[] sums = readLimited(source.open("SHA256SUMS"), 2L * 1024 * 1024, "SHA256SUMS");
            Files.write(new File(staging, "SHA256SUMS").toPath(), sums);
            String manifestSha = Hex.sha256(manifestBytes);
            verifySums(sums, manifest, manifestSha);

            for (OfflineManifest.FileEntry entry : manifest.files) {
                checkCancelled(cancelled);
                downloadEntry(source, staging, entry, cancelled);
            }

            int routeFiles = 0;
            for (OfflineManifest.FileEntry entry : manifest.files) {
                if (!entry.path.startsWith("routes/") || !entry.path.endsWith(".json")) continue;
                routeFiles++;
                String raw = new String(Files.readAllBytes(new File(staging, entry.path).toPath()),
                        java.nio.charset.StandardCharsets.UTF_8);
                PrecomputedRoute.parse(raw); // odrzuca uszkodzoną trasy
            }
            if (routeFiles != manifest.routeCount)
                throw new OfflineException("Liczba tras w pakiecie nie zgadza się z routeCount");

            return store.install(manifest, staging, nowMillis);
        } catch (OfflineCancelledException e) {
            throw e;
        } catch (IOException e) {
            throw new OfflineException("Błąd odczytu lub zapisu pakietu: " + e.getMessage(), e);
        } finally {
            deleteRecursive(staging);
        }
    }

    private static void downloadEntry(OfflinePackageSource source, File staging,
                                     OfflineManifest.FileEntry entry, AtomicBoolean cancelled) throws IOException, OfflineException {
        File target = new File(staging, entry.path);
        if (target.getParentFile() != null) Files.createDirectories(target.getParentFile().toPath());
        MessageDigest md;
        try {
            md = MessageDigest.getInstance("SHA-256");
        } catch (Exception e) {
            throw new OfflineException("SHA-256 niedostępny");
        }
        long total = 0;
        byte[] buf = new byte[16384];
        InputStream in = source.open(entry.path);
        if (cancelled.get()) {
            in.close();
            throw new OfflineCancelledException();
        }
        try (InputStream in2 = in;
             OutputStream out = Files.newOutputStream(target.toPath(),
                     StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
            int n;
            while ((n = in2.read(buf)) != -1) {
                if (cancelled.get()) throw new OfflineCancelledException();
                total += n;
                if (total > entry.bytes)
                    throw new OfflineException("Plik " + entry.path + " jest większy niż w manifeście");
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        }
        if (total != entry.bytes)
            throw new OfflineException("Zły rozmiar pliku " + entry.path + " (oczekiwano " + entry.bytes + ")");
        String sha = Hex.hex(md.digest());
        if (!sha.equals(entry.sha256))
            throw new OfflineException("Zła suma SHA-256 pliku " + entry.path);
    }

    private static void verifySums(byte[] sumsBytes, OfflineManifest manifest, String manifestSha)
            throws IOException, OfflineException {
        java.util.Map<String, String> sums = new java.util.TreeMap<>();
        for (String raw : new String(sumsBytes, java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            int cut = line.indexOf(' ');
            if (cut <= 0) throw new OfflineException("Nieprawidłowy wiersz SHA256SUMS");
            String sha = line.substring(0, cut).trim();
            String path = line.substring(cut + 1).trim();
            while (path.startsWith("*") || path.startsWith(" ")) path = path.substring(1);
            if (!Hex.isSha256(sha)) throw new OfflineException("Nieprawidłowy SHA-256 w SHA256SUMS");
            try {
                OfflineManifest.safePath(path);
            } catch (OfflineException e) {
                throw new OfflineException("Nieprawidłowa ścieżka w SHA256SUMS", e);
            }
            if (sums.put(path, sha) != null) throw new OfflineException("Zduplikowana ścieżka w SHA256SUMS: " + path);
        }

        java.util.Map<String, String> declared = new java.util.TreeMap<>();
        for (OfflineManifest.FileEntry f : manifest.files) declared.put(f.path, f.sha256);

        String actualManifestSha = sums.get("manifest.json");
        if (actualManifestSha == null || !actualManifestSha.equals(manifestSha))
            throw new OfflineException("SHA256SUMS nie pasuje do manifestu");
        for (OfflineManifest.FileEntry f : manifest.files) {
            if (f.path.equals("SHA256SUMS")) continue;
            String sha = sums.get(f.path);
            if (sha == null) throw new OfflineException("Brak wpisu SHA256SUMS dla " + f.path);
            if (!sha.equals(f.sha256)) throw new OfflineException("SHA256SUMS nie pasuje do " + f.path);
        }
        for (String path : sums.keySet()) {
            if (path.equals("SHA256SUMS")) throw new OfflineException("SHA256SUMS nie może się wskazywać sam siebie");
            if (path.equals("manifest.json")) continue;
            if (!declared.containsKey(path)) throw new OfflineException("Nieoczekiwany wpis w SHA256SUMS: " + path);
        }
    }

    private static byte[] readLimited(InputStream in, long max, String what) throws IOException, OfflineException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        try {
            while ((n = in.read(buf)) != -1) {
                total += n;
                if (total > max) throw new OfflineException(what + " przekracza rozmiar");
                out.write(buf, 0, n);
            }
        } finally {
            in.close();
        }
        return out.toByteArray();
    }

    private static byte[] readLimited(Path path, long max, String what) throws IOException, OfflineException {
        try (InputStream in = Files.newInputStream(path)) {
            return readLimited(in, max, what);
        }
    }

    private static void checkCancelled(AtomicBoolean cancelled) throws OfflineCancelledException {
        if (cancelled != null && cancelled.get()) throw new OfflineCancelledException();
    }

    static void deleteRecursive(File f) {
        if (f == null) return;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRecursive(c);
        try {
            f.delete();
        } catch (Exception ignored) {
        }
    }
}