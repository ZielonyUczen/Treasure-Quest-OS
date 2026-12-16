package pl.treasurequest.player;
/** Read-only projection of adventure state. Never authorizes a mission. */
final class GameHudState {
 enum Phase { EMPTY,NAVIGATE,SEARCH,SOLVE,COLLECT,TREASURE,COMPLETE }
 private GameHudState(){}
 static Phase phase(boolean pack,int stage,boolean arrived,String kind,boolean found){
  if(!pack||stage<0||stage>4)return Phase.EMPTY;
  if(stage==4)return Phase.COMPLETE;
  if(!arrived)return Phase.NAVIGATE;
  if(stage==3)return Phase.TREASURE;
  if("text".equals(kind))return Phase.SOLVE;
  if("qr_clue".equals(kind))return found?Phase.SOLVE:Phase.SEARCH;
  if("qr_item".equals(kind))return found?Phase.COLLECT:Phase.SEARCH;
  return Phase.NAVIGATE;
 }
 static int keys(int stage){return Math.max(0,Math.min(3,stage));}
 static int earnedKeys(boolean pack,int stage){return pack&&stage>=0&&stage<=4?keys(stage):0;}
 static String direction(double bearing){
  if(!Double.isFinite(bearing)||bearing<0||bearing>=360)return "—";
  return new String[]{"N","NE","E","SE","S","SW","W","NW"}[(int)Math.floor((bearing+22.5)/45)%8];
 }
 static boolean usableFix(double lat,double lon,double accuracy,long fix,long now){
  return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180&&Double.isFinite(accuracy)&&accuracy>0&&accuracy<=35&&fix>=0&&now>=fix&&now-fix<=5000;
 }
}
