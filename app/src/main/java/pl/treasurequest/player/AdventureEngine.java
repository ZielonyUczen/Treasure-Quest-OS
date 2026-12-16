package pl.treasurequest.player;

/** Single source of truth for a four-stage quest. UI and persistence are adapters.
 * GPS and camera evidence are deliberately volatile; restore only stage.
 * All time values are monotonic milliseconds. No physical lock authorization.
 */
final class AdventureEngine {
 private final GpsGate gate=new GpsGate();
 private int stage;
 private long arrivedAt=-1,scanAt=-1,foundAt=-1;
 private String scanType,scanToken,foundType;
 static final long SCAN_TTL=120000,FOUND_TTL=120000;
 int stage(){return stage;}
 int keys(){return Math.min(stage,3);}
 boolean finished(){return stage==4;}
 void restore(int value){stage=value>=0&&value<=4?value:0;revokeArrival();clearCamera();}
 boolean sync(int value){if(value<stage||value>4)return false;if(value!=stage)restore(value);return true;}
 boolean arrived(long now){return !finished()&&fresh(arrivedAt,now,GpsGate.MAX_AGE);}
 private static boolean fresh(long time,long now,long limit){return time>=0&&now>=time&&now-time<=limit;}
 void revokeArrival(){arrivedAt=-1;gate.reset();}
 String sample(double distance,double accuracy,double radius,long fix,long now){
  if(finished())return "FINISHED";
  String result=gate.sample(distance,accuracy,radius,fix,now);
  if("ARRIVED".equals(result))arrivedAt=fix;else arrivedAt=-1;
  return result;
 }
 void clearCamera(){scanAt=foundAt=-1;scanType=scanToken=foundType=null;}
 void cancelScan(){scanAt=-1;scanType=scanToken=null;}
 boolean beginScan(String type,String token,long now){
  if(stage>=3||!arrived(now)||(!CameraMissionRules.CLUE.equals(type)&&!CameraMissionRules.ITEM.equals(type))||!CameraMissionRules.token(token))return false;
  clearCamera();scanType=type;scanToken=token;scanAt=now;return true;
 }
 boolean acceptScan(String actual,long now){
  boolean ok=stage<3&&fresh(scanAt,now,SCAN_TTL)&&scanToken!=null&&scanToken.equals(actual);
  String type=scanType;cancelScan();
  if(ok){foundType=type;foundAt=now;}
  return ok;
 }
 boolean found(String type,long now){return stage<3&&type!=null&&type.equals(foundType)&&fresh(foundAt,now,FOUND_TTL);}
 boolean eligible(String type,boolean correct,long now){
  if(!correct||!arrived(now))return false;
  if(stage==3)return "final".equals(type);
  return CameraMissionRules.TEXT.equals(type)||((CameraMissionRules.CLUE.equals(type)||CameraMissionRules.ITEM.equals(type))&&found(type,now));
 }
 boolean complete(String type,boolean correct,long now){if(!eligible(type,correct,now))return false;restore(stage+1);return true;}
}
