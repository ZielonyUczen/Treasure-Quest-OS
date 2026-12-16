package pl.treasurequest.player;
import org.json.*;
import java.nio.charset.StandardCharsets;
/** Simulation-only format, deliberately incompatible with real GPS authorization. */
final class DemoPack {
 private DemoPack(){}
 static boolean isDemo(JSONObject p){return "simulation_pixels".equals(p.optString("coordinate_system"));}
 static String field(JSONObject o,String key,int max)throws JSONException{
  Object value=o.get(key);if(!(value instanceof String))throw new JSONException("Pole "+key+" musi być tekstem");
  String s=((String)value).trim();if(s.isEmpty()||s.length()>max)throw new JSONException("Nieprawidłowa długość pola "+key);return s;
 }
 private static void point(JSONObject p)throws JSONException{if(!DemoRules.point(p.getDouble("x"),p.getDouble("y")))throw new JSONException("Punkt poza mapą 640 × 172");}
 static JSONObject parse(String raw)throws JSONException{
  if(raw.getBytes(StandardCharsets.UTF_8).length>1000000)throw new JSONException("Pakiet zbyt duży");
  JSONObject p=new JSONObject(raw);if(!isDemo(p))throw new JSONException("Wymagany tryb simulation_pixels (bez GPS)");
  field(p,"title",100);String theme=field(p,"theme",30);if(!QuestTheme.parse(theme).title.equalsIgnoreCase(theme))throw new JSONException("Nieznany motyw");
  JSONArray a=p.getJSONArray("missions");if(a.length()!=3)throw new JSONException("Wymagane trzy misje");
  for(int i=0;i<3;i++){JSONObject m=a.getJSONObject(i);point(m);field(m,"q",400);field(m,"a",100);field(m,"hint",400);}
  point(p.getJSONObject("treasure"));return p;
 }
 static JSONObject create(String title,QuestTheme theme,String difficulty,String[][] text)throws JSONException{
  JSONArray a=new JSONArray();int[][] xy={{155,65},{330,112},{490,62}};
  for(int i=0;i<3;i++)a.put(new JSONObject().put("x",xy[i][0]).put("y",xy[i][1]).put("q",text[i][0]).put("a",text[i][1]).put("hint",text[i][2]));
  return parse(new JSONObject().put("schema_version","0.1").put("coordinate_system","simulation_pixels").put("title",title).put("theme",theme.title).put("difficulty",difficulty).put("navigation","map").put("mode","Tryb demonstracyjny").put("audio",false).put("missions",a).put("treasure",new JSONObject().put("x",590).put("y",107).put("physical",false).put("virtual",true)).toString());
 }
 static JSONObject sample(QuestTheme t)throws JSONException{return create("Tajemnica trzech kluczy",t,"Łatwy",new String[][]{{"Mam cztery nogi, ale nie chodzę. Co to jest?","stół","Możesz przy mnie zjeść obiad."},{"Ile boków ma trójkąt?","3","Policz jego krawędzie."},{"Co pokazuje godziny, ale nie mówi?","zegar","Ma wskazówki lub cyfry."}});}
}
