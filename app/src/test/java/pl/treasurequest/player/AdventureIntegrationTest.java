package pl.treasurequest.player;

import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.QRCodeReader;

/** Integration of real production authoring, schema, GPS, QR codec, state and HUD classes. */
public class AdventureIntegrationTest {
 private static final String[][] WORDS={{"Zagadka","stół","Hint"},{"Znajdź mapę","3","Hint"},{"Odszukaj klucz","klucz","Hint"}};
 private static final String[] TYPES={"text","qr_clue","qr_item"},CLUES={"","Mapa","Złoty klucz"};
 private static final double[][] POINTS={{51.50,-.1},{51.501,-.1},{51.502,-.1},{51.503,-.1},{51.504,-.1}};
 private JSONObject build(QuestTheme t,boolean field)throws Exception{
  return StudioDraft.build(StudioDraft.template(t,field),"Test integracyjny",t,"Łatwy","Przygoda testowa",false,WORDS,TYPES,CLUES,new String[]{"","TQITEM:0123456789abcdef0123456789abcdef","TQITEM:fedcba9876543210fedcba9876543210"},POINTS);
 }
 private static String qr(String token)throws Exception{
  // Match the 420px production marker renderer; deterministic fixtures keep failures reproducible.
  final int size=420;
  BitMatrix bits=new QRCodeWriter().encode(token,BarcodeFormat.QR_CODE,size,size);
  int[] pixels=new int[size*size];for(int y=0;y<size;y++)for(int x=0;x<size;x++)pixels[y*size+x]=bits.get(x,y)?0xff000000:0xffffffff;
  BinaryBitmap image=new BinaryBitmap(new HybridBinarizer(new RGBLuminanceSource(size,size,pixels)));
  java.util.EnumMap<DecodeHintType,Object> hints=new java.util.EnumMap<>(DecodeHintType.class);
  hints.put(DecodeHintType.TRY_HARDER,Boolean.TRUE);
  return new QRCodeReader().decode(image,hints).getText();
 }
 private static JSONObject mission(JSONObject p,int stage)throws Exception{return p.getJSONArray("missions").getJSONObject(stage);}
 private static GameHudState.Phase phase(AdventureEngine e,JSONObject p,long now)throws Exception{
  String type=e.stage()<3?CameraMissions.type(mission(p,e.stage())):"final";
  return GameHudState.phase(true,e.stage(),e.arrived(now),type,e.found(type,now));
 }
 private static long arrive(AdventureEngine e,JSONObject p,long t)throws Exception{
  JSONArray xy=(e.stage()<3?mission(p,e.stage()):p.getJSONObject("treasure")).getJSONArray("location");
  double lat=xy.getDouble(0),lon=xy.getDouble(1);
  GpsCalibration cal=new GpsCalibration();
  for(int i=0;i<3;i++){long at=t+2500L*i;GpsCalibration.Result r=cal.add(new GpsCalibration.Fix(lat,lon,5,at),at);assertTrue(r.accepted());e.sample(GpsGate.distance(lat,lon,lat,lon),5,30,at,at);}
  assertTrue(e.arrived(t+5000));return t+5000;
 }
 @Test public void fullFieldJourneyAllSixWorlds()throws Exception{
  for(QuestTheme theme:QuestTheme.values()){
   JSONObject authored=build(theme,true);
   JSONObject p=AdventurePack.parse(authored.toString(2)).json();
   assertEquals(theme.title,p.getString("theme"));assertEquals("1.0",p.getString("schema_version"));
   AdventureEngine e=new AdventureEngine();
   assertEquals(GameHudState.Phase.NAVIGATE,phase(e,p,1000));
   assertFalse(e.complete("text",true,1000));
   long now=arrive(e,p,2000);assertEquals(GameHudState.Phase.SOLVE,phase(e,p,now));
   assertFalse(e.complete("text",DemoRules.matches("błąd",mission(p,0).getString("a")),now));
   assertTrue(e.complete("text",DemoRules.matches("STÓŁ",mission(p,0).getString("a")),now));
   assertEquals(1,e.keys());assertEquals(1,e.stage());
   // Serialize saved stage and package, then restore as a new session.
   JSONObject save=new JSONObject().put("pack",p).put("stage",e.stage());
   JSONObject restored=new JSONObject(save.toString());p=AdventurePack.parse(restored.getJSONObject("pack").toString()).json();
   e=new AdventureEngine();e.restore(restored.getInt("stage"));assertFalse(e.arrived(now));
   now=arrive(e,p,now+1000);assertEquals(GameHudState.Phase.SEARCH,phase(e,p,now));
   String clue=mission(p,1).getString("camera_token"),item=mission(p,2).getString("camera_token");
   assertFalse(e.complete("qr_clue",true,now));
   assertTrue(e.beginScan("qr_clue",clue,now));e.revokeArrival();assertFalse(e.acceptScan(qr(item),now+1));
   now=arrive(e,p,now+1000);assertTrue(e.beginScan("qr_clue",clue,now));e.revokeArrival();e.cancelScan();assertFalse(e.acceptScan(qr(clue),now+1));
   now=arrive(e,p,now+1000);assertTrue(e.beginScan("qr_clue",clue,now));e.revokeArrival();assertTrue(e.acceptScan(qr(clue),now+1));assertFalse(e.acceptScan(qr(clue),now+2));
   assertFalse(e.complete("qr_clue",true,now+2));
   now=arrive(e,p,now+1000);assertEquals(GameHudState.Phase.SOLVE,phase(e,p,now));assertTrue(e.complete("qr_clue",true,now));assertEquals(2,e.keys());
   now=arrive(e,p,now+1000);assertTrue(e.beginScan("qr_item",item,now));e.revokeArrival();assertTrue(e.acceptScan(qr(item),now+1));
   now=arrive(e,p,now+1000);assertEquals(GameHudState.Phase.COLLECT,phase(e,p,now));assertTrue(e.complete("qr_item",true,now));assertEquals(3,e.keys());
   now=arrive(e,p,now+1000);assertEquals(GameHudState.Phase.TREASURE,phase(e,p,now));
   assertEquals("OUTSIDE",e.sample(50,5,30,now+1,now+1));assertFalse(e.complete("final",true,now+1));
   now=arrive(e,p,now+1000);assertFalse(e.complete("final",true,now+5001));
   now=arrive(e,p,now+6000);assertTrue(e.complete("final",true,now));assertEquals(GameHudState.Phase.COMPLETE,phase(e,p,now));assertEquals(3,e.keys());assertFalse(e.complete("final",true,now));
  }
 }
 @Test public void demoJourneyAndModeIsolation()throws Exception{
  for(QuestTheme t:QuestTheme.values()){
   JSONObject p=AdventurePack.parse(build(t,false).toString()).json();
   assertTrue(DemoPack.isDemo(p));assertFalse(p.getJSONObject("treasure").getBoolean("physical"));
   int stage=0;for(int i=0;i<3;i++){JSONObject m=mission(p,i);assertFalse(m.has("camera_token"));assertEquals(stage,DemoRules.next(stage,false,true));assertEquals(stage,DemoRules.next(stage,true,false));stage=DemoRules.next(stage,true,DemoRules.matches(m.getString("a"),m.getString("a")));}
   assertEquals(4,DemoRules.next(stage,true,true));
   AdventureEngine field=new AdventureEngine();assertFalse(field.complete("final",true,1000));
  }
 }
}
