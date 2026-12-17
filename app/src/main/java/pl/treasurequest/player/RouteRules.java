package pl.treasurequest.player;
import java.util.Locale;
final class RouteRules {
 static final long MAX_AGE_MS=5000;
 static final double MAX_ACCURACY_M=35;
 private RouteRules(){}
 static boolean usable(double lat,double lon,double accuracy,long age){
  return GpsGate.valid(lat,lon)&&Double.isFinite(accuracy)&&accuracy>0&&accuracy<=MAX_ACCURACY_M&&age>=0&&age<=MAX_AGE_MS;
 }
 static String url(double lat,double lon,double targetLat,double targetLon){
  if(!GpsGate.valid(lat,lon)||!GpsGate.valid(targetLat,targetLon))throw new IllegalArgumentException("Invalid coordinates");
  return String.format(Locale.US,"https://routing.openstreetmap.de/routed-foot/route/v1/walking/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=false&alternatives=false",lon,lat,targetLon,targetLat);
 }
}
