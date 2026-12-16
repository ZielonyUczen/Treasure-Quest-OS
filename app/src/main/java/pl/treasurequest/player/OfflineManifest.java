package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Walidowany manifest pakietu offline (P12.2b).
 * Ścieżki są względne i płaskie w sensie segmentów; brak "../", absolułów i symlinków nie są tworzone.
 */
final class OfflineManifest {
    static final int SCHEMA_VERSION = 1;
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{2,79}");
    private static final Pattern TOOL = Pattern.compile("[\\p{L}\\p{N} ._/-]{1,80}");

    final int schemaVersion;
    final String packageId;
    final String areaName;
    final String country;
    final double[] bbox;          // west, south, east, north (EPSG:4326)
    final double[] center;        // lat, lon lub pusty
    final int minZoom;
    final int maxZoom;
    final int tileSize;
    final String tileFormat;
    final Instant dataVintage;
    final Instant generated;
    final Instant expires;
    final String dataVintageUtc;
    final String generatedUtc;
    final String expiresUtc;
    final int routeCount;
    final String profile;
    final String attribution;
    final String license;
    final String tool;
    final Long minAppVersion;     // null = brak ograniczenia
    final long maxPackageBytes;
    final List<FileEntry> files;

    static final class FileEntry {
        final String path;
        final long bytes;
        final String sha256;
        FileEntry(String path, long bytes, String sha256) {
            this.path = path; this.bytes = bytes; this.sha256 = sha256;
        }
    }

    private OfflineManifest(JSONObject j) throws OfflineException, JSONException {
        this.schemaVersion = j.getInt("schemaVersion");
        this.packageId = text(j, "packageId", 80);
        if (!ID.matcher(packageId).matches()) throw new OfflineException("Nieprawidłowy packageId");
        this.areaName = text(j, "areaName", 100);
        this.country = text(j, "country", 60);
        this.bbox = numbers(j.getJSONArray("bbox"), 4);
        if (bbox[0] >= bbox[2] || bbox[1] >= bbox[3]) throw new OfflineException("Bbox ma błędne granice");
        if (bbox[2] - bbox[0] > OfflineLimits.MAX_BBOX_SPAN_DEG || bbox[3] - bbox[1] > OfflineLimits.MAX_BBOX_SPAN_DEG)
            throw new OfflineException("Obszar pakietu jest zbyt duży (max 20 stopni)");
        JSONArray c = j.optJSONArray("center");
        if (c == null) center = new double[0];
        else {
            double[] cc = numbers(c, 2);
            if (cc[0] < bbox[1] || cc[0] > bbox[3] || cc[1] < bbox[0] || cc[1] > bbox[2])
                throw new OfflineException("Środek obszaru poza bbox");
            center = cc;
        }
        this.minZoom = j.getInt("minZoom");
        this.maxZoom = j.getInt("maxZoom");
        if (minZoom < OfflineLimits.MIN_ZOOM || maxZoom > OfflineLimits.MAX_ZOOM || minZoom > maxZoom)
            throw new OfflineException("Nieprawidłowy zakres zoomów (0–14)");
        this.tileSize = j.getInt("tileSize");
        if (tileSize != 256 && tileSize != 512) throw new OfflineException("Rozmiar kafla musi być 256 lub 512");
        this.tileFormat = text(j, "tileFormat", 12).toLowerCase(Locale.ROOT);
        if (!tileFormat.equals("png") && !tileFormat.equals("jpg") && !tileFormat.equals("jpeg") && !tileFormat.equals("webp"))
            throw new OfflineException("Nieznany format kafli");
        this.dataVintageUtc = instant(j, "dataVintageUtc").toString();
        this.generatedUtc = instant(j, "generatedUtc").toString();
        this.expiresUtc = instant(j, "expiresUtc").toString();
        this.dataVintage = Instant.parse(dataVintageUtc);
        this.generated = Instant.parse(generatedUtc);
        this.expires = Instant.parse(expiresUtc);
        if (expires.isBefore(dataVintage) || Duration.between(dataVintage, expires).toDays() > OfflineLimits.MAX_EXPIRY_DAYS)
            throw new OfflineException("Ważność pakietu musi wynosić 1–180 dni od dataVintage");
        if (generated.isAfter(expires)) throw new OfflineException("Data generowania poza ważnością");
        this.routeCount = j.getInt("routeCount");
        if (routeCount < 0 || routeCount > OfflineLimits.MAX_ROUTES)
            throw new OfflineException("Nieprawidłowa liczba tras");
        this.profile = text(j, "profile", 20).toLowerCase(Locale.ROOT);
        if (!profile.equals("foot")) throw new OfflineException("Obsługiwany profil to tylko foot");
        this.attribution = text(j, "attribution", 300);
        if (!attribution.toLowerCase(Locale.ROOT).contains("openstreetmap"))
            throw new OfflineException("Brak atrybucji OpenStreetMap");
        this.license = text(j, "license", 40);
        if (!license.equals("ODbL-1.0")) throw new OfflineException("Pakiet musi być na licencji ODbL-1.0");
        this.tool = text(j, "tool", 80);
        if (!TOOL.matcher(tool).matches()) throw new OfflineException("Nieprawidłowa nazwa narzędzia");
        Object minApp = j.opt("minAppVersion");
        if (minApp == null) minAppVersion = null;
        else if (!(minApp instanceof Number)) throw new OfflineException("minAppVersion musi być liczbą");
        else {
            double d = ((Number) minApp).doubleValue();
            if (d < 0 || d != Math.rint(d)) throw new OfflineException("minAppVersion musi być liczbą całkowitą");
            minAppVersion = (long) d;
        }
        long maxPkg = OfflineLimits.MAX_PACKAGE_BYTES;
        Object mp = j.opt("maxPackageBytes");
        if (mp != null) {
            if (!(mp instanceof Number)) throw new OfflineException("maxPackageBytes musi być liczbą");
            long v = ((Number) mp).longValue();
            if (v <= 0 || v > OfflineLimits.MAX_PACKAGE_BYTES) throw new OfflineException("Nieprawidłowy limit pakietu");
            maxPkg = v;
        }
        this.maxPackageBytes = maxPkg;

        JSONArray arr = j.getJSONArray("files");
        if (arr.length() == 0 || arr.length() > OfflineLimits.MAX_FILES)
            throw new OfflineException("Nieprawidłowa liczba plików w manifeście");
        files = new ArrayList<>(arr.length());
        List<String> paths = new ArrayList<>(arr.length());
        long total = 0;
        int routeFiles = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject f = arr.getJSONObject(i);
            String path = safePath(f.getString("path"));
            long size = f.getLong("bytes");
            String sha = f.getString("sha256").toLowerCase(Locale.ROOT);
            if (size <= 0 || size > OfflineLimits.MAX_FILE_BYTES) throw new OfflineException("Nieprawidłowy rozmiar pliku " + path);
            if (!Hex.isSha256(sha)) throw new OfflineException("Nieprawidłowy SHA-256 pliku " + path);
            if (paths.contains(path)) throw new OfflineException("Zduplikowana ścieżka " + path);
            if (path.equals("manifest.json")) throw new OfflineException("Manifest nie może się wskazywać sam siebie");
            paths.add(path);
            total += size;
            if (path.startsWith("routes/") && path.endsWith(".json")) routeFiles++;
            if (path.startsWith("routes/") && !path.endsWith(".json"))
                throw new OfflineException("Plik tras musi mieć rozszerzenie .json");
            files.add(new FileEntry(path, size, sha));
        }
        if (total > maxPackageBytes) throw new OfflineException("Suma plików przekracza limit pakietu");
        if (total > OfflineLimits.MAX_PACKAGE_BYTES) throw new OfflineException("Pakiet przekracza limit 150 MB");
        if (routeFiles != routeCount) throw new OfflineException("routeCount nie zgadza się z plikami tras");
        if (!paths.contains("data/tiles.mbtiles")) throw new OfflineException("Brak archiwum kafli data/tiles.mbtiles");
        if (routeFiles > OfflineLimits.MAX_ROUTES) throw new OfflineException("Zbyt wiele tras");
    }

    private static String text(JSONObject j, String key, int max) throws OfflineException, JSONException {
        if (!j.has(key) || !(j.get(key) instanceof String)) throw new OfflineException("Brak pola tekstowego " + key);
        String s = (String) j.get(key);
        if (s.trim().isEmpty() || s.length() > max) throw new OfflineException("Nieprawidłowe pole " + key);
        return s;
    }

    private static double[] numbers(JSONArray a, int n) throws OfflineException, JSONException {
        if (a == null || a.length() != n) throw new OfflineException("Oczekiwano " + n + " liczb");
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            if (!(a.get(i) instanceof Number)) throw new OfflineException("Liczba współrzędnych musi być liczbą");
            double d = ((Number) a.get(i)).doubleValue();
            if (!Double.isFinite(d)) throw new OfflineException("Nieskończona współrzędna");
            out[i] = d;
        }
        return out;
    }

    private static Instant instant(JSONObject j, String key) throws OfflineException, JSONException {
        String s = text(j, key, 40);
        try {
            return Instant.parse(s);
        } catch (DateTimeParseException e) {
            throw new OfflineException("Nieprawidłowa data " + key);
        }
    }

    static String safePath(String path) throws OfflineException {
        if (path == null || path.isEmpty() || path.length() > 200) throw new OfflineException("Nieprawidłowa ścieżka");
        if (path.startsWith("/") || path.contains("\\") || path.indexOf(':') >= 0)
            throw new OfflineException("Ścieżka absolutna lub niebezpieczna: " + path);
        String[] parts = path.split("/", -1);
        for (String p : parts) {
            if (p.isEmpty() || p.equals(".") || p.equals(".."))
                throw new OfflineException("Ścieżka zawiera niebezpieczny segment: " + path);
        }
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            boolean ok = Character.isLetterOrDigit(c) || c == '/' || c == '.' || c == '-' || c == '_';
            if (!ok) throw new OfflineException("Nieprawidłowy znak w ścieżce: " + path);
        }
        return path;
    }

    static OfflineManifest parse(String json) throws OfflineException {
        if (json == null) throw new OfflineException("Pusty manifest");
        if (json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > OfflineLimits.MAX_MANIFEST_BYTES)
            throw new OfflineException("Manifest przekracza rozmiar");
        try {
            JSONObject j = new JSONObject(json);
            if (j.getInt("schemaVersion") != SCHEMA_VERSION) throw new OfflineException("Nieobsługiwana wersja schematu");
            return new OfflineManifest(j);
        } catch (org.json.JSONException e) {
            throw new OfflineException("Manifest nie jest poprawnym JSON-em lub brakuje pola", e);
        }
    }

    boolean isExpired(long nowMillis) { return expires.toEpochMilli() <= nowMillis; }

    int daysLeft(long nowMillis) {
        return (int) ((expires.toEpochMilli() - nowMillis) / 86400000L);
    }

    boolean warning(long nowMillis) {
        if (isExpired(nowMillis)) return false;
        return daysLeft(nowMillis) <= OfflineLimits.WARN_DAYS;
    }

    boolean critical(long nowMillis) {
        return !isExpired(nowMillis) && daysLeft(nowMillis) <= OfflineLimits.CRITICAL_DAYS;
    }

    boolean covers(double west, double south, double east, double north, int zoom) {
        if (zoom < minZoom || zoom > maxZoom) return false;
        double eps = 1e-9;
        return bbox[0] - eps <= west && bbox[1] - eps <= south && bbox[2] + eps >= east && bbox[3] + eps >= north;
    }

    String expiresUtc() { return expiresUtc; }
    String dataVintageUtc() { return dataVintageUtc; }
    long totalBytes() {
        long t = 0;
        for (FileEntry f : files) t += f.bytes;
        return t;
    }
}