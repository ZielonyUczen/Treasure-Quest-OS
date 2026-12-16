package pl.treasurequest.player;
public class GpsCalibrationTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("calibration "+(n+1));n++;}
 static GpsCalibration.Fix f(double lat,double lon,double a,long t){return new GpsCalibration.Fix(lat,lon,a,t);}
 public static void main(String[] args){
  GpsCalibration c=new GpsCalibration();
  check(c.add(f(51.5,0,5,1000),1000).accepted());
  check(c.add(f(51.5,0,5,1000),1000).quality==GpsCalibration.Quality.DUPLICATE);
  check(c.add(f(51.5,0,50,2000),2000).quality==GpsCalibration.Quality.BAD_FIX);
  check(c.add(f(51.5,0,5,3000),9000).quality==GpsCalibration.Quality.BAD_FIX);
  check(c.add(f(51.5,0,5,10000),10000).accepted());
  check(c.add(f(51.51,0,5,11000),11000).quality==GpsCalibration.Quality.JUMP);
  check(c.add(f(51.5,0,5,12000),12000).accepted());
  check(c.add(f(51.51,0,5,13000),13000).quality==GpsCalibration.Quality.JUMP);
  check(c.add(f(51.51,0,5,14000),14000).quality==GpsCalibration.Quality.REACQUIRE);
  check(c.add(f(51.51,0,5,15000),15000).quality==GpsCalibration.Quality.REACQUIRE);
  check(c.add(f(51.51,0,5,16000),16000).accepted());
  c.resetTrack();check(c.stationaryFix(16000)==null);
  for(int i=0;i<9;i++)check(c.add(f(51.5+(i%2)*.00001,0,5,20000+i*1000),20000+i*1000).accepted());
  GpsCalibration.Fix s=c.stationaryFix(28000);check(s!=null);check(s.accuracy==5);check(s.lat>=51.5&&s.lat<=51.50001);
  check(c.stationaryFix(34001)==null);c.clearStationary();check(c.stationaryFix(28000)==null);
  c.resetTrack();for(int i=0;i<9;i++)c.add(f(51.5+i*.000035,0,5,40000+i*1000),40000+i*1000);
  check(c.stationaryFix(48000)==null);
  c.resetTrack();check(c.add(f(0,179.99999,5,50000),50000).accepted());
  GpsCalibration.Result r=c.add(f(0,-179.99999,5,51000),51000);check(r.accepted());check(Math.abs(r.display.lon)>179.9);
  c.resetStats();check(c.summary().contains("OK 0"));
  System.out.println("PASS: "+n+" calibration assertions");
 }
}
