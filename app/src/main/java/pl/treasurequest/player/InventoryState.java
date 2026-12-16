package pl.treasurequest.player;

import org.json.JSONArray;
import org.json.JSONObject;

/** Pure inventory model: fragments come from the engine stage, never local counters. */
final class InventoryState {
 static final int FRAGMENTS=3;

 static final class Entry {
  final boolean earned;
  final String clue;
  Entry(boolean earned,String clue){this.earned=earned;this.clue=clue==null?"":clue;}
 }

 private InventoryState(){}

 static boolean valid(JSONObject pack,int stage){
  if(pack==null||!GameHudState.validStage(stage))return false;
  JSONArray missions=pack.optJSONArray("missions");
  if(missions==null||missions.length()!=FRAGMENTS)return false;
  for(int i=0;i<FRAGMENTS;i++)if(!(missions.optJSONObject(i) instanceof JSONObject))return false;
  return true;
 }

 static Entry[] entries(JSONObject pack,int stage){
  Entry[] result=new Entry[FRAGMENTS];
  boolean ok=valid(pack,stage);
  JSONArray missions=ok?pack.optJSONArray("missions"):null;
  for(int i=0;i<FRAGMENTS;i++){
   boolean earned=ok&&i<stage;
   String clue="";
   if(earned){
    JSONObject mission=missions.optJSONObject(i);
    if(mission!=null&&mission.opt("camera_clue") instanceof String)clue=(String)mission.opt("camera_clue");
   }
   result[i]=new Entry(earned,clue);
  }
  return result;
 }

 static int earnedKeys(JSONObject pack,int stage){return valid(pack,stage)?GameHudState.keys(stage):0;}

 static boolean complete(JSONObject pack,int stage){return valid(pack,stage)&&stage==4;}

 static String message(JSONObject pack,int stage){
  if(!valid(pack,stage))return pack==null?"Wybierz przygodę, aby zdobywać skarby.":"Nieprawidłowy postęp gry.";
  if(stage==4)return "Wirtualny skarb zdobyty!";
  if(stage==3)return "Wszystkie klucze zebrane. Odszukaj skrzynię.";
  return "Zdobądź wszystkie fragmenty, aby dotrzeć do finału.";
 }
}