package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

/** Fixture: poprawny pakiet z jedną trasą i pomocnicze źródło plików. */
final class OfflineFixtures {
    static final String VINTAGE = "2026-11-01T00:00:00Z";
    static final String GENERATED = "2026-11-02T00:00:00Z";
    static final String EXPIRY = "2027-01-01T00:00:00Z";

    static final double[] BBOX = {20.5, 51.8, 22.5, 52.8};

    static String route(String id, int stage, double lat1, double lon1, double lat2, double lon2) throws Exception {
        double distance = GpsGate.distance(lat1, lon1, lat2, lon2);
        double duration = distance / 1.4;
        double[] c1 = {lon1, lat1}, c2 = {lon2, lat2};
        String checksum = PrecomputedRoute.canonicalChecksum(List.of(c1, c2));
        JSONObject o = new JSONObject();
        o.put("routeId", id);
        o.put("mission", "Misja " + (stage + 1));
        o.put("stage", stage);
        o.put("profile", "foot");
        JSONArray coords = new JSONArray();
        coords.put(new JSONArray().put(lon1).put(lat1));
        coords.put(new JSONArray().put(lon2).put(lat2));
        JSONObject geo = new JSONObject();
        geo.put("type", "LineString");
        geo.put("coordinates", coords);
        o.put("geometry", geo);
        o.put("distanceM", Math.round(distance * 1000.0) / 1000.0);
        o.put("durationS", Math.round(duration * 1000.0) / 1000.0);
        o.put("engine", "OSRM");
        o.put("engineVersion", "test-1.0");
        o.put("sourceDataVintage", VINTAGE);
        o.put("checksum", "sha256:" + checksum);
        return o.toString();
    }

    /** Tworzy katalog pakietu: manifest.json + SHA256SUMS + data/routes. */
    static File packageDir(File root, String packageId, String routeJson, byte[] tiles) throws Exception {
        File dir = new File(root, packageId);
        Files.createDirectories(new File(dir, "data").toPath());
        Files.createDirectories(new File(dir, "routes").toPath());
        File tile = new File(dir, "data/tiles.mbtiles");
        File route = new File(dir, "routes/r1.json");
        Files.write(tile.toPath(), tiles);
        Files.write(route.toPath(), routeJson.getBytes(StandardCharsets.UTF_8));

        JSONObject manifest = new JSONObject();
        manifest.put("schemaVersion", 1);
        manifest.put("packageId", packageId);
        manifest.put("areaName", "Obszar testowy");
        manifest.put("country", "Polska");
        manifest.put("bbox", new JSONArray().put(BBOX[0]).put(BBOX[1]).put(BBOX[2]).put(BBOX[3]));
        manifest.put("minZoom", 0);
        manifest.put("maxZoom", 14);
        manifest.put("tileSize", 256);
        manifest.put("tileFormat", "png");
        manifest.put("dataVintageUtc", VINTAGE);
        manifest.put("generatedUtc", GENERATED);
        manifest.put("expiresUtc", EXPIRY);
        manifest.put("routeCount", 1);
        manifest.put("profile", "foot");
        manifest.put("attribution", "© OpenStreetMap contributors");
        manifest.put("license", "ODbL-1.0");
        manifest.put("tool", "tq-offline-test/1.0");
        JSONArray files = new JSONArray();
        files.put(fileEntry("data/tiles.mbtiles", tile));
        files.put(fileEntry("routes/r1.json", route));
        manifest.put("files", files);
        File manifestFile = new File(dir, "manifest.json");
        Files.write(manifestFile.toPath(), manifest.toString().getBytes(StandardCharsets.UTF_8));

        StringBuilder sums = new StringBuilder();
        sums.append(sha(manifestFile) + "  manifest.json\n");
        sums.append(sha(tile) + "  data/tiles.mbtiles\n");
        sums.append(sha(route) + "  routes/r1.json\n");
        Files.write(new File(dir, "SHA256SUMS").toPath(), sums.toString().getBytes(StandardCharsets.UTF_8));
        return dir;
    }

    private static JSONObject fileEntry(String path, File file) throws Exception {
        JSONObject o = new JSONObject();
        o.put("path", path);
        o.put("bytes", file.length());
        o.put("sha256", sha(file));
        return o;
    }

    static String sha(File file) throws Exception {
        return Hex.sha256(Files.newInputStream(file.toPath()), Long.MAX_VALUE);
    }

    static final class DirSource implements OfflinePackageSource {
        final File root;
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        final int cancelBeforeOpen;
        final long cancelAfterBytes;
        final AtomicInteger opens = new AtomicInteger();

        DirSource(File root, int cancelBeforeOpen, long cancelAfterBytes) {
            this.root = root;
            this.cancelBeforeOpen = cancelBeforeOpen;
            this.cancelAfterBytes = cancelAfterBytes;
        }

        @Override
        public InputStream open(String path) throws IOException {
            if (cancelled.get()) throw new IOException("Anulowano");
            int n = opens.incrementAndGet();
            if (cancelBeforeOpen > 0 && n >= cancelBeforeOpen) cancelled.set(true);
            InputStream in = new FileInputStream(new File(root, path));
            if (cancelAfterBytes > 0 && path.equals("data/tiles.mbtiles")) {
                return new FilterInputStream(in) {
                    long total;

                    @Override
                    public int read(byte[] b, int off, int len) throws IOException {
                        int r = super.read(b, off, len);
                        if (r > 0) {
                            total += r;
                            if (total >= cancelAfterBytes) cancelled.set(true);
                        }
                        return r;
                    }
                };
            }
            return in;
        }
    }
}