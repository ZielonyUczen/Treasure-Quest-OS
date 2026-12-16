package pl.treasurequest.player;

/** Organizer-side validation only. The game still uses the original GpsGate. */
final class FieldRules {
 static final int COUNT=5;
 static final double RADIUS_M=30, MIN_SEPARATION_M=60, MAX_ACCURACY_M=10;
 static final long MAX_AGE_MS=5000;
 private FieldRules(){}
 static boolean usable(double lat,double lon,double accuracy,long age){
  return GpsGate.valid(lat,lon)&&Double.isFinite(accuracy)&&accuracy>0&&accuracy<=MAX_ACCURACY_M&&age>=0&&age<=MAX_AGE_MS;
 }
 static boolean separated(double[][] points,int count,double lat,double lon){
  if(count<0||count>points.length||!GpsGate.valid(lat,lon))return false;
  for(int i=0;i<count;i++){
   if(!GpsGate.valid(points[i][0],points[i][1])||GpsGate.distance(points[i][0],points[i][1],lat,lon)<MIN_SEPARATION_M)return false;
  }
  return true;
 }
 static double length(double[][] p,int count){
  double total=0;for(int i=1;i<count;i++)total+=GpsGate.distance(p[i-1][0],p[i-1][1],p[i][0],p[i][1]);return total;
 }
}
