package pl.treasurequest.player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Zainstalowany pakiet: manifest, katalog i odczyt tras z cache. */
final class OfflinePackage {
    final OfflineManifest manifest;
    final File dir;
    private volatile List<PrecomputedRoute> routes;
    private volatile boolean routesLoaded;
    private OfflineException routesError;

    OfflinePackage(OfflineManifest manifest, File dir) {
        this.manifest = manifest;
        this.dir = dir;
    }

    boolean isExpired(long nowMillis) { return manifest.isExpired(nowMillis); }

    int daysLeft(long nowMillis) { return manifest.daysLeft(nowMillis); }

    boolean covers(double west, double south, double east, double north, int zoom) {
        return manifest.covers(west, south, east, north, zoom);
    }

    File tileFile() { return new File(dir, "data/tiles.mbtiles"); }

    long totalBytes() { return manifest.totalBytes(); }

    List<PrecomputedRoute> routes() throws OfflineException {
        if (routesLoaded) {
            if (routesError != null) throw routesError;
            return routes;
        }
        synchronized (this) {
            if (routesLoaded) {
                if (routesError != null) throw routesError;
                return routes;
            }
            try {
                List<PrecomputedRoute> out = new ArrayList<>();
                for (OfflineManifest.FileEntry f : manifest.files) {
                    if (!f.path.startsWith("routes/") || !f.path.endsWith(".json")) continue;
                    String raw = new String(Files.readAllBytes(new File(dir, f.path).toPath()), StandardCharsets.UTF_8);
                    out.add(PrecomputedRoute.parse(raw));
                }
                routes = out;
                routesError = null;
            } catch (OfflineException | IOException e) {
                routesError = e instanceof OfflineException
                        ? (OfflineException) e : new OfflineException("Nie można odczytać tras pakietu", e);
                routes = List.of();
            } finally {
                routesLoaded = true;
            }
            if (routesError != null) throw routesError;
            return routes;
        }
    }

    /** Pełna weryfikacja plików (SHA-256 + rozmiary); używana przy instalacji i testach. */
    boolean verifyContents() throws OfflineException {
        for (String required : List.of("manifest.json", "SHA256SUMS")) {
            if (!new File(dir, required).isFile()) throw new OfflineException("Brak pliku " + required);
        }
        List<String> allowed = new ArrayList<>();
        allowed.add("manifest.json");
        allowed.add("SHA256SUMS");
        for (OfflineManifest.FileEntry f : manifest.files) allowed.add(f.path);
        for (OfflineManifest.FileEntry f : manifest.files) {
            File file = new File(dir, f.path);
            if (!file.isFile()) throw new OfflineException("Brak pliku " + f.path);
            if (file.length() != f.bytes) throw new OfflineException("Zły rozmiar pliku " + f.path);
            try {
                String sha = Hex.sha256(Files.newInputStream(file.toPath()), f.bytes);
                if (!sha.equals(f.sha256)) throw new OfflineException("Zła suma SHA-256 pliku " + f.path);
            } catch (IOException e) {
                throw new OfflineException("Nie można odczytać pliku " + f.path, e);
            }
        }
        // Brak dodatkowych plików poza manifestem (chroni przed ukrytymi danymi/symlinkami).
        List<String> found = new ArrayList<>();
        collect(dir, dir, found);
        for (String p : found) {
            if (!allowed.contains(p)) throw new OfflineException("Nieoczekiwany plik w pakiecie: " + p);
        }
        return true;
    }

    private static void collect(File root, File dir, List<String> out) {
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File c : children) {
            if (c.isDirectory()) collect(root, c, out);
            else if (Files.isSymbolicLink(c.toPath())) out.add(rel(root, c));
            else out.add(rel(root, c));
        }
    }

    private static String rel(File root, File file) {
        return file.getPath().substring(root.getPath().length() + 1).replace('\\', '/');
    }
}