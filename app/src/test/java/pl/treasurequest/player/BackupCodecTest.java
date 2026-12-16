package pl.treasurequest.player;

import org.json.JSONObject;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * TQ-047 envelope: version gate, strict allowlist, pack/stage/achievement
 * validation and canonical re-serialization. No Android APIs involved.
 */
public class BackupCodecTest {
    private static final String PACK = BackupFixtures.normalizedFieldPack();

    private static BackupCodec.Snapshot snapshot(int stage, int keys, long completed) throws BackupException {
        return BackupCodec.parse(BackupCodec.encode(PACK, stage, keys, completed));
    }

    @Test public void roundTripKeepsPackStageAndAchievements() throws Exception {
        BackupCodec.Snapshot s = snapshot(2, 7, 3);
        assertEquals(2, s.stage);
        assertEquals(7, s.keys);
        assertEquals(3, s.completed);
        assertEquals("Test kopii", s.title());
        assertEquals(PACK, s.pack); // normalized pack, identical bytes
        assertEquals(BackupCodec.FORMAT_VERSION, new JSONObject(s.json()).getInt("formatVersion"));
    }

    @Test public void envelopeHasStrictAllowList() throws Exception {
        JSONObject root = new JSONObject(snapshot(0, 0, 0).json());
        Set<String> top = new HashSet<>();
        root.keys().forEachRemaining(top::add);
        assertEquals(4, top.size());
        assertTrue(top.contains("format"));
        assertTrue(top.contains("formatVersion"));
        assertTrue(top.contains("createdAt"));
        assertTrue(top.contains("game"));

        JSONObject game = root.getJSONObject("game");
        Set<String> gameKeys = new HashSet<>();
        game.keys().forEachRemaining(gameKeys::add);
        assertEquals(3, gameKeys.size());
        assertTrue(gameKeys.contains("pack"));
        assertTrue(gameKeys.contains("stage"));
        assertTrue(gameKeys.contains("achievements"));

        JSONObject achievements = game.getJSONObject("achievements");
        Set<String> achievementKeys = new HashSet<>();
        achievements.keys().forEachRemaining(achievementKeys::add);
        assertEquals(2, achievementKeys.size());
        assertTrue(achievementKeys.contains("keys"));
        assertTrue(achievementKeys.contains("completed"));
    }

    @Test public void legacyPackIsMigratedToSchemaOne() throws Exception {
        BackupCodec.Snapshot s = BackupCodec.parse(
            BackupCodec.encode(BackupFixtures.legacyFieldPack(), 4, 1, 1));
        JSONObject pack = new JSONObject(s.pack);
        assertEquals("1.0", pack.getString("schema_version"));
        assertEquals("field", pack.getString("play_mode"));
        assertEquals("WGS84", pack.getString("coordinate_system"));
        assertEquals(4, s.stage);
        assertEquals(3, pack.getJSONArray("missions").length());
    }

    @Test public void rejectsInvalidJson() {
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse("to nie jest jsonem"));
        assertEquals("INVALID_JSON", e.code);
    }

    @Test public void rejectsJsonArray() {
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse("[1,2,3]"));
        assertEquals("INVALID_JSON", e.code);
    }

    @Test public void rejectsOversizedPayload() {
        String huge = "{\n\"pad\": \"" + "x".repeat(BackupCodec.MAX_BYTES + 10) + "\"}\n";
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(huge));
        assertEquals("TOO_LARGE", e.code);
    }

    @Test public void rejectsUnsupportedFormat() throws Exception {
        String envelope = BackupCodec.encode(PACK, 1, 0, 0);
        String other = envelope.replaceFirst("\\\"format\\\":\\\"[^\\\"]*\\\"",
            "\"format\":\"other-backup\"");
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(other));
        assertEquals("UNSUPPORTED_FORMAT", e.code);
    }

    @Test public void rejectsFutureVersion() throws Exception {
        String envelope = BackupCodec.encode(PACK, 1, 0, 0);
        String newer = envelope.replaceFirst("\"formatVersion\":\\d+", "\"formatVersion\":99");
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(newer));
        assertEquals("UNSUPPORTED_VERSION", e.code);
    }

    @Test public void rejectsUnknownTopLevelField() throws Exception {
        JSONObject root = new JSONObject(BackupCodec.encode(PACK, 1, 0, 0));
        root.put("note", "nie powinno tu być");
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(root.toString()));
        assertEquals("UNKNOWN_FIELD", e.code);
    }

    @Test public void rejectsUnknownGameField() throws Exception {
        String envelope = BackupCodec.encode(PACK, 1, 0, 0);
        JSONObject root = new JSONObject(envelope);
        root.getJSONObject("game").put("sessionKey", "secret");
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(root.toString()));
        assertEquals("UNKNOWN_FIELD", e.code);
    }

    @Test public void rejectsMissingCreatedAt() throws Exception {
        String envelope = BackupCodec.encode(PACK, 1, 0, 0);
        JSONObject root = new JSONObject(envelope);
        root.remove("createdAt");
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.parse(root.toString()));
        assertEquals("MISSING_FIELD", e.code);
    }

    @Test public void rejectsStagesOutsideZeroToFour() throws Exception {
        for (int stage : new int[]{-1, 5, 42}) {
            final int bad = stage;
            BackupException e = assertThrows(BackupException.class,
                () -> BackupCodec.encode(PACK, bad, 0, 0));
            assertEquals("INVALID_STAGE", e.code);
        }
    }

    @Test public void rejectsNegativeAchievementCounts() throws Exception {
        BackupException negativeKeys = assertThrows(BackupException.class,
            () -> BackupCodec.encode(PACK, 1, -1, 0));
        assertEquals("INVALID_ACHIEVEMENTS", negativeKeys.code);
        BackupException negativeCompleted = assertThrows(BackupException.class,
            () -> BackupCodec.encode(PACK, 1, 0, -1));
        assertEquals("INVALID_ACHIEVEMENTS", negativeCompleted.code);
    }

    @Test public void rejectsOversizedAchievementCounts() throws Exception {
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.encode(PACK, 1, 0, BackupCodec.MAX_ACHIEVEMENT_COUNT + 1));
        assertEquals("INVALID_ACHIEVEMENTS", e.code);
    }

    @Test public void rejectsInvalidPack() throws Exception {
        String brokenPack = "{\"schema_version\":\"1.0\",\"coordinate_system\":\"WGS84\",\"title\":\"x\"}";
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.encode(brokenPack, 1, 0, 0));
        assertEquals("INVALID_PACK", e.code);
    }

    @Test public void rejectsOversizedPack() throws Exception {
        String huge = new JSONObject(PACK).put("pad", "x".repeat(1_100_000)).toString();
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.encode(huge, 1, 0, 0));
        assertEquals("INVALID_PACK", e.code);
    }

    @Test public void rejectsDemoPack() throws Exception {
        String demo = DemoPack.sample(QuestTheme.PIRATE).toString();
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.encode(demo, 0, 0, 0));
        assertEquals("DEMO_PACK", e.code);
    }

    @Test public void rejectsNullPack() {
        BackupException e = assertThrows(BackupException.class,
            () -> BackupCodec.encode(null, 0, 0, 0));
        assertEquals("INVALID_PACK", e.code);
    }

    @Test public void parseIsIdempotent() throws Exception {
        String canonical = BackupCodec.encode(PACK, 3, 12, 2);
        assertEquals(canonical, BackupCodec.parse(canonical).json());
        assertEquals(canonical, BackupCodec.parse(BackupCodec.parse(canonical).json()).json());
    }
}