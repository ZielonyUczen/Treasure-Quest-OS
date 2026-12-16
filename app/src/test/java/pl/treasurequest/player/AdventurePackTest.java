package pl.treasurequest.player;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class AdventurePackTest {
 private JSONObject legacy(boolean demo)throws Exception{
  JSONObject p=new JSONObject().put("schema_version",demo?"0.1":"0.3").put("coordinate_system",demo?"simulation_pixels":"WGS84").put("title","Próba").put("theme","Explorer");
  JSONArray ms=new JSONArray();
  for(int i=0;i<3;i++){JSONObject m=new JSONObject().put("q","Pytanie").put("a","Tak").put("hint","Wskazówka");
   if(demo)m.put("x",100+i*100).put("y",60);else m.put("location",new JSONArray().put(51.5+i*.001).put(-.1)).put("radius_m",30);ms.put(m);}
  p.put("missions",ms);
  if(demo)p.put("treasure",new JSONObject().put("x",590).put("y",100));else p.put("start",new JSONArray().put(51.5).put(-.1)).put("treasure",new JSONObject().put("location",new JSONArray().put(51.504).put(-.1)));
  return p;
 }
 private void rejects(JSONObject p)throws Exception{try{AdventurePack.parse(p.toString());fail("accepted invalid pack");}catch(JSONException expected){}}
 @Test public void legacyAndRoundTrip()throws Exception{
  for(boolean demo:new boolean[]{true,false}){JSONObject p=legacy(demo).put("custom_metadata","preserve");AdventurePack a=AdventurePack.parse(p.toString());assertEquals(demo,a.demo());assertEquals("1.0",a.json().getString("schema_version"));assertEquals("preserve",a.json().getString("custom_metadata"));assertEquals(a.json().toString(),AdventurePack.parse(a.json().toString()).json().toString());}
 }
 @Test public void wrongModeAndVersion()throws Exception{rejects(legacy(true).put("play_mode","field"));rejects(legacy(false).put("schema_version","99"));rejects(legacy(false).put("schema_version","1.0"));}
 @Test public void invalidCoordinatesAndText()throws Exception{
  JSONObject p=legacy(false);p.getJSONArray("missions").getJSONObject(0).put("radius_m",100);rejects(p);
  p=legacy(true);p.getJSONArray("missions").getJSONObject(0).put("x",-1);rejects(p);
  p=legacy(false);p.getJSONArray("missions").getJSONObject(0).put("a",42);rejects(p);
  p=legacy(false);p.put("start",new JSONArray().put(91).put(0));rejects(p);
 }
 @Test public void cameraIsolationAndUniqueness()throws Exception{
  for(boolean demo:new boolean[]{true,false}){
   JSONObject p=legacy(demo);JSONObject m=p.getJSONArray("missions").getJSONObject(0);
   m.put("task_type","qr_clue").put("camera_token","TQITEM:0123456789abcdef").put("camera_clue","Wskazówka");
   if(demo)rejects(p);else{assertFalse(AdventurePack.parse(p.toString()).demo());p.getJSONArray("missions").getJSONObject(1).put("task_type","qr_item").put("camera_token","TQITEM:0123456789abcdef").put("camera_clue","Klucz");rejects(p);}
  }
 }
 @Test public void physicalDemoRejected()throws Exception{JSONObject p=legacy(true);p.getJSONObject("treasure").put("physical",true);rejects(p);}
 @Test public void badSizeAndSyntax()throws Exception{for(String raw:new String[]{"not json","{}", " ".repeat(1000001)}){try{AdventurePack.parse(raw);fail();}catch(JSONException expected){}}}
}
