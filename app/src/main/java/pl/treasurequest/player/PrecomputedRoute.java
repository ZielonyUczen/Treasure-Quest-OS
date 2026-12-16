package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Trasa wstępnie policzona (P12.2d): polilinia po sieci drogowej dla zadanego startu/celu/profilu.
 * Nie jest turn-by-turn i nie przelicza się na żywo; bez grafu nie wolno jej udawać trasy.
 */
final class PrecomputedRoute {
    final String routeId;
    final String mission;
    final int stage;
    final String profile;
    final List<double[]> coords;   // [lon, lat] — kolejność GeoJSON
    final double distanceM;
    final double durationS;
    final String engine;
    final String engineVersion;
    final String sourceDataVintage;
    final String checksum;
    final Instant generated;

    private PrecomputedRoute(String routeId, String mission, int stage, String profile,
                             List<double[]> coords, double distanceM, double durationS,
                             String engine, String engineVersion, String sourceDataVintage,
                             String checksum, Instant generated) {
        this.routeId = routeId; this.mission = mission; this.stage = stage; this.profile = profile;
        this.coords = coords; this.distanceM = distanceM; this.durationS = durationS;
        this.engine = engine; this.engineVersion = engineVersion;
        this.sourceDataVintage = sourceDataVintage; this.checksum = checksum; this.generated = generated;
    }

    static PrecomputedRoute parse(String json) throws OfflineException {
        if (json == null) throw new OfflineException("Pusty plik trasy");
        try {
            return parseObject(new JSONObject(json));
        } catch (JSONException e) {
            throw new OfflineException("Trasa nie jest poprawnym JSON-em lub brakuje pola", e);
        }
    }

    private static PrecomputedRoute parseObject(JSONObject j) throws OfflineException, JSONException {
        String routeId = text(j, "routeId", 80);
        if (!routeId.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,79}"))
            throw new OfflineException("Nieprawidłowy routeId");
        String mission = text(j, "mission", 80);
        int stage = j.getInt("stage");
        if (stage < 0 || stage > 3) throw new OfflineException("Nieprawidłowy etap trasy");
        String profile = text(j, "profile", 20).toLowerCase(Locale.ROOT);
        if (!profile.equals("foot")) throw new OfflineException("Trasa musi mieć profil foot");
        JSONObject geo = j.getJSONObject("geometry");
        if (!"LineString".equals(geo.optString("type"))) throw new OfflineException("Geometria musi być LineString");
        JSONArray arr = geo.getJSONArray("coordinates");
        if (arr.length() < OfflineLimits.MIN_ROUTE_POINTS || arr.length() > OfflineLimits.MAX_ROUTE_POINTS)
            throw new OfflineException("Nieprawidłowa liczba punktów trasy");
        List<double[]> coords = new ArrayList<>(arr.length());
        for (int i = 0; i < arr.length(); i++) {
            JSONArray p = arr.getJSONArray(i);
            if (p.length() < 2) throw new OfflineException("Punkt trasy musi mieć długość i szerokość");
            double lon = p.getDouble(0), lat = p.getDouble(1);
            if (!Double.isFinite(lon) || !Double.isFinite(lat) || Math.abs(lon) > 180 || Math.abs(lat) > 90)
                throw new OfflineException("Nieprawidłowa współrzędna trasy");
            coords.add(new double[]{lon, lat});
        }
        double distance = j.getDouble("distanceM");
        double duration = j.getDouble("durationS");
        if (!Double.isFinite(distance) || distance <= 0) throw new OfflineException("Nieprawidłowy dystans trasy");
        if (!Double.isFinite(duration) || duration <= 0) throw new OfflineException("Nieprawidłowy czas trasy");
        double speed = distance / duration;
        if (speed < OfflineLimits.MIN_SPEED_MPS || speed > OfflineLimits.MAX_SPEED_MPS)
            throw new OfflineException("Nierealna prędkość trasy");
        double straight = GpsGate.distance(coords.get(0)[1], coords.get(0)[0],
                coords.get(coords.size() - 1)[1], coords.get(coords.size() - 1)[0]);
        if (distance < straight * OfflineLimits.MIN_DISTANCE_RATIO)
            throw new OfflineException("Dystans krótszy niż linia prosta");
        String engine = text(j, "engine", 60);
        String engineVersion = text(j, "engineVersion", 60);
        String vintage = text(j, "sourceDataVintage", 40);
        try {
            Instant.parse(vintage);
        } catch (DateTimeParseException e) {
            throw new OfflineException("Nieprawidłowa data danych źródłowych");
        }
        String checksum = text(j, "checksum", 80);
        if (checksum.startsWith("sha256:")) checksum = checksum.substring(7);
        if (!Hex.isSha256(checksum)) throw new OfflineException("Nieprawidłowy checksum trasy");
        if (!checksum.equals(canonicalChecksum(coords)))
            throw new OfflineException("Checksum trasy nie zgadza się z geometrią");
        Instant generated = null;
        if (j.has("generatedUtc")) {
            try {
                generated = Instant.parse(text(j, "generatedUtc", 40));
            } catch (DateTimeParseException e) {
                throw new OfflineException("Nieprawidłowa data generowania trasy");
            }
        }
        return new PrecomputedRoute(routeId, mission, stage, profile, coords, distance, duration,
                engine, engineVersion, vintage, checksum, generated);
    }

    static String canonicalChecksum(List<double[]> coords) {
        StringBuilder sb = new StringBuilder();
        for (double[] c : coords) {
            sb.append(String.format(Locale.ROOT, "%.6f,%.6f;", c[0], c[1]));
        }
        return Hex.sha256(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    boolean matches(int stage, double startLat, double startLon, double targetLat, double targetLon) {
        if (this.stage != stage) return false;
        double[] first = coords.get(0), last = coords.get(coords.size() - 1);
        double startError = GpsGate.distance(first[1], first[0], startLat, startLon);
        double targetError = GpsGate.distance(last[1], last[0], targetLat, targetLon);
        return startError <= OfflineLimits.ENDPOINT_TOLERANCE_M
                && targetError <= OfflineLimits.ENDPOINT_TOLERANCE_M;
    }

    private static String text(JSONObject j, String key, int max) throws OfflineException, JSONException {
        if (!j.has(key) || !(j.get(key) instanceof String)) throw new OfflineException("Brak pola tekstowego " + key);
        String s = (String) j.get(key);
        if (s.trim().isEmpty() || s.length() > max) throw new OfflineException("Nieprawidłowe pole " + key);
        return s;
    }
}