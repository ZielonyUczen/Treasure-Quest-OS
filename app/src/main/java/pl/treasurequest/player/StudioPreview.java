package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Read-only preview and validation for Adventure Studio drafts.
 *
 * <p>Preview never saves, never plays and never mutates the draft: it reports what a
 * reader would see and what blocks saving or exporting. JSON schema 1.0 and the
 * legacy 0.1–0.3 documents remain accepted.</p>
 */
final class StudioPreview {
    private static final int MAX_TITLE = 100;
    private static final int MAX_STORY = 2000;
    private static final int MAX_QUESTION = 400;
    private static final int MAX_ANSWER = 100;
    private static final int MAX_HINT = 400;
    private static final int MAX_CLUE = 400;

    enum Severity { ERROR, WARNING }

    static final class Issue {
        final Severity severity;
        final String message;

        Issue(Severity severity, String message) {
            this.severity = severity;
            this.message = message;
        }

        boolean error() {
            return severity == Severity.ERROR;
        }
    }

    static final class Mission {
        final int index;
        final String question;
        final String answer;
        final String hint;
        final String type;
        final boolean geo;
        final double latitude;
        final double longitude;
        final double x;
        final double y;

        Mission(int index, String question, String answer, String hint, String type,
                boolean geo, double latitude, double longitude, double x, double y) {
            this.index = index;
            this.question = question;
            this.answer = answer;
            this.hint = hint;
            this.type = type;
            this.geo = geo;
            this.latitude = latitude;
            this.longitude = longitude;
            this.x = x;
            this.y = y;
        }

        String coordinateLabel() {
            return geo ? fmt(latitude) + ", " + fmt(longitude) : fmt(x) + ", " + fmt(y);
        }

        double distanceTo(Mission next) {
            return geo ? GpsGate.distance(latitude, longitude, next.latitude, next.longitude) : 0;
        }
    }

    static final class Model {
        String title = "";
        String theme = "";
        String difficulty = "";
        String story = "";
        boolean demo;
        boolean audio;
        final boolean geo;
        final List<Mission> missions = new ArrayList<>();
        /** Route points: WGS84 for field packs, 640 × 172 pixels for demo packs. */
        final List<double[]> route = new ArrayList<>();
        final List<Issue> issues = new ArrayList<>();
        double[] segmentMeters = new double[0];
        double routeMeters;
        double minLat = 90;
        double maxLat = -90;
        double minLon = 180;
        double maxLon = -180;

        Model(boolean geo) {
            this.geo = geo;
        }

        int errors() {
            int count = 0;
            for (Issue issue : issues) if (issue.error()) count++;
            return count;
        }

        int warnings() {
            int count = 0;
            for (Issue issue : issues) if (!issue.error()) count++;
            return count;
        }

        boolean ready() {
            return errors() == 0;
        }
    }

    private StudioPreview() {
    }

    static Model preview(JSONObject pack) {
        if (pack == null) {
            Model empty = new Model(false);
            issue(empty, Severity.ERROR, "Brak pakietu przygody.");
            return empty;
        }
        Model model = new Model(!"simulation_pixels".equals(pack.optString("coordinate_system", "")));
        try {
            String coordinateSystem = pack.optString("coordinate_system", "");
            if (coordinateSystem.isEmpty()) {
                issue(model, Severity.ERROR, "Brak układu współrzędnych.");
            } else if (!"simulation_pixels".equals(coordinateSystem)
                    && !"WGS84".equals(coordinateSystem)) {
                issue(model, Severity.ERROR, "Nieznany układ współrzędnych: " + coordinateSystem);
            }
            model.demo = "simulation_pixels".equals(coordinateSystem);

            String version = pack.optString("schema_version", "");
            if (!version.isEmpty() && !isLegacy(version) && !"1.0".equals(version)) {
                issue(model, Severity.ERROR, "Nieobsługiwana wersja pakietu: " + version);
            }

            model.title = text(pack, "title", MAX_TITLE, model);
            model.theme = text(pack, "theme", 30, model);
            if (!model.theme.isEmpty()) {
                QuestTheme parsed = QuestTheme.parse(model.theme);
                if (!parsed.title.equalsIgnoreCase(model.theme)) {
                    issue(model, Severity.ERROR, "Nieznany motyw: " + model.theme);
                }
            }

            Object difficulty = pack.opt("difficulty");
            if (difficulty instanceof String) {
                model.difficulty = (String) difficulty;
                if (model.difficulty.trim().isEmpty()) {
                    issue(model, Severity.WARNING, "Brak etykiety trudności.");
                }
            } else if (difficulty != null) {
                issue(model, Severity.ERROR, "Pole difficulty musi być tekstem.");
            }

            Object story = pack.opt("story");
            if (story instanceof String) {
                model.story = (String) story;
                if (model.story.trim().isEmpty()) {
                    issue(model, Severity.WARNING, "Brak wprowadzenia fabularnego.");
                } else if (model.story.length() > MAX_STORY) {
                    issue(model, Severity.ERROR, "Fabuła: maksymalnie 2000 znaków.");
                }
            } else if (story != null) {
                issue(model, Severity.ERROR, "Pole story musi być tekstem.");
            }

            Object audio = pack.opt("audio");
            if (audio instanceof Boolean) {
                model.audio = (Boolean) audio;
            } else if (audio != null) {
                issue(model, Severity.ERROR, "Pole audio musi być logiczne.");
            }

            JSONArray missions = pack.optJSONArray("missions");
            if (missions == null || missions.length() != 3) {
                issue(model, Severity.ERROR, "Wymagane trzy misje.");
            } else {
                Set<String> tokens = new LinkedHashSet<>();
                for (int i = 0; i < 3; i++) {
                    JSONObject raw = missions.optJSONObject(i);
                    if (raw == null) {
                        issue(model, Severity.ERROR, "Misja " + (i + 1) + " nie jest obiektem.");
                        continue;
                    }
                    model.missions.add(mission(raw, i, model.demo, tokens, model));
                    Mission added=model.missions.get(model.missions.size() - 1);
                    if (added.geo) model.route.add(new double[]{added.latitude, added.longitude});
                    else model.route.add(new double[]{added.x, added.y});
                }
            }

            JSONObject treasure = pack.optJSONObject("treasure");
            if (treasure == null) {
                issue(model, Severity.ERROR, "Wymagany obiekt skarbu.");
            } else if (model.demo) {
                Double x = number(treasure, "x");
                Double y = number(treasure, "y");
                if (x == null || y == null || !DemoRules.point(x, y)) {
                    issue(model, Severity.ERROR, "Skarb: punkt poza mapą 640 × 172.");
                } else {
                    model.route.add(new double[]{x, y});
                }
                Object physical = treasure.opt("physical");
                if (physical instanceof Boolean && (Boolean) physical) {
                    issue(model, Severity.WARNING, "Skarb fizyczny: symulacja nie obsługuje zamka mechanicznego.");
                }
            } else {
                JSONArray location = treasure.optJSONArray("location");
                Double latitude = coordinate(location, 0);
                Double longitude = coordinate(location, 1);
                if (latitude == null || longitude == null || !GpsGate.valid(latitude, longitude)) {
                    issue(model, Severity.ERROR, "Skarb: wymagane poprawne współrzędne WGS84.");
                } else {
                    model.route.add(new double[]{latitude, longitude});
                }
            }

            if (!model.demo) {
                JSONArray start = pack.optJSONArray("start");
                Double latitude = coordinate(start, 0);
                Double longitude = coordinate(start, 1);
                if (latitude == null || longitude == null || !GpsGate.valid(latitude, longitude)) {
                    issue(model, Severity.ERROR, "Punkt startowy: wymagane poprawne współrzędne WGS84.");
                } else {
                    model.route.add(0, new double[]{latitude, longitude});
                }
            }

            computeRoute(model);
        } catch (Exception e) {
            issue(model, Severity.ERROR, "Pakiet nieprawidłowy: " + e.getMessage());
        }
        return model;
    }

    private static boolean isLegacy(String version) {
        return "0.1".equals(version) || "0.2".equals(version) || "0.3".equals(version);
    }

    private static Mission mission(JSONObject raw, int index, boolean demo, Set<String> tokens, Model model) {
        String question = text(raw, "q", MAX_QUESTION, model);
        String answer = text(raw, "a", MAX_ANSWER, model);
        String hint = text(raw, "hint", MAX_HINT, model);
        String type = CameraMissions.type(raw);
        if (!CameraMissionRules.type(type)) {
            issue(model, Severity.ERROR, "Misja " + (index + 1) + ": nieznany typ zadania.");
        }
        boolean geo = !demo;
        double latitude = 0;
        double longitude = 0;
        double x = 0;
        double y = 0;
        if (demo) {
            if (!CameraMissionRules.TEXT.equals(type)) {
                issue(model, Severity.ERROR, "Misja " + (index + 1) + ": tryb demo nie obsługuje zadań QR.");
            }
            if (raw.has("camera_token") || raw.has("camera_clue")) {
                issue(model, Severity.ERROR, "Misja " + (index + 1) + ": tryb demo nie może zawierać znaczników terenowych.");
            }
            Double pointX = number(raw, "x");
            Double pointY = number(raw, "y");
            if (pointX == null || pointY == null || !DemoRules.point(pointX, pointY)) {
                issue(model, Severity.ERROR, "Misja " + (index + 1) + ": punkt poza mapą 640 × 172.");
            } else {
                x = pointX;
                y = pointY;
            }
        } else {
            JSONArray location = raw.optJSONArray("location");
            Double latitudeValue = coordinate(location, 0);
            Double longitudeValue = coordinate(location, 1);
            if (latitudeValue == null || longitudeValue == null || !GpsGate.valid(latitudeValue, longitudeValue)) {
                issue(model, Severity.ERROR, "Misja " + (index + 1) + ": wymagane poprawne współrzędne WGS84.");
            } else {
                latitude = latitudeValue;
                longitude = longitudeValue;
            }
            Double radius = number(raw, "radius_m");
            if (radius != null && (radius < 10 || radius > 80)) {
                issue(model, Severity.ERROR, "Misja " + (index + 1) + ": promień musi wynosić 10–80 m.");
            }
            if (!CameraMissionRules.TEXT.equals(type)) {
                String token = raw.optString("camera_token", "");
                if (!CameraMissionRules.token(token)) {
                    issue(model, Severity.ERROR, "Misja " + (index + 1) + ": nieprawidłowy znacznik QR.");
                } else if (!tokens.add(token)) {
                    issue(model, Severity.ERROR, "Misja " + (index + 1) + ": powtórzony znacznik QR.");
                }
                Object clue = raw.opt("camera_clue");
                if (!(clue instanceof String) || ((String) clue).trim().isEmpty()) {
                    issue(model, Severity.ERROR, "Misja " + (index + 1) + ": wymagany opis znaleziska (1–400 znaków).");
                } else if (((String) clue).length() > MAX_CLUE) {
                    issue(model, Severity.ERROR, "Misja " + (index + 1) + ": opis znaleziska ma więcej niż 400 znaków.");
                }
            }
        }
        return new Mission(index + 1, question, answer, hint, type, geo, latitude, longitude, x, y);
    }

    private static void computeRoute(Model model) {
        int segments = Math.max(0, model.route.size() - 1);
        model.segmentMeters = new double[segments];
        model.routeMeters = 0;
        for (int i = 0; i < segments; i++) {
            double[] from = model.route.get(i);
            double[] to = model.route.get(i + 1);
            if (model.geo && from.length == 2 && to.length == 2) {
                model.segmentMeters[i] = GpsGate.distance(from[0], from[1], to[0], to[1]);
                model.routeMeters += model.segmentMeters[i];
            }
        }
        if (model.demo) {
            model.minLat = 0;
            model.maxLat = 172;
            model.minLon = 0;
            model.maxLon = 640;
            return;
        }
        boolean any = false;
        for (double[] point : model.route) {
            if (point.length == 2) {
                model.minLat = Math.min(model.minLat, point[0]);
                model.maxLat = Math.max(model.maxLat, point[0]);
                model.minLon = Math.min(model.minLon, point[1]);
                model.maxLon = Math.max(model.maxLon, point[1]);
                any = true;
            }
        }
        if (!any) {
            model.minLat = 0;
            model.maxLat = 0;
            model.minLon = 0;
            model.maxLon = 0;
            return;
        }
        double paddingLat = Math.max(0.0005, (model.maxLat - model.minLat) * 0.05);
        double paddingLon = Math.max(0.0005, (model.maxLon - model.minLon) * 0.05);
        model.minLat -= paddingLat;
        model.maxLat += paddingLat;
        model.minLon -= paddingLon;
        model.maxLon += paddingLon;
    }

    private static String text(JSONObject object, String key, int max, Model model) {
        Object value = object.opt(key);
        if (!(value instanceof String)) {
            issue(model, Severity.ERROR, "Pole " + key + " musi być tekstem.");
            return "";
        }
        String text = (String) value;
        if (text.trim().isEmpty()) {
            issue(model, Severity.ERROR, "Pole " + key + " nie może być puste.");
            return text;
        }
        if (text.length() > max) {
            issue(model, Severity.ERROR, "Pole " + key + " ma więcej niż " + max + " znaków.");
        }
        return text;
    }

    private static Double number(JSONObject object, String key) {
        Object value = object.opt(key);
        return value instanceof Number ? ((Number) value).doubleValue() : null;
    }

    private static Double coordinate(JSONArray array, int index) {
        if (array == null || index >= array.length()) return null;
        Object value = array.opt(index);
        return value instanceof Number ? ((Number) value).doubleValue() : null;
    }

    private static void issue(Model model, Severity severity, String message) {
        model.issues.add(new Issue(severity, message));
    }

    static String fmt(double value) {
        if (!Double.isFinite(value)) return "—";
        String text = String.format(Locale.ROOT, "%.6f", value);
        while (text.endsWith("0")) text = text.substring(0, text.length() - 1);
        if (text.endsWith(".")) text = text.substring(0, text.length() - 1);
        return text;
    }

    static String meters(double value) {
        return String.format(Locale.ROOT, "%.0f m", value);
    }
}