package pl.treasurequest.player;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.osmdroid.tileprovider.modules.MBTilesFileArchive;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.MapTileIndex;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * P15 runtime QA: the installed offline package must verify, resolve the precomputed stage-0 route,
 * fall back explicitly for a stage without a route, and expose a real tile from the MBTiles fixture.
 * The fixture is a minimal 256px PNG MBTiles package generated for this QA run.
 */
@RunWith(AndroidJUnit4.class)
public final class OfflinePackageRuntimeTest {

    @Test
    public void installedPackageVerifiesAndResolvesPrecomputedRoute() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        installPackage(ctx);

        OfflineStore store = new OfflineStore(new File(ctx.getFilesDir(), "offline"));
        // Same bbox/zoom that MapScreen computes for the first mission (with its 0.1 degree pad).
        OfflinePackage pkg = store.currentFor(-0.2, 51.4, 0.0, 51.601, 14, System.currentTimeMillis());
        assertNotNull("qa-offline-2026 must be selected for the mission area", pkg);
        assertEquals("qa-offline-2026", pkg.manifest.packageId);
        assertTrue("installed package must pass SHA-256/size verification", pkg.verifyContents());

        List<PrecomputedRoute> routes = pkg.routes();
        assertEquals(1, routes.size());
        assertEquals("qa-stage-0", routes.get(0).routeId);

        RouteOutcome out = OfflineRouting.resolve(
                pkg, 51.5, -0.1, 51.501, -0.1, 0, System.currentTimeMillis());
        assertEquals(RouteKind.PRECOMPUTED, out.kind);
        assertEquals(120.091, out.distanceM, 0.01);
        assertEquals("qa-stage-0", out.routeId);
        assertTrue(out.message, out.message.contains("Trasa wstępnie policzona"));

        // Stage 2 has no route in the fixture: the app must label the straight line, not pretend it is a route.
        RouteOutcome fallback = OfflineRouting.resolve(
                pkg, 51.5, -0.1, 51.501, -0.1, 2, System.currentTimeMillis());
        assertEquals(RouteKind.STRAIGHT_LINE, fallback.kind);
        assertEquals("BRAK_TRASY_W_PAKIETIE", fallback.reason);
        assertTrue(fallback.message, fallback.message.contains("linia prosta"));
    }

    @Test
    public void mbtilesArchiveLoadsRouteTile() throws Exception {
        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();
        installPackage(ctx);

        File dir = new File(ctx.getFilesDir(), "offline/packages/qa-offline-2026");
        OfflineManifest manifest = OfflineManifest.parse(new String(
                Files.readAllBytes(new File(dir, "manifest.json").toPath()), StandardCharsets.UTF_8));
        OfflinePackage pkg = new OfflinePackage(manifest, dir);

        MBTilesFileArchive archive = MBTilesFileArchive.getDatabaseFileArchive(pkg.tileFile());
        try {
            XYTileSource source = new XYTileSource("Offline-QA", 0, 14, 256, ".png", new String[0]);
            int z = 14;
            double lat = 51.5010;
            double lon = -0.1000;
            double n = Math.pow(2, z);
            int x = (int) Math.floor((lon + 180.0) / 360.0 * n);
            int y = (int) Math.floor((1.0 - Math.log(Math.tan(Math.toRadians(lat))
                    + 1.0 / Math.cos(Math.toRadians(lat))) / Math.PI) / 2.0 * n);
            long key = MapTileIndex.getTileIndex(z, x, y);
            try (InputStream in = archive.getInputStream(source, key)) {
                assertNotNull("MBTiles archive must return the route tile", in);
                byte[] data = in.readAllBytes();
                assertTrue("tile payload too small", data.length > 100);
                assertEquals("PNG signature", 0x89, data[0] & 0xff);
                assertEquals(0x50, data[1] & 0xff);
                assertEquals(0x4e, data[2] & 0xff);
                assertEquals(0x47, data[3] & 0xff);
            }
        } finally {
            archive.close();
        }
    }

    private static void installPackage(Context ctx) throws Exception {
        Context testCtx = InstrumentationRegistry.getInstrumentation().getContext();
        File dir = new File(ctx.getFilesDir(), "offline/packages/qa-offline-2026");
        deleteRecursively(dir);
        String[] files = {"manifest.json", "SHA256SUMS", "data/tiles.mbtiles", "routes/r0.json"};
        for (String rel : files) {
            File out = new File(dir, rel);
            out.getParentFile().mkdirs();
            try (InputStream in = testCtx.getAssets().open("qa-offline-package/" + rel);
                 OutputStream os = new java.io.FileOutputStream(out)) {
                in.transferTo(os);
            }
        }
    }

    private static void deleteRecursively(File f) {
        File[] children = f.listFiles();
        if (children != null) {
            for (File c : children) deleteRecursively(c);
        }
        f.delete();
    }
}