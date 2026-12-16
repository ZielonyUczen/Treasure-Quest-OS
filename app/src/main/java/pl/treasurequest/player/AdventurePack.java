package pl.treasurequest.player;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Versioned validator/migrator. Parsing never mutates the active adventure. */
final class AdventurePack {
 static final int MAX_BYTES=1000000;
 private final JSONObject value;
 private final boolean demo;
 private AdventurePack(JSONObject value,boolean demo){this.value=value;this.demo=demo;}
 boolean demo(){return demo;}
 JSONObject json(){return value;}
 static String text(JSONObject o,String key,int max)throws JSONException{
  Object v=o.opt(key);if(!(v instanceof String))throw new JSONException("Pole "+key+" musi być tekstem");
  String s=(String)v;if(s.trim().isEmpty()||s.length()>max)throw new JSONException("Nieprawidłowe pole "+key);return s;
 }
 private static double number(Object value)throws JSONException{
  if(!(value instanceof Number))throw new JSONException("Wymagana liczba");
  double d=((Number)value).doubleValue();if(!Double.isFinite(d))throw new JSONException("Nieprawidłowa liczba");return d;
 }
 private static void gps(JSONArray a)throws JSONException{
  if(a.length()!=2||!GpsGate.valid(number(a.get(0)),number(a.get(1))))throw new JSONException("Nieprawidłowe współrzędne GPS");
 }
 private static void pixel(JSONObject o)throws JSONException{
  if(!DemoRules.point(number(o.get("x")),number(o.get("y"))))throw new JSONException("Punkt poza mapą demo");
 }
 static AdventurePack parse(String raw)throws JSONException{
  if(raw==null||raw.getBytes(StandardCharsets.UTF_8).length>MAX_BYTES)throw new JSONException("Pakiet zbyt duży lub pusty");
  JSONObject p=new JSONObject(raw);
  String version=p.optString("schema_version","");
  boolean legacy=version.isEmpty()||"0.1".equals(version)||"0.2".equals(version)||"0.3".equals(version);
  if(!legacy&&!"1.0".equals(version))throw new JSONException("Nieobsługiwana wersja pakietu");
  String cs=text(p,"coordinate_system",30);boolean demo="simulation_pixels".equals(cs);
  if(!demo&&!"WGS84".equals(cs))throw new JSONException("Nieznany układ współrzędnych");
  String mode=demo?"demo":"field";
  if((p.has("play_mode")||!legacy)&&!mode.equals(text(p,"play_mode",10)))throw new JSONException("Niezgodny tryb przygody");
  if(legacy&&!p.has("title"))p.put("title","Treasure Quest");
  if(legacy&&!p.has("theme"))p.put("theme","Explorer");
  text(p,"title",100);String theme=text(p,"theme",30);
  if(!QuestTheme.parse(theme).title.equalsIgnoreCase(theme))throw new JSONException("Nieznany motyw");
  if(p.has("audio")&&!(p.get("audio") instanceof Boolean))throw new JSONException("Pole audio musi być logiczne");
  JSONArray ms=p.getJSONArray("missions");if(ms.length()!=3)throw new JSONException("Wymagane trzy misje");
  for(int i=0;i<3;i++){
   JSONObject m=ms.getJSONObject(i);text(m,"q",400);text(m,"a",100);text(m,"hint",400);
   if(demo){
    pixel(m);if(!CameraMissionRules.TEXT.equals(CameraMissions.type(m))||m.has("camera_token")||m.has("camera_clue"))throw new JSONException("Demo nie obsługuje znaczników terenowych");
   }else{
    gps(m.getJSONArray("location"));double r=m.has("radius_m")?number(m.get("radius_m")):30;
    if(r<10||r>80)throw new JSONException("Promień 10–80 m");
   }
  }
  JSONObject treasure=p.getJSONObject("treasure");
  if(demo){pixel(treasure);if(treasure.has("physical")&&!Boolean.FALSE.equals(treasure.get("physical")))throw new JSONException("Demo wyłącznie ze skarbem wirtualnym");treasure.put("physical",false).put("virtual",true);}
  else{gps(p.getJSONArray("start"));gps(treasure.getJSONArray("location"));CameraMissions.validate(ms);}
  p.put("schema_version","1.0").put("play_mode",mode);
  if(p.toString().getBytes(StandardCharsets.UTF_8).length>MAX_BYTES)throw new JSONException("Pakiet po migracji przekracza limit");
  return new AdventurePack(p,demo);
 }
}
