package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class StudioPreviewTest {
    private final String[][] words={{"Pytanie 1","tak","Hint"},{"Pytanie 2","nie","Hint"},{"Pytanie 3","3","Hint"}};
    private final String[] types={"qr_clue","qr_item","text"};
    private final String[] clues={"Mapa","Klucz",""};
    private final String[] tokens={"TQITEM:0123456789abcdef","TQITEM:abcdef0123456789",""};
    private final double[][] points={{51.50,-.1},{51.501,-.1},{51.502,-.1},{51.503,-.1},{51.504,-.1}};

    private JSONObject fieldDraft() throws Exception {
        JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,true);
        return StudioDraft.build(draft,"Wyprawa herbaty",QuestTheme.EXPLORER,"Średni","Szukaj mapy w parku.",true,words,types,clues,tokens,points);
    }

    @Test public void fieldDraftHasFullRouteAndNoIssues()throws Exception{
        StudioPreview.Model model=StudioPreview.preview(fieldDraft());
        assertEquals(0,model.errors());
        assertEquals(0,model.warnings());
        assertTrue(model.ready());
        assertFalse(model.demo);
        assertTrue(model.geo);
        assertEquals(3,model.missions.size());
        assertEquals(5,model.route.size());
        assertEquals(4,model.segmentMeters.length);
        assertTrue(model.routeMeters>0);
        assertTrue(model.minLat<model.maxLat);
        assertTrue(model.minLon<model.maxLon);
    }

    @Test public void demoDraftHasFourPixelPointsAndNoIssues()throws Exception{
        StudioPreview.Model model=StudioPreview.preview(StudioDraft.template(QuestTheme.PIRATE,false));
        assertEquals(0,model.errors());
        assertEquals(0,model.warnings());
        assertTrue(model.demo);
        assertFalse(model.geo);
        assertEquals(4,model.route.size());
        assertEquals(0.0,model.routeMeters,0.0001);
        assertEquals(640.0,model.maxLon,0.0001);
        assertEquals(172.0,model.maxLat,0.0001);
    }

    @Test public void invalidCoordinateIsReportedAndDraftUnchanged()throws Exception{
        JSONObject draft=fieldDraft();
        draft.getJSONArray("missions").getJSONObject(0).getJSONArray("location").put(0,91);
        String afterMutation=draft.toString();
        StudioPreview.Model model=StudioPreview.preview(draft);
        assertTrue(model.errors()>0);
        assertFalse(model.ready());
        assertEquals(afterMutation,draft.toString());
    }

    @Test public void duplicateQrTokenIsReportedAndDraftUnchanged()throws Exception{
        JSONObject draft=fieldDraft();
        draft.getJSONArray("missions").getJSONObject(1).put("camera_token",draft.getJSONArray("missions").getJSONObject(0).getString("camera_token"));
        String afterMutation=draft.toString();
        StudioPreview.Model model=StudioPreview.preview(draft);
        assertTrue(model.errors()>0);
        assertEquals(afterMutation,draft.toString());
    }

    @Test public void missingQrClueIsReportedAndDraftUnchanged()throws Exception{
        JSONObject draft=fieldDraft();
        draft.getJSONArray("missions").getJSONObject(0).put("camera_clue","");
        String afterMutation=draft.toString();
        StudioPreview.Model model=StudioPreview.preview(draft);
        assertTrue(model.errors()>0);
        assertEquals(afterMutation,draft.toString());
    }

    @Test public void brokenStructureIsReportedWithoutThrowing()throws Exception{
        StudioPreview.Model model=StudioPreview.preview(new JSONObject().put("title","Brak misji"));
        assertTrue(model.errors()>0);
        assertFalse(model.ready());
    }

    @Test public void unsupportedSchemaIsRejected()throws Exception{
        JSONObject draft=fieldDraft();
        draft.put("schema_version","2.0");
        assertTrue(StudioPreview.preview(draft).errors()>0);
    }

    @Test public void legacySchemaIsStillAccepted()throws Exception{
        JSONObject draft=fieldDraft();
        draft.put("schema_version","0.3");
        StudioPreview.Model model=StudioPreview.preview(draft);
        assertEquals(0,model.errors());
        assertEquals(3,model.missions.size());
    }

    @Test public void previewNeverMutatesValidDraft()throws Exception{
        JSONObject draft=fieldDraft();
        String before=draft.toString();
        StudioPreview.preview(draft);
        assertEquals(before,draft.toString());
        assertEquals("1.0",draft.getString("schema_version"));
        assertEquals("Wyprawa herbaty",draft.getString("title"));
    }

    @Test public void demoRejectsTerrainMarkers()throws Exception{
        JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,false);
        draft.getJSONArray("missions").getJSONObject(0).put("camera_token","TQITEM:0123456789abcdef");
        assertTrue(StudioPreview.preview(draft).errors()>0);
    }

    @Test public void wrongMissionCountIsReported(){
        JSONObject draft=new JSONObject();
        try{
            draft.put("coordinate_system","WGS84");
            draft.put("schema_version","1.0");
            draft.put("title","Trzy misje");
            draft.put("theme","Explorer");
            draft.put("story","Fabuła");
            draft.put("audio",true);
            draft.put("start",new JSONArray().put(51.5).put(-0.1));
            draft.put("treasure",new JSONArray().put(51.6).put(-0.2));
            JSONObject mission=new JSONObject().put("q","Q").put("a","A").put("hint","H").put("location",new JSONArray().put(51.51).put(-0.11)).put("radius_m",30);
            draft.put("missions",new JSONArray().put(mission));
        }catch(Exception e){
            fail("Construct draft: "+e.getMessage());
        }
        StudioPreview.Model model=StudioPreview.preview(draft);
        assertTrue(model.errors()>0);
    }

    private static boolean productionAccepts(JSONObject pack){
        try{
            AdventurePack.parse(pack.toString());
            return true;
        }catch(JSONException e){
            return false;
        }
    }

    /** Studio preview must never accept a draft that the production pack parser rejects. */
    private static void assertParityWithProduction(JSONObject draft){
        boolean previewReady=StudioPreview.preview(draft).ready();
        assertEquals("preview/prod parity for " + draft.optString("title"),
                productionAccepts(draft), previewReady);
    }

    @Test public void playModeMismatchIsRejectedLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        draft.put("play_mode","demo");
        assertParityWithProduction(draft);
    }

    @Test public void missingPlayModeOnOneZeroIsRejectedLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        draft.remove("play_mode");
        assertParityWithProduction(draft);
    }

    @Test public void legacyMismatchedPlayModeIsRejectedLikeProduction()throws Exception{
        JSONObject draft=new JSONObject(BackupFixtures.legacyFieldPack());
        draft.put("schema_version","0.3");
        draft.put("play_mode","demo");
        assertParityWithProduction(draft);
    }

    @Test public void demoPhysicalTreasureIsRejectedLikeProduction()throws Exception{
        JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,false);
        draft.getJSONObject("treasure").put("physical",true);
        assertParityWithProduction(draft);
    }

    @Test public void demoNonBooleanPhysicalIsRejectedLikeProduction()throws Exception{
        JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,false);
        draft.getJSONObject("treasure").put("physical","false");
        assertParityWithProduction(draft);
    }

    @Test public void demoFalsePhysicalIsAcceptedLikeProduction()throws Exception{
        JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,false);
        draft.getJSONObject("treasure").put("physical",false);
        assertParityWithProduction(draft);
        assertTrue(StudioPreview.preview(draft).ready());
    }

    @Test public void stringRadiusIsRejectedLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        draft.getJSONArray("missions").getJSONObject(0).put("radius_m","30");
        assertParityWithProduction(draft);
    }

    @Test public void threeElementLocationIsRejectedLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        JSONArray location=draft.getJSONArray("missions").getJSONObject(0).getJSONArray("location");
        JSONArray three=new JSONArray().put(location.get(0)).put(location.get(1)).put(0);
        draft.getJSONArray("missions").getJSONObject(0).put("location",three);
        assertParityWithProduction(draft);
    }

    @Test public void legacyMissingTitleDefaultsLikeProduction()throws Exception{
        JSONObject draft=new JSONObject(BackupFixtures.normalizedFieldPack());
        draft.remove("schema_version");
        draft.remove("play_mode");
        draft.remove("title");
        assertParityWithProduction(draft);
        assertEquals("Treasure Quest",StudioPreview.preview(draft).title);
    }

    @Test public void longStoryIsWarningNotBlockingLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        draft.put("story","x".repeat(2500));
        assertParityWithProduction(draft);
        assertTrue(StudioPreview.preview(draft).warnings()>0);
    }

    @Test public void nonStringDifficultyIsWarningNotBlockingLikeProduction()throws Exception{
        JSONObject draft=fieldDraft();
        draft.put("difficulty",5);
        assertParityWithProduction(draft);
        assertTrue(StudioPreview.preview(draft).warnings()>0);
    }
}
