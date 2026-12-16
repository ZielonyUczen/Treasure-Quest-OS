package pl.treasurequest.player;
import org.json.*;
import java.util.UUID;
final class StudioDraft {
 private StudioDraft(){}
 static JSONObject template(QuestTheme theme,boolean field)throws JSONException{
  JSONObject p=DemoPack.sample(theme);if(!field)return p;
  p.put("play_mode","field").put("coordinate_system","WGS84").put("mode","Ekspedycja terenowa").put("audio",true).put("start",new JSONArray());
  JSONArray a=p.getJSONArray("missions");
  for(int i=0;i<3;i++){JSONObject m=a.getJSONObject(i);m.remove("x");m.remove("y");m.put("location",new JSONArray()).put("radius_m",30);}
  return p.put("treasure",new JSONObject().put("location",new JSONArray()).put("physical",false).put("virtual",true));
 }
 static String marker(String previous){return CameraMissionRules.token(previous)?previous:"TQITEM:"+UUID.randomUUID().toString().replace("-","");}
 static JSONObject build(JSONObject source,String title,QuestTheme theme,String difficulty,String story,boolean audio,String[][] words,String[] types,String[] clues,String[] tokens,double[][] points)throws JSONException{
  JSONObject p=new JSONObject(source.toString());boolean demo=DemoPack.isDemo(p);
  if(story.length()>2000)throw new JSONException("Fabuła: maksymalnie 2000 znaków");
  p.put("title",title.trim()).put("theme",theme.title).put("difficulty",difficulty).put("story",story.trim()).put("audio",audio);
  if(!demo){if(points==null||points.length!=5)throw new JSONException("Wymagane 5 punktów");p.put("start",gps(points[0]));p.getJSONObject("treasure").put("location",gps(points[4]));}
  JSONArray a=p.getJSONArray("missions");
  for(int i=0;i<3;i++){JSONObject m=a.getJSONObject(i);m.put("q",words[i][0].trim()).put("a",words[i][1].trim()).put("hint",words[i][2].trim());if(!demo)m.put("location",gps(points[i+1]));
   if(demo||CameraMissionRules.TEXT.equals(types[i])){m.remove("task_type");m.remove("camera_clue");m.remove("camera_token");}
   else m.put("task_type",types[i]).put("camera_clue",clues[i].trim()).put("camera_token",tokens[i]);}
  return AdventurePack.parse(p.toString()).json();
 }
 private static JSONArray gps(double[] xy)throws JSONException{if(xy==null||xy.length!=2||!GpsGate.valid(xy[0],xy[1]))throw new JSONException("Nieprawidłowy punkt GPS");return new JSONArray().put(xy[0]).put(xy[1]);}
}
