package pl.treasurequest.player;

import org.json.JSONException;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Iterator;

/**
 * Versioned backup envelope for TQ-047 (P11.2). Pure Java: no Android APIs, so
 * every rule below is covered by JVM unit tests.
 *
 * <pre>
 * {
 *   "format": "treasure-quest-backup",
 *   "formatVersion": 1,
 *   "createdAt": "2026-12-16T12:00:00Z",
 *   "game": {
 *     "pack": { ...adventure, normalized to schema_version 1.0... },
 *     "stage": 0..4,
 *     "achievements": { "keys": &gt;=0, "completed": &gt;=0 }
 *   }
 * }
 * </pre>
 *
 * The allowlist is strict: unknown fields are rejected instead of ignored, so a
 * file cannot smuggle session credentials, companion keys or GPS logs into the
 * restored state. The adventure pack itself may contain QR tokens; those belong
 * to the scenario and are restored together with it. No telemetry, no remote
 * lookup, no secrets of the multiplayer/session layer.
 */
final class BackupCodec {
    static final String FORMAT = "treasure-quest-backup";
    static final int FORMAT_VERSION = 1;
    static final int MAX_BYTES = 4_000_000;
    static final int MAX_STAGE = 4;
    static final long MAX_ACHIEVEMENT_COUNT = 100_000_000L;

    private BackupCodec() {}

    static final class Snapshot {
        final String pack;
        final int stage;
        final long keys;
        final long completed;
        final String createdAt;

        Snapshot(String pack, int stage, long keys, long completed, String createdAt) {
            this.pack = pack;
            this.stage = stage;
            this.keys = keys;
            this.completed = completed;
            this.createdAt = createdAt;
        }

        String json() {
            try {
                return new JSONObject()
                        .put("format", FORMAT)
                        .put("formatVersion", FORMAT_VERSION)
                        .put("createdAt", createdAt)
                        .put("game", new JSONObject()
                                .put("pack", new JSONObject(pack))
                                .put("stage", stage)
                                .put("achievements", new JSONObject()
                                        .put("keys", keys)
                                        .put("completed", completed)))
                        .toString();
            } catch (JSONException e) {
                throw new IllegalStateException("kopie nie można zserializować", e);
            }
        }

        String title() {
            try {
                return new JSONObject(pack).optString("title", "Treasure Quest");
            } catch (JSONException e) {
                return "Treasure Quest";
            }
        }
    }

    /** Validates a pack/stage/achievements tuple and returns a canonical envelope. */
    static String encode(String packJson, int stage, long keys, long completed) throws BackupException {
        AdventurePack pack;
        try {
            pack = AdventurePack.parse(packJson);
        } catch (JSONException e) {
            throw new BackupException("INVALID_PACK", "Nieprawidłowy pakiet przygody: " + e.getMessage());
        }
        if (pack.demo()) {
            throw new BackupException("DEMO_PACK", "Kopia demo nie jest obsługiwana – zapisz przygodę terenową.");
        }
        if (stage < 0 || stage > MAX_STAGE) {
            throw new BackupException("INVALID_STAGE", "Etap gry poza zakresem 0–4.");
        }
        if (keys < 0 || completed < 0 || keys > MAX_ACHIEVEMENT_COUNT || completed > MAX_ACHIEVEMENT_COUNT) {
            throw new BackupException("INVALID_ACHIEVEMENTS", "Liczby osiągnięć poza zakresem.");
        }
        String envelope;
        try {
            envelope = new JSONObject()
                    .put("format", FORMAT)
                    .put("formatVersion", FORMAT_VERSION)
                    .put("createdAt", Instant.now().toString())
                    .put("game", new JSONObject()
                            .put("pack", pack.json())
                            .put("stage", stage)
                            .put("achievements", new JSONObject().put("keys", keys).put("completed", completed)))
                    .toString();
        } catch (JSONException e) {
            throw new BackupException("INVALID_PACK", "Nie można zbudować kopii: " + e.getMessage());
        }
        return parse(envelope).json();
    }

    /** Validates a candidate file and returns its canonical envelope (re-serialized). */
    static Snapshot parse(String raw) throws BackupException {
        if (raw == null) {
            throw new BackupException("INVALID_JSON", "Kopia jest pusta.");
        }
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new BackupException("TOO_LARGE", "Kopia przekracza limit " + MAX_BYTES + " bajtów.");
        }
        JSONObject root;
        try {
            root = new JSONObject(raw);
        } catch (JSONException e) {
            throw new BackupException("INVALID_JSON", "Kopia nie jest poprawnym JSON: " + e.getMessage());
        }
        requireKeys(root, "format", "formatVersion", "createdAt", "game");
        if (!FORMAT.equals(root.optString("format"))) {
            throw new BackupException("UNSUPPORTED_FORMAT", "Nie ta kopia zapasowa Treasure Quest.");
        }
        int version = root.optInt("formatVersion", -1);
        if (version != FORMAT_VERSION) {
            throw new BackupException("UNSUPPORTED_VERSION",
                    "Obsługiwana jest tylko wersja " + FORMAT_VERSION + " kopii (znaleziono " + version + ").");
        }
        String createdAt = root.optString("createdAt", "");
        if (createdAt.trim().isEmpty()) {
            throw new BackupException("MISSING_FIELD", "Kopia nie ma daty utworzenia.");
        }
        JSONObject game = root.optJSONObject("game");
        if (game == null) {
            throw new BackupException("MISSING_FIELD", "Kopia nie zawiera sekcji gry.");
        }
        requireKeys(game, "pack", "stage", "achievements");

        JSONObject packObject = game.optJSONObject("pack");
        if (packObject == null) {
            throw new BackupException("INVALID_PACK", "Kopia nie zawiera pakietu przygody.");
        }
        AdventurePack pack;
        try {
            pack = AdventurePack.parse(packObject.toString());
        } catch (JSONException e) {
            throw new BackupException("INVALID_PACK", "Nieprawidłowy pakiet przygody: " + e.getMessage());
        }
        if (pack.demo()) {
            throw new BackupException("DEMO_PACK", "Kopia demo nie jest obsługiwana – przywróć przygodę terenową.");
        }
        if (pack.json().toString().getBytes(StandardCharsets.UTF_8).length > AdventurePack.MAX_BYTES) {
            throw new BackupException("INVALID_PACK", "Pakiet przygody przekracza limit 1 MB.");
        }

        int stage;
        try {
            stage = game.getInt("stage");
        } catch (JSONException e) {
            throw new BackupException("INVALID_STAGE", "Nieprawidłowy etap gry w kopii.");
        }
        if (stage < 0 || stage > MAX_STAGE) {
            throw new BackupException("INVALID_STAGE", "Etap gry poza zakresem 0–4 w kopii.");
        }

        JSONObject achievements = game.optJSONObject("achievements");
        if (achievements == null) {
            throw new BackupException("INVALID_ACHIEVEMENTS", "Kopia nie zawiera osiągnięć.");
        }
        requireKeys(achievements, "keys", "completed");
        long keys;
        long completed;
        try {
            keys = achievements.getLong("keys");
            completed = achievements.getLong("completed");
        } catch (JSONException e) {
            throw new BackupException("INVALID_ACHIEVEMENTS", "Nieprawidłowe osiągnięcia w kopii.");
        }
        if (keys < 0 || completed < 0 || keys > MAX_ACHIEVEMENT_COUNT || completed > MAX_ACHIEVEMENT_COUNT) {
            throw new BackupException("INVALID_ACHIEVEMENTS", "Liczby osiągnięć poza zakresem w kopii.");
        }

        return new Snapshot(pack.json().toString(), stage, keys, completed, createdAt);
    }

    private static void requireKeys(JSONObject object, String... allowed) throws BackupException {
        if (object == null) {
            throw new BackupException("MISSING_FIELD", "Oczekiwano obiektu JSON w kopii.");
        }
        Iterator<String> it = object.keys();
        while (it.hasNext()) {
            String key = it.next();
            boolean known = false;
            for (String allowedKey : allowed) {
                if (allowedKey.equals(key)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                String shown = key.length() > 40 ? key.substring(0, 40) + "…" : key;
                throw new BackupException("UNKNOWN_FIELD", "Niedozwolone pole w kopii: " + shown);
            }
        }
    }
}