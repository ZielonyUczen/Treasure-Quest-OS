package pl.treasurequest.player;

import org.json.JSONObject;

/** Shared fixtures for backup tests; uses the production pack builder only. */
final class BackupFixtures {
    private BackupFixtures() {}

    static String fieldPack() {
        try {
            return buildFieldPack();
        } catch (Exception e) {
            throw new IllegalStateException("Nie można zbudować fixture'u przygody", e);
        }
    }

    private static String buildFieldPack() throws Exception {
        String[][] words = {{"Zagadka", "stół", "Hint"}, {"Znajdź mapę", "3", "Hint"}, {"Odszukaj klucz", "klucz", "Hint"}};
        String[] types = {"text", "text", "text"};
        String[] clues = {"", "", ""};
        String[] tokens = {"", "", ""};
        JSONObject pack = StudioDraft.build(StudioDraft.template(QuestTheme.PIRATE, true),
            "Test kopii", QuestTheme.PIRATE, "Łatwy", "Fabuła testowa", false,
            words, types, clues, tokens,
            new double[][]{{51.50, -0.1}, {51.501, -0.1}, {51.502, -0.1}, {51.503, -0.1}, {51.504, -0.1}});
        return pack.toString();
    }

    static String normalizedFieldPack() {
        try {
            return AdventurePack.parse(fieldPack()).json().toString();
        } catch (Exception e) {
            throw new IllegalStateException("Nie można znormalizować fixture'u", e);
        }
    }

    /** A pack with schema_version/play_mode removed, as older exports had them. */
    static String legacyFieldPack() {
        try {
            JSONObject pack = new JSONObject(normalizedFieldPack());
            pack.remove("schema_version");
            pack.remove("play_mode");
            return pack.toString();
        } catch (Exception e) {
            throw new IllegalStateException("Nie można zbudować fixture'u legacy", e);
        }
    }
}