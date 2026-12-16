package pl.treasurequest.player;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
public class StudioDraftTest {
 private final String[][] words={{"Pytanie 1","tak","Hint"},{"Pytanie 2","nie","Hint"},{"Pytanie 3","3","Hint"}};
 private final String[] types={"qr_clue","qr_item","text"},clues={"Mapa","Klucz",""};
 private final String[] tokens={"TQITEM:0123456789abcdef","TQITEM:abcdef0123456789",""};
 private final double[][] points={{51.50,-.1},{51.501,-.1},{51.502,-.1},{51.503,-.1},{51.504,-.1}};
 @Test public void fieldAndMarker()throws Exception{
  JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,true);String before=draft.toString();
  JSONObject result=StudioDraft.build(draft,"Wyprawa",QuestTheme.PIRATE,"Łatwy","Szukaj mapy",true,words,types,clues,tokens,points);
  assertEquals(before,draft.toString());assertFalse(AdventurePack.parse(result.toString()).demo());assertEquals("Szukaj mapy",result.getString("story"));assertEquals(tokens[0],result.getJSONArray("missions").getJSONObject(0).getString("camera_token"));
  assertEquals(tokens[0],StudioDraft.marker(tokens[0]));assertTrue(CameraMissionRules.token(StudioDraft.marker("")));
 }
 @Test public void demoIsolated()throws Exception{
  JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,false);JSONObject result=StudioDraft.build(draft,"Demo",QuestTheme.FANTASY,"Łatwy","Fabuła",false,words,types,clues,tokens,points);
  assertTrue(AdventurePack.parse(result.toString()).demo());assertFalse(result.getJSONArray("missions").getJSONObject(0).has("camera_token"));assertFalse(result.getJSONObject("treasure").getBoolean("physical"));assertEquals(draft.getJSONArray("missions").getJSONObject(0).getInt("x"),result.getJSONArray("missions").getJSONObject(0).getInt("x"));
 }
 @Test public void invalidPointDoesNotMutateDraft()throws Exception{
  JSONObject draft=StudioDraft.template(QuestTheme.EXPLORER,true);String before=draft.toString();points[1][0]=91;
  try{StudioDraft.build(draft,"Test",QuestTheme.EXPLORER,"Łatwy","",false,words,types,clues,tokens,points);fail();}catch(JSONException expected){}
  assertEquals(before,draft.toString());
 }
}
