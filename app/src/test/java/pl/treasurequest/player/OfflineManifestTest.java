package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class OfflineManifestTest {
    private static final long NOW = java.time.Instant.parse("2026-12-16T12:00:00Z").toEpochMilli();

    private static String validManifest() throws Exception {
        File pkg = File.createTempFile("tq-manifest-", ".dir");
        assertTrue(pkg.delete());
        assertTrue(pkg.mkdirs());
        File route = new File(pkg, "r.json");
        Files.write(route.toPath(), OfflineFixtures.route("r1", 0, 52.3, 21.0, 52.4, 21.2).getBytes("UTF-8"));
        File tiles = new File(pkg, "tiles.mbtiles");
        Files.write(tiles.toPath(), new byte[]{1, 2, 3, 4, 5});
        JSONObject o = new JSONObject();
        o.put("schemaVersion", 1);
        o.put("packageId", "tq-test-mazowieckie-v1");
        o.put("areaName", "Mazowsze testowe");
        o.put("country", "Polska");
        o.put("bbox", new JSONArray().put(20.5).put(51.8).put(22.5).put(52.8));
        o.put("minZoom", 0);
        o.put("maxZoom", 14);
        o.put("tileSize", 256);
        o.put("tileFormat", "png");
        o.put("dataVintageUtc", OfflineFixtures.VINTAGE);
        o.put("generatedUtc", OfflineFixtures.GENERATED);
        o.put("expiresUtc", OfflineFixtures.EXPIRY);
        o.put("routeCount", 1);
        o.put("profile", "foot");
        o.put("attribution", "© OpenStreetMap contributors");
        o.put("license", "ODbL-1.0");
        o.put("tool", "tq-offline-test/1.0");
        JSONArray files = new JSONArray();
        files.put(file("data/tiles.mbtiles", tiles));
        files.put(file("routes/r1.json", route));
        o.put("files", files);
        return o.toString();
    }

    private static JSONObject file(String path, File f) throws Exception {
        JSONObject o = new JSONObject();
        o.put("path", path);
        o.put("bytes", f.length());
        o.put("sha256", OfflineFixtures.sha(f));
        return o;
    }

    private static OfflineManifest parse(String json) throws Exception {
        return OfflineManifest.parse(json);
    }

    @Test
    public void parsesValidPackage() throws Exception {
        OfflineManifest m = parse(validManifest());
        assertEquals("tq-test-mazowieckie-v1", m.packageId);
        assertEquals(14, m.maxZoom);
        assertEquals(1, m.routeCount);
        assertEquals(15, m.daysLeft(NOW));
        assertFalse(m.isExpired(NOW));
        assertTrue(m.covers(21.0, 52.0, 22.0, 52.5, 14));
        assertFalse(m.covers(21.0, 52.0, 22.0, 52.5, 15));
        assertTrue(m.warning(NOW));
    }

    @Test(expected = OfflineException.class)
    public void rejectsUnknownSchema() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("schemaVersion", 2);
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsZoomAbove14() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("maxZoom", 15);
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsTooLargeBBox() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("bbox", new JSONArray().put(-180).put(-90).put(180).put(90));
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsPathTraversal() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.getJSONArray("files").getJSONObject(0).put("path", "../tiles.mbtiles");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsAbsolutePath() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.getJSONArray("files").getJSONObject(0).put("path", "/data/tiles.mbtiles");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsBadSha() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.getJSONArray("files").getJSONObject(0).put("sha256", "abcd");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsExpiryBeyond180Days() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("expiresUtc", "2027-05-01T00:00:00Z");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsRouteCountMismatch() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("routeCount", 2);
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsDuplicatePaths() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        JSONArray files = o.getJSONArray("files");
        files.put(files.getJSONObject(0));
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsMissingTiles() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        JSONArray files = o.getJSONArray("files");
        o.put("files", new JSONArray().put(files.getJSONObject(1)));
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsTotalOverDeclaredMax() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("maxPackageBytes", 10);
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsBadPackageId() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("packageId", "../escape");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsMissingAttribution() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("attribution", "Brak atrybucji");
        parse(o.toString());
    }

    @Test(expected = OfflineException.class)
    public void rejectsNonOdbl() throws Exception {
        JSONObject o = new JSONObject(validManifest());
        o.put("license", "CC-BY-4.0");
        parse(o.toString());
    }
}