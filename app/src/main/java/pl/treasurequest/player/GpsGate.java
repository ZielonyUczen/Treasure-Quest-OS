package pl.treasurequest.player;
/** Pure Java; time arguments are monotonic milliseconds. */
public final class GpsGate {
 public static final double MAX_ACCURACY=15; public static final long MAX_AGE=5000, DWELL=5000, MAX_GAP=3500;
 private long first=-1,last=-1; private int count=0;
 public void reset(){first=last=-1;count=0;}
 public static boolean valid(double lat,double lon){return Double.isFinite(lat)&&Double.isFinite(lon)&&Math.abs(lat)<=90&&Math.abs(lon)<=180;}
 public static double distance(double lat,double lon,double tlat,double tlon){double a=Math.toRadians(tlat-lat),b=Math.toRadians(tlon-lon);double h=Math.pow(Math.sin(a/2),2)+Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(tlat))*Math.pow(Math.sin(b/2),2);return 6371000*2*Math.asin(Math.sqrt(Math.max(0,Math.min(1,h))));}
 public static double bearing(double lat,double lon,double tlat,double tlon){double a=Math.toRadians(lat),b=Math.toRadians(tlat),d=Math.toRadians(tlon-lon);return (Math.toDegrees(Math.atan2(Math.sin(d)*Math.cos(b),Math.cos(a)*Math.sin(b)-Math.sin(a)*Math.cos(b)*Math.cos(d)))+360)%360;}
 public String sample(double distance,double accuracy,double radius,long fix,long now){
  if(!Double.isFinite(distance)||distance<0||!Double.isFinite(accuracy)||accuracy<=0||!Double.isFinite(radius)||radius<10||radius>80||accuracy>Math.min(MAX_ACCURACY,radius/2)||fix<0||now<fix||now-fix>MAX_AGE){reset();return "BAD_FIX";}
  if(distance+accuracy>radius){reset();return "OUTSIDE";}
  if(last>=0&&fix<=last)return "WAIT";
  if(last<0||fix-last>MAX_GAP){first=fix;count=0;}
  last=fix;count++;
  return count>=3&&fix-first>=DWELL?"ARRIVED":"WAIT";
 }
}
