package pl.treasurequest.player;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.LongSupplier;

/** Instalowane pakiety offline: katalog, kwartał, wybór pakietu dla obszaru, usuwanie. */
final class OfflineStore {
    static final String PACKAGES = "packages";
    static final String STAGING = ".staging";
    private final File root;
    private final LongSupplier freeSpace;

    OfflineStore(File root) { this(root, () -> root.getUsableSpace()); }

    OfflineStore(File root, LongSupplier freeSpace) {
        this.root = root.getAbsoluteFile();
        if (!this.root.exists() && !this.root.mkdirs())
            throw new IllegalStateException("Nie można utworzyć katalogu danych offline: " + this.root);
        this.freeSpace = freeSpace;
    }

    File root() { return root; }

    File packagesDir() { return new File(root, PACKAGES); }

    List<OfflinePackage> packages() {
        List<OfflinePackage> out = new ArrayList<>();
        File dir = packagesDir();
        File[] children = dir.listFiles();
        if (children == null) return out;
        for (File c : children) {
            if (!c.isDirectory()) continue;
            File mf = new File(c, "manifest.json");
            if (!mf.isFile()) continue;
            try {
                out.add(new OfflinePackage(OfflineManifest.parse(new String(Files.readAllBytes(mf.toPath()),
                        java.nio.charset.StandardCharsets.UTF_8)), c));
            } catch (OfflineException e) {
                // Uszkodzony manifest pomijamy; nie pozwalamy użyć niepewnych danych.
            } catch (IOException e) {
                // Nieodczytelny manifest też pomijamy.
            }
        }
        out.sort(Comparator.comparing((OfflinePackage p) -> p.manifest.packageId));
        return out;
    }

    /** Najlepszy ważny pakiet obejmujący obszar i zoom; null gdy brak. */
    OfflinePackage currentFor(double west, double south, double east, double north, int zoom, long nowMillis) {
        OfflinePackage best = null;
        for (OfflinePackage p : packages()) {
            if (p.isExpired(nowMillis)) continue;
            if (!p.covers(west, south, east, north, zoom)) continue;
            if (!p.tileFile().isFile()) continue;
            try {
                p.routes();
            } catch (OfflineException e) {
                continue;
            }
            if (best == null || better(p, best)) best = p;
        }
        return best;
    }

    /** Pakiet obejmujący obszar nawet po wygaśnięciu — dla komunikatu stanu. */
    OfflinePackage anyFor(double west, double south, double east, double north, int zoom) {
        OfflinePackage best = null;
        for (OfflinePackage p : packages()) {
            if (!p.covers(west, south, east, north, zoom)) continue;
            if (best == null || better(p, best)) best = p;
        }
        return best;
    }

    private static boolean better(OfflinePackage a, OfflinePackage b) {
        if (a.manifest.maxZoom != b.manifest.maxZoom) return a.manifest.maxZoom > b.manifest.maxZoom;
        int c = a.manifest.dataVintage.compareTo(b.manifest.dataVintage);
        if (c != 0) return c > 0;
        return a.manifest.packageId.compareTo(b.manifest.packageId) < 0;
    }

    boolean canInstall(long totalBytes, long nowMillis) {
        if (packages().size() >= OfflineLimits.MAX_PACKAGES) return false;
        long used = installedBytes();
        if (used + totalBytes > OfflineLimits.MAX_TOTAL_BYTES) return false;
        long free;
        try {
            free = freeSpace.getAsLong();
        } catch (RuntimeException e) {
            free = 0;
        }
        return free >= totalBytes + OfflineLimits.MIN_FREE_MARGIN;
    }

    long installedBytes() {
        long t = 0;
        for (OfflinePackage p : packages()) t += p.totalBytes();
        return t;
    }

    /** Atomowa podmiana: staging musi być zweryfikowany; przy błędzie cel pozostaje nietknięty. */
    OfflinePackage install(OfflineManifest manifest, File staging, long nowMillis) throws OfflineException {
        File target = new File(packagesDir(), manifest.packageId);
        if (target.exists()) throw new OfflineException("Pakiet o tej nazwie jest już zainstalowany");
        if (!canInstall(manifest.totalBytes(), nowMillis))
            throw new OfflineException("Brak miejsca lub osiągnięto limit 2 pakietów / 250 MB");
        try {
            packagesDir().mkdirs();
            Files.createDirectories(staging.toPath());
            Files.move(staging.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
        } catch (FileAlreadyExistsException e) {
            throw new OfflineException("Pakiet o tej nazwie jest już zainstalowany");
        } catch (AtomicMoveNotSupportedException e) {
            try {
                Files.move(staging.toPath(), target.toPath());
            } catch (IOException ex) {
                throw new OfflineException("Nie można zamknąć instalacji pakietu", ex);
            }
        } catch (IOException e) {
            throw new OfflineException("Nie można zainstalować pakietu", e);
        }
        OfflinePackage pkg = new OfflinePackage(manifest, target);
        try {
            pkg.verifyContents();
        } catch (OfflineException e) {
            deleteRecursive(target);
            throw new OfflineException("Zainstalowany pakiet przekracza weryfikację: " + e.getMessage());
        }
        return pkg;
    }

    boolean delete(String packageId) {
            if (packageId == null || !OfflineManifest.ID.matcher(packageId).matches()) return false;
            File target = new File(packagesDir(), packageId);
            if (!target.exists()) return false;
            return deleteRecursive(target);
        }

    private static boolean deleteRecursive(File f) {
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRecursive(c);
        return f.delete();
    }
}