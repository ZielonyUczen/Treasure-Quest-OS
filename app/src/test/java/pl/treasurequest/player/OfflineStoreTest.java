package pl.treasurequest.player;

import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.*;

public class OfflineStoreTest {
    private static final long NOW = java.time.Instant.parse("2026-12-16T12:00:00Z").toEpochMilli();
    private static final double LAT1 = 52.3, LON1 = 21.0, LAT2 = 52.4, LON2 = 21.2;

    private static OfflinePackage install(File root, String id, byte[] tiles) throws Exception {
        File pkg = OfflineFixtures.packageDir(root, id, OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2), tiles);
        OfflineFixtures.DirSource src = new OfflineFixtures.DirSource(pkg, 0, 0);
        return OfflineDownloader.install(src, new OfflineStore(root), src.cancelled, NOW);
    }

    private static void copy(File src, File dst) throws Exception {
        Files.createDirectories(dst.toPath());
        try (java.util.stream.Stream<Path> paths = Files.walk(src.toPath())) {
            for (Path p : paths.filter(Files::isRegularFile).toList()) {
                Path target = dst.toPath().resolve(src.toPath().relativize(p).toString());
                Files.createDirectories(target.getParent());
                Files.copy(p, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        }
    }

    private static void expireManifest(File pkg) throws Exception {
        File mf = new File(pkg, "manifest.json");
        JSONObject o = new JSONObject(new String(Files.readAllBytes(mf.toPath()), "UTF-8"));
        o.put("expiresUtc", "2026-12-01T00:00:00Z");
        Files.write(mf.toPath(), o.toString().getBytes("UTF-8"));
    }

    @Test
    public void currentForIgnoresExpiredButAnyForReportsIt() throws Exception {
        File root = Files.createTempDirectory("tq-store-").toFile();
        install(root, "tq-valid", new byte[]{1, 2, 3});
        File expiredDir = new File(root, "packages/tq-expired");
        copy(new File(root, "packages/tq-valid"), expiredDir);
        expireManifest(expiredDir);

        OfflineStore store = new OfflineStore(root);
        assertNotNull(store.currentFor(21, 52, 22, 52.5, 14, NOW));
        assertNull(store.currentFor(21, 52, 22, 52.5, 14, NOW + 40L * 86400000L));
        OfflinePackage any = store.anyFor(21, 52, 22, 52.5, 14);
        assertNotNull(any);
        assertTrue(any.isExpired(NOW + 40L * 86400000L));
    }

    @Test
    public void deleteRemovesPackage() throws Exception {
        File root = Files.createTempDirectory("tq-delete-").toFile();
        install(root, "tq-test-1", new byte[]{1});
        OfflineStore store = new OfflineStore(root);
        assertTrue(store.delete("tq-test-1"));
        assertFalse(new File(root, "packages/tq-test-1").exists());
        assertNull(store.currentFor(21, 52, 22, 52.5, 14, NOW));
        assertFalse(store.delete("tq-test-1"));
    }

    @Test
    public void deleteRejectsPathTraversalAndLeavesOutsideUntouched() throws Exception {
        File root = Files.createTempDirectory("tq-delete-traversal-").toFile();
        File outside = new File(root, "outside");
        Files.createDirectories(outside.toPath());
        File secret = new File(outside, "keep.txt");
        Files.write(secret.toPath(), "keep".getBytes("UTF-8"));
        OfflineStore store = new OfflineStore(root);
        assertFalse(store.delete("../outside"));
        assertFalse(store.delete("a/b"));
        assertFalse(store.delete(".."));
        assertFalse(store.delete("/tmp"));
        assertTrue(secret.exists());
    }

    @Test
    public void installRejectsCorruptedStagingAndLeavesNoTarget() throws Exception {
        File root = Files.createTempDirectory("tq-staging-").toFile();
        File pkg = OfflineFixtures.packageDir(root, "tq-test-1", OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2),
                new byte[]{1, 2, 3});
        OfflineManifest manifest = OfflineManifest.parse(
                new String(Files.readAllBytes(new File(pkg, "manifest.json").toPath()), "UTF-8"));
        File staging = new File(root, "staging");
        copy(pkg, staging);
        Files.write(new File(staging, "data/tiles.mbtiles").toPath(), new byte[]{9, 9, 9});
        OfflineStore store = new OfflineStore(root);
        try {
            store.install(manifest, staging, NOW);
            fail("should reject corrupted package");
        } catch (OfflineException expected) {
            assertTrue(expected.getMessage().contains("weryfikacj"));
        }
        assertFalse(new File(root, "packages/tq-test-1").exists());
    }

    @Test
    public void canInstallHonoursFreeSpaceAndPackageLimit() throws Exception {
        File root = Files.createTempDirectory("tq-quota-").toFile();
        OfflineStore tight = new OfflineStore(root, () -> 0L);
        assertFalse(tight.canInstall(1024, NOW));
        install(root, "tq-test-1", new byte[]{1});
        install(root, "tq-test-2", new byte[]{2});
        OfflineStore full = new OfflineStore(root);
        assertFalse(full.canInstall(1024, NOW));
        assertTrue(full.installedBytes() > 0);
        assertEquals(2, full.packages().size());
    }

    @Test
    public void packagesSkipsBrokenManifest() throws Exception {
        File root = Files.createTempDirectory("tq-broken-").toFile();
        install(root, "tq-test-1", new byte[]{1});
        File bad = new File(root, "packages/tq-broken");
        Files.createDirectories(bad.toPath());
        Files.write(new File(bad, "manifest.json").toPath(), "not json".getBytes("UTF-8"));
        List<OfflinePackage> packages = new OfflineStore(root).packages();
        assertEquals(1, packages.size());
        assertEquals("tq-test-1", packages.get(0).manifest.packageId);
    }
}