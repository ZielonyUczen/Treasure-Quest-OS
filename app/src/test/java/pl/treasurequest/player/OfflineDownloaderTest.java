package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class OfflineDownloaderTest {
    private static final long NOW = java.time.Instant.parse("2026-12-16T12:00:00Z").toEpochMilli();
    private static final double LAT1 = 52.3, LON1 = 21.0, LAT2 = 52.4, LON2 = 21.2;

    private static File newPackage(File root, String id, byte[] tiles) throws Exception {
        return OfflineFixtures.packageDir(root, id, OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2), tiles);
    }

    private static OfflinePackage install(File pkg, File storeRoot, int cancelBeforeOpen, long cancelAfterBytes)
            throws Exception {
        OfflineFixtures.DirSource src = new OfflineFixtures.DirSource(pkg, cancelBeforeOpen, cancelAfterBytes);
        return OfflineDownloader.install(src, new OfflineStore(storeRoot), src.cancelled, NOW);
    }

    private static void copy(File src, File dst) throws Exception {
        Files.createDirectories(dst.toPath());
        for (File c : src.listFiles()) {
            if (c.isDirectory()) copy(c, new File(dst, c.getName()));
            else Files.copy(c.toPath(), new File(dst, c.getName()).toPath());
        }
    }

    private static void expire(File pkg) throws Exception {
        File mf = new File(pkg, "manifest.json");
        JSONObject o = new JSONObject(new String(Files.readAllBytes(mf.toPath()), "UTF-8"));
        o.put("expiresUtc", "2026-12-01T00:00:00Z");
        Files.write(mf.toPath(), o.toString().getBytes("UTF-8"));
        StringBuilder sums = new StringBuilder();
        sums.append(OfflineFixtures.sha(mf) + "  manifest.json\n");
        for (String p : List.of("data/tiles.mbtiles", "routes/r1.json")) {
            File f = new File(pkg, p);
            sums.append(OfflineFixtures.sha(f) + "  " + p + "\n");
        }
        Files.write(new File(pkg, "SHA256SUMS").toPath(), sums.toString().getBytes("UTF-8"));
    }


    private static void rebuild(File pkg) throws Exception {
        File mf = new File(pkg, "manifest.json");
        JSONObject o = new JSONObject(new String(Files.readAllBytes(mf.toPath()), "UTF-8"));
        JSONArray files = o.getJSONArray("files");
        for (int i = 0; i < files.length(); i++) {
            File f = new File(pkg, files.getJSONObject(i).getString("path"));
            files.getJSONObject(i).put("bytes", f.length());
            files.getJSONObject(i).put("sha256", OfflineFixtures.sha(f));
        }
        Files.write(mf.toPath(), o.toString().getBytes("UTF-8"));
        StringBuilder sums = new StringBuilder();
        sums.append(OfflineFixtures.sha(mf)).append("  manifest.json\n");
        for (int i = 0; i < files.length(); i++) {
            String p = files.getJSONObject(i).getString("path");
            sums.append(OfflineFixtures.sha(new File(pkg, p))).append("  ").append(p).append("\n");
        }
        Files.write(new File(pkg, "SHA256SUMS").toPath(), sums.toString().getBytes("UTF-8"));
    }

    @Test
    public void installsVerifiedPackage() throws Exception {
        File root = Files.createTempDirectory("tq-install-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{9, 8, 7});
        OfflinePackage p = install(pkg, store, 0, 0);
        assertTrue(new File(store, "packages/tq-test-1/manifest.json").isFile());
        assertTrue(new File(store, "packages/tq-test-1/data/tiles.mbtiles").isFile());
        assertTrue(new File(store, "packages/tq-test-1/SHA256SUMS").isFile());
        long sum = 0;
        for (OfflineManifest.FileEntry f : p.manifest.files) sum += f.bytes;
        assertEquals(p.totalBytes(), sum);
        OfflinePackage loaded = new OfflineStore(store).currentFor(21, 52, 22, 52.5, 14, NOW);
        assertNotNull(loaded);
        assertEquals("tq-test-1", loaded.manifest.packageId);
        assertTrue(loaded.verifyContents());
    }

    @Test(expected = OfflineException.class)
    public void rejectsTamperedPayload() throws Exception {
        File root = Files.createTempDirectory("tq-tamper-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{9, 8, 7});
        Files.write(new File(pkg, "data/tiles.mbtiles").toPath(),
                new byte[]{9, 8, 7, 6}, StandardOpenOption.APPEND);
        install(pkg, store, 0, 0);
    }

    @Test(expected = OfflineException.class)
    public void rejectsSumsNotMatchingManifest() throws Exception {
        File root = Files.createTempDirectory("tq-sums-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{9, 8, 7});
        StringBuilder sums = new StringBuilder("0".repeat(64) + "  manifest.json\n");
        for (String p : List.of("data/tiles.mbtiles", "routes/r1.json")) {
            sums.append(OfflineFixtures.sha(new File(pkg, p)) + "  " + p + "\n");
        }
        Files.write(new File(pkg, "SHA256SUMS").toPath(), sums.toString().getBytes("UTF-8"));
        install(pkg, store, 0, 0);
    }

    @Test(expected = OfflineCancelledException.class)
    public void cancellationBeforePayloadLeavesNoPackage() throws Exception {
        File root = Files.createTempDirectory("tq-cancel-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{9, 8, 7});
        install(pkg, store, 3, 0); // manifest, SHA256SUMS, tiles
        assertFalse(new File(store, "packages/tq-test-1").exists());
        File staging = new File(store, ".staging");
        if (staging.exists()) assertEquals(0, staging.listFiles().length);
    }

    @Test(expected = OfflineCancelledException.class)
    public void cancellationMidFileLeavesNoPackage() throws Exception {
        File root = Files.createTempDirectory("tq-cancel2-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[4096]);
        install(pkg, store, 0, 100);
        assertFalse(new File(store, "packages/tq-test-1").exists());
    }

    @Test(expected = OfflineException.class)
    public void rejectsExpiredPackage() throws Exception {
        File root = Files.createTempDirectory("tq-expired-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{9, 8, 7});
        expire(pkg);
        install(pkg, store, 0, 0);
    }


    @Test(expected = OfflineException.class)
    public void rejectsInvalidRouteJson() throws Exception {
        File root = Files.createTempDirectory("tq-badroute-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{1});
        Files.write(new File(pkg, "routes/r1.json").toPath(), "{\"routeId\":".getBytes("UTF-8"));
        rebuild(pkg);
        install(pkg, store, 0, 0);
    }

    @Test
    public void rejectsExtraFileInInstalledPackage() throws Exception {
        File root = Files.createTempDirectory("tq-extra-").toFile();
        File store = new File(root, "store");
        install(newPackage(root, "tq-test-1", new byte[]{1}), store, 0, 0);
        Files.write(new File(store, "packages/tq-test-1/secret.txt").toPath(), new byte[]{1});
        OfflinePackage p = new OfflineStore(store).currentFor(21, 52, 22, 52.5, 14, NOW);
        assertNotNull(p);
        try {
            p.verifyContents();
            fail("should reject extra file");
        } catch (OfflineException expected) {
            assertTrue(expected.getMessage().contains("Nieoczekiwany"));
        }
    }

    @Test(expected = OfflineException.class)
    public void rejectsDuplicatePackageId() throws Exception {
        File root = Files.createTempDirectory("tq-dup-").toFile();
        File store = new File(root, "store");
        install(newPackage(root, "tq-test-1", new byte[]{1}), store, 0, 0);
        File other = new File(root, "second");
        install(newPackage(other, "tq-test-1", new byte[]{2}), store, 0, 0);
    }

    @Test(expected = OfflineException.class)
    public void rejectsThirdPackageByQuota() throws Exception {
        File root = Files.createTempDirectory("tq-quota-").toFile();
        File store = new File(root, "store");
        install(newPackage(root, "tq-test-1", new byte[]{1}), store, 0, 0);
        install(newPackage(new File(root, "b"), "tq-test-2", new byte[]{2}), store, 0, 0);
        install(newPackage(new File(root, "c"), "tq-test-3", new byte[]{3}), store, 0, 0);
    }

    @Test(expected = OfflineException.class)
    public void rejectsWhenNoFreeSpace() throws Exception {
        File root = Files.createTempDirectory("tq-space-").toFile();
        File store = new File(root, "store");
        OfflineStore tight = new OfflineStore(store, () -> 0L);
        OfflineFixtures.DirSource src = new OfflineFixtures.DirSource(
                newPackage(root, "tq-test-1", new byte[]{1}), 0, 0);
        OfflineDownloader.install(src, tight, src.cancelled, NOW);
    }

    @Test
    public void rejectsPathTraversalInManifest() throws Exception {
        File root = Files.createTempDirectory("tq-trav-").toFile();
        File store = new File(root, "store");
        File pkg = newPackage(root, "tq-test-1", new byte[]{1});
        File mf = new File(pkg, "manifest.json");
        JSONObject o = new JSONObject(new String(Files.readAllBytes(mf.toPath()), "UTF-8"));
        o.getJSONArray("files").getJSONObject(0).put("path", "../escape.mbtiles");
        Files.write(mf.toPath(), o.toString().getBytes("UTF-8"));
        StringBuilder sums = new StringBuilder();
        sums.append(OfflineFixtures.sha(mf) + "  manifest.json\n");
        for (String p : List.of("data/tiles.mbtiles", "routes/r1.json")) {
            sums.append(OfflineFixtures.sha(new File(pkg, p)) + "  " + p + "\n");
        }
        Files.write(new File(pkg, "SHA256SUMS").toPath(), sums.toString().getBytes("UTF-8"));
        try {
            install(pkg, store, 0, 0);
            fail("should reject traversal");
        } catch (OfflineException expected) {
            assertTrue(expected.getMessage().contains("Ścieżka"));
        }
    }
}