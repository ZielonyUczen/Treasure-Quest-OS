package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.function.Consumer;

import static org.junit.Assert.*;

public class PrecomputedRouteTest {
    private static final double LAT1 = 52.3, LON1 = 21.0, LAT2 = 52.4, LON2 = 21.2;

    private static String route() throws Exception {
        return OfflineFixtures.route("r1", 0, LAT1, LON1, LAT2, LON2);
    }

    private interface Edit { void apply(JSONObject o) throws Exception; }

    private static String mutated(Edit change) throws Exception {
        JSONObject o = new JSONObject(route());
        change.apply(o);
        return o.toString();
    }

    private static PrecomputedRoute valid() throws Exception {
        return PrecomputedRoute.parse(route());
    }

    @Test
    public void parsesAndMatchesExactMission() throws Exception {
        PrecomputedRoute r = valid();
        assertEquals(2, r.coords.size());
        assertTrue(r.matches(0, LAT1, LON1, LAT2, LON2));
        assertFalse(r.matches(1, LAT1, LON1, LAT2, LON2));
        assertFalse(r.matches(0, LAT1 + 0.01, LON1, LAT2, LON2));
        assertTrue(r.distanceM > 0);
        assertTrue(r.durationS > 0);
    }

    @Test(expected = OfflineException.class)
    public void rejectsChecksumMismatch() throws Exception {
        PrecomputedRoute.parse(mutated(o -> o.put("checksum", "0".repeat(64))));
    }

    @Test(expected = OfflineException.class)
    public void rejectsSinglePoint() throws Exception {
        PrecomputedRoute.parse(mutated(o -> o.getJSONObject("geometry")
                .put("coordinates", new JSONArray().put(new JSONArray().put(LON1).put(LAT1)))));
    }

    @Test(expected = OfflineException.class)
    public void rejectsShorterThanStraightLine() throws Exception {
        PrecomputedRoute.parse(mutated(o -> {
            o.put("distanceM", 0.001);
            o.put("durationS", 0.001 / 1.4);
        }));
    }

    @Test(expected = OfflineException.class)
    public void rejectsZeroDuration() throws Exception {
        PrecomputedRoute.parse(mutated(o -> o.put("durationS", 0)));
    }

    @Test(expected = OfflineException.class)
    public void rejectsUnrealisticSpeed() throws Exception {
        PrecomputedRoute.parse(mutated(o -> o.put("durationS", 0.001)));
    }

    @Test(expected = OfflineException.class)
    public void rejectsInvalidCoordinate() throws Exception {
        PrecomputedRoute.parse(mutated(o -> {
            JSONArray coords = o.getJSONObject("geometry").getJSONArray("coordinates");
            coords.getJSONArray(coords.length() - 1).put(1, 91);
        }));
    }

    @Test(expected = OfflineException.class)
    public void rejectsBadStage() throws Exception {
        PrecomputedRoute.parse(mutated(o -> o.put("stage", 9)));
    }
}