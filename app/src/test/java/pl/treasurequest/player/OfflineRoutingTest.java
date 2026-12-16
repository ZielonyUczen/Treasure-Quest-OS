package pl.treasurequest.player;

import org.json.JSONObject;

import java.time.Instant;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.*;

public class OfflineRoutingTest {
    private static final long NOW = Instant.parse("2026-12-16T12:00:00Z").toEpochMilli();
    private static final double LAT1 = 52.3, LON1 = 21.0, LAT2 = 52.4, LON2 = 21.2;

    private static OfflinePackage install(String routeJson) throws Exception {
        File temp = Files.createTempDirectory("tq-routing-").toFile();
        File pkg = OfflineFixtures.packageDir(temp, "tq-test-1", routeJson, new byte[]{1, 2, 3, 4});
        OfflineStore store = new OfflineStore(temp);
        return OfflineDownloader.install(new OfflineFixtures.DirSource(pkg, 0, 0),
                store, new java.util.concurrent.atomic.AtomicBoolean(false), NOW);
    }

    private static OfflinePackage expired(String routeJson) throws Exception {
        File temp = Files.createTempDirectory("tq-expired-").toFile();
        File pkg = OfflineFixtures.packageDir(temp, "tq-test-expired", routeJson, new byte[]{1, 2, 3});
        String manifest = new String(Files.readAllBytes(new File(pkg, "manifest.json").toPath()), "UTF-8");
        JSONObject o = new JSONObject(manifest);
        o.put("expiresUtc", "2026-12-01T00:00:00Z");
        return new OfflinePackage(OfflineManifest.parse(o.toString()), pkg);
    }

    private static OfflinePackage corruptRoute(String routeJson) throws Exception {
        File temp = Files.createTempDirectory("tq-corrupt-").toFile();
        File pkg = OfflineFixtures.packageDir(temp, "tq-test-corrupt", routeJson, new byte[]{1, 2, 3});
        Files.write(new File(pkg, "routes/r1.json").toPath(), "{\"invalid json\"".getBytes("UTF-8"));
        String manifest = new String(Files.readAllBytes(new File(pkg, "manifest.json").toPath()), "UTF-8");
        return new OfflinePackage(OfflineManifest.parse(manifest), pkg);
    }

    @Test
    public void returnsPrecomputedRouteForMission() throws Exception {
        OfflinePackage p = install(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, LAT1, LON1, LAT2, LON2, 0, NOW);
        assertEquals(RouteKind.PRECOMPUTED, o.kind);
        assertTrue(o.isRoute());
        assertEquals(2, o.line.size());
        assertEquals(LAT1, o.line.get(0)[0], 0.0001);
        assertEquals(LAT2, o.line.get(o.line.size() - 1)[0], 0.0001);
        assertEquals(p.routes().get(0).distanceM, o.distanceM, 0.01);
        assertTrue(o.message.contains("wstępnie policzona"));
        assertEquals("tq-test-1", o.packageId);
    }

    @Test
    public void stageMismatchGivesLabeledStraightLine() throws Exception {
        OfflinePackage p = install(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, LAT1, LON1, LAT2, LON2, 1, NOW);
        assertEquals(RouteKind.STRAIGHT_LINE, o.kind);
        assertFalse(o.isRoute());
        assertEquals(2, o.line.size());
        assertEquals(GpsGate.distance(LAT1, LON1, LAT2, LON2), o.distanceM, 0.01);
        assertTrue(o.message.contains("nie jest trasa"));
        assertEquals("BRAK_TRASY_W_PAKIETIE", o.reason);
    }

    @Test
    public void endpointBeyondToleranceGivesStraightLine() throws Exception {
        OfflinePackage p = install(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, LAT1, LON1, LAT2 + 0.02, LON2, 0, NOW);
        assertEquals(RouteKind.STRAIGHT_LINE, o.kind);
    }

    @Test
    public void nullPackageIsExplicitNone() throws Exception {
        RouteOutcome o = OfflineRouting.resolve(null, LAT1, LON1, LAT2, LON2, 0, NOW);
        assertEquals(RouteKind.NONE, o.kind);
        assertEquals("BRAK_PAKIETU", o.reason);
        assertTrue(o.line.isEmpty());
    }

    @Test
    public void expiredPackageIsNone() throws Exception {
        OfflinePackage p = expired(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, LAT1, LON1, LAT2, LON2, 0, NOW);
        assertEquals(RouteKind.NONE, o.kind);
        assertEquals("WYGASNIE", o.reason);
        assertTrue(o.line.isEmpty());
    }

    @Test
    public void corruptPackageIsNone() throws Exception {
        OfflinePackage p = corruptRoute(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, LAT1, LON1, LAT2, LON2, 0, NOW);
        assertEquals(RouteKind.NONE, o.kind);
        assertEquals("USZKODZONY_PAKIET", o.reason);
        assertTrue(o.line.isEmpty());
    }

    @Test
    public void invalidCoordinatesAreNone() throws Exception {
        OfflinePackage p = install(OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2));
        RouteOutcome o = OfflineRouting.resolve(p, 91, LON1, LAT2, LON2, 0, NOW);
        assertEquals(RouteKind.NONE, o.kind);
        assertEquals("ZLE_WSPOLRZEDNE", o.reason);
    }
}