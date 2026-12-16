package pl.treasurequest.player;
import java.util.ArrayDeque;
import java.util.Locale;

/** Monotonic time, raw fixes for game gate, smoothing for display only. */
final class GpsCalibration {
 static final double DISPLAY_MAX_ACCURACY=35, MAX_WALK_SPEED=5;
 static final long MAX_GAP=3500, MAX_AGE=5000;
 enum Quality { ACCEPTED, BAD_FIX, DUPLICATE, JUMP, REACQUIRE }
 static final class Fix {
  final double lat,lon,accuracy; final long time;
  Fix(double lat,double lon,double accuracy,long time){this.lat=lat;this.lon=lon;this.accuracy=accuracy;this.time=time;}
 }
 static final class Result {
  final Quality quality; final Fix display;
  Result(Quality q,Fix display){this.quality=q;this.display=display;}
  boolean accepted(){return quality==Quality.ACCEPTED;}
 }
 private Fix anchor,display,pending;
 private long seen=-1;
 private int consistent;
 private long accepted,bad,duplicate,jumps,reacquire;
 private double accuracySum;
 private final ArrayDeque<Fix> stationary=new ArrayDeque<>();
 void resetTrack(){anchor=display=pending=null;seen=-1;consistent=0;stationary.clear();}
 void resetStats(){accepted=bad=duplicate=jumps=reacquire=0;accuracySum=0;resetTrack();}
 static boolean valid(Fix f,long now){return f!=null&&GpsGate.valid(f.lat,f.lon)&&Double.isFinite(f.accuracy)&&f.accuracy>0&&f.accuracy<=DISPLAY_MAX_ACCURACY&&f.time>=0&&now>=f.time&&now-f.time<=MAX_AGE;}
 private static boolean plausible(Fix a,Fix b){
  double dt=(b.time-a.time)/1000.0;
  return dt>0&&GpsGate.distance(a.lat,a.lon,b.lat,b.lon)<=Math.max(12,a.accuracy+b.accuracy)+MAX_WALK_SPEED*dt;
 }
 private static double wrap(double v){return ((v+540)%360)-180;}
 private Result reject(Quality q){stationary.clear();display=null;return new Result(q,null);}
 Result add(Fix f,long now){
  if(!valid(f,now)){bad++;resetTrack();return reject(Quality.BAD_FIX);}
  if(f.time<=seen){duplicate++;return new Result(Quality.DUPLICATE,null);}
  seen=f.time;
  if(anchor!=null&&f.time-anchor.time>MAX_GAP&&pending==null){anchor=null;display=null;stationary.clear();consistent=0;}
  if(pending!=null){
   if(anchor!=null&&f.time-anchor.time<=MAX_GAP&&plausible(anchor,f)){pending=null;consistent=0;}
   else{
    consistent=f.time-pending.time<=MAX_GAP&&plausible(pending,f)?consistent+1:1;
    pending=f;
    if(consistent<3){reacquire++;return reject(Quality.REACQUIRE);}
    anchor=f;pending=null;consistent=0;display=null;reacquire++;return reject(Quality.REACQUIRE);
   }
  }
  if(anchor!=null&&!plausible(anchor,f)){pending=f;consistent=1;jumps++;return reject(Quality.JUMP);}
  anchor=f;
  double weight=display==null?1:Math.max(.25,Math.min(.85,display.accuracy*display.accuracy/(display.accuracy*display.accuracy+f.accuracy*f.accuracy)));
  display=display==null?f:new Fix(display.lat+(f.lat-display.lat)*weight,wrap(display.lon+wrap(f.lon-display.lon)*weight),Math.max(f.accuracy,GpsGate.distance(f.lat,f.lon,display.lat+(f.lat-display.lat)*weight,wrap(display.lon+wrap(f.lon-display.lon)*weight))+f.accuracy),f.time);
  accepted++;accuracySum+=f.accuracy;
  if(f.accuracy>10){stationary.clear();}
  else{if(!stationary.isEmpty()&&f.time-stationary.peekLast().time>MAX_GAP)stationary.clear();
   stationary.addLast(f);while(!stationary.isEmpty()&&f.time-stationary.peekFirst().time>20000)stationary.removeFirst();
   while(stationary.size()>24)stationary.removeFirst();}
  return new Result(Quality.ACCEPTED,display);
 }
 Fix stationaryFix(long now){
  if(stationary.size()<5)return null;
  Fix first=stationary.peekFirst(),last=stationary.peekLast();
  if(!valid(last,now)||last.time-first.time<8000)return null;
  double sum=0,lat=0,delta=0,maxAccuracy=0;
  for(Fix f:stationary){double w=1/(f.accuracy*f.accuracy);sum+=w;lat+=w*f.lat;delta+=w*wrap(f.lon-first.lon);maxAccuracy=Math.max(maxAccuracy,f.accuracy);}
  lat/=sum;double lon=wrap(first.lon+delta/sum),spread=0;
  for(Fix f:stationary)spread=Math.max(spread,GpsGate.distance(lat,lon,f.lat,f.lon));
  if(spread>8)return null;
  // Accuracy remains the worst reported accuracy; never claim survey-grade precision.
  return new Fix(lat,lon,maxAccuracy,last.time);
 }
 void clearStationary(){stationary.clear();}
 String summary(){return String.format(Locale.US,"GPS: OK %d · słabe %d · duplikaty %d · skoki %d · ponowne ustalenie %d · średnie ±%s m",accepted,bad,duplicate,jumps,reacquire,accepted==0?"—":String.format(Locale.US,"%.1f",accuracySum/accepted));}
}
