package pl.treasurequest.player;
import org.json.*;
import java.util.HashSet;
final class CameraMissions {
 private CameraMissions(){}
 static String type(JSONObject m){return m.optString("task_type",CameraMissionRules.TEXT);}
 static boolean has(JSONObject p){JSONArray a=p==null?null:p.optJSONArray("missions");if(a==null)return false;for(int i=0;i<a.length();i++){JSONObject m=a.optJSONObject(i);if(m!=null&&!CameraMissionRules.TEXT.equals(type(m)))return true;}return false;}
 static void validate(JSONArray a)throws JSONException{
  HashSet<String> tokens=new HashSet<>();
  for(int i=0;i<a.length();i++){JSONObject m=a.getJSONObject(i);String t=type(m);
   if(!CameraMissionRules.type(t))throw new JSONException("Nieznany typ zadania");
   if(CameraMissionRules.TEXT.equals(t))continue;
   String token=m.optString("camera_token","");
   if(!CameraMissionRules.token(token)||!tokens.add(token))throw new JSONException("Nieprawidłowy lub powtórzony znacznik QR");
   Object value=m.opt("camera_clue");if(!(value instanceof String)||((String)value).trim().isEmpty()||((String)value).length()>400)throw new JSONException("Wymagany opis znaleziska (1–400 znaków)");
  }
 }
}
