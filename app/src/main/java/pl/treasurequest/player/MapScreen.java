package pl.treasurequest.player;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.File;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

/** Full-window, optional online map. Only the current quest target is provided. */
final class MapScreen extends Dialog {
 private static final String AGENT="TreasureQuestOS/0.3 (Android; private alpha)";
 private final Activity host; private final QuestTheme theme; private final Runnable inventory;
 private final double[] start;
 private double[] target;
 private int stage;
 private MapView map;
 private Marker player, goal;
 private Polyline route;
 private TextView gps, summary;
 private Button routeButton;
 private Location fix;
 private boolean closed, busy, centeredOnFix, routeApproved;
 private long lastRequest=-10000;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();

 MapScreen(Activity host,double[] start,double[] target,int stage,QuestTheme theme,Runnable inventory){
  super(host,android.R.style.Theme_Material_NoActionBar);
  this.host=host;this.theme=theme;this.start=start.clone();this.target=target.clone();this.stage=stage;this.inventory=inventory;
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView panel(String text,int size){
  TextView t=new TextView(host);t.setText(text);t.setTextColor(theme.text);t.setTextSize(size);t.setPadding(dp(10),dp(5),dp(10),dp(5));return t;
 }
 private Button button(LinearLayout row,String title,View.OnClickListener action){
  Button b=new Button(host);b.setText(title);b.setAllCaps(false);b.setTextSize(12);b.setOnClickListener(action);ThemeStyle.button(b,theme);
  row.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));return b;
 }
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);requestWindowFeature(Window.FEATURE_NO_TITLE);
  Configuration.getInstance().setUserAgentValue(AGENT);
  File base=new File(host.getFilesDir(),"osm");File cache=new File(base,"tiles");
  Configuration.getInstance().setOsmdroidBasePath(base);
  Configuration.getInstance().setOsmdroidTileCache(cache);
  Configuration.getInstance().setTileFileSystemCacheMaxBytes(128L*1024*1024);
  Configuration.getInstance().setTileFileSystemCacheTrimBytes(96L*1024*1024);
  FrameLayout frame=new FrameLayout(host);
  map=new MapView(host);
  map.setTileSource(new XYTileSource("OSM-Standard",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"}));
  map.setMultiTouchControls(true);
  map.getController().setZoom(17.0);
  map.getController().setCenter(new GeoPoint(start[0],start[1]));
  frame.addView(map,new FrameLayout.LayoutParams(-1,-1));
  goal=new Marker(map);goal.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_BOTTOM);goal.setPosition(new GeoPoint(target[0],target[1]));goal.setTitle(stage==3?"Skarb":"Misja "+(stage+1));GradientDrawable targetDot=new GradientDrawable();targetDot.setShape(GradientDrawable.RECTANGLE);targetDot.setCornerRadius(dp(theme.radius));targetDot.setColor(theme.route);targetDot.setStroke(dp(2),Color.WHITE);targetDot.setSize(dp(26),dp(26));goal.setIcon(targetDot);goal.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_CENTER);map.getOverlays().add(goal);
  player=new Marker(map);player.setAnchor(Marker.ANCHOR_CENTER,Marker.ANCHOR_CENTER);player.setTitle("Twoja pozycja GPS");
  GradientDrawable dot=new GradientDrawable();dot.setShape(GradientDrawable.OVAL);dot.setColor(theme.player);dot.setStroke(dp(2),Color.WHITE);dot.setSize(dp(22),dp(22));player.setIcon(dot);
  LinearLayout top=new LinearLayout(host);top.setOrientation(LinearLayout.VERTICAL);top.setBackground(ThemeStyle.panel(host,theme));top.setPadding(dp(6),dp(6),dp(6),dp(6));
  TextView heading=panel("EKSPEDYCJA · MAPA ŚWIATA",18);heading.setTextColor(theme.accent);heading.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);top.addView(heading);gps=panel("GPS: oczekiwanie na pomiar",14);top.addView(gps);
  summary=panel("Trasa: wybierz Wyznacz",13);top.addView(summary);
  FrameLayout.LayoutParams topParams=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);topParams.setMargins(dp(10),dp(10),dp(10),0);frame.addView(top,topParams);
  LinearLayout bottom=new LinearLayout(host);bottom.setOrientation(LinearLayout.VERTICAL);bottom.setBackground(ThemeStyle.panel(host,theme));bottom.setPadding(dp(6),dp(6),dp(6),dp(6));
  LinearLayout row=new LinearLayout(host);
  button(row,"Kompas",v->dismiss());button(row,"Plecak",v->inventory.run());button(row,"Wycentruj",v->recenter());
  routeButton=button(row,"Wyznacz",v->askRoute());ThemeStyle.primary(routeButton,theme);routeButton.setEnabled(false);bottom.addView(row);
  TextView credits=panel("© OpenStreetMap contributors · OSRM / FOSSGIS · Popraw mapę",11);
  credits.setOnClickListener(v->{try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")));}catch(Exception ignored){}});
  bottom.addView(credits);
  TextView edit=panel("Popraw dane mapy (OpenStreetMap)",11);
  edit.setOnClickListener(v->{try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/fixthemap")));}catch(Exception ignored){}});
  bottom.addView(edit);FrameLayout.LayoutParams bottomParams=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);bottomParams.setMargins(dp(10),0,dp(10),dp(10));frame.addView(bottom,bottomParams);
  setContentView(frame);
 }
 @Override protected void onStart(){super.onStart();Window w=getWindow();if(w!=null){w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}map.onResume();}
 @Override protected void onStop(){if(map!=null)map.onPause();super.onStop();}
 @Override public void dismiss(){super.dismiss();if(!closed){closed=true;worker.shutdownNow();if(map!=null)map.onDetach();}}
 private boolean usable(Location l){
  return l!=null&&l.hasAccuracy()&&RouteRules.usable(l.getLatitude(),l.getLongitude(),l.getAccuracy(),SystemClock.elapsedRealtime()-l.getElapsedRealtimeNanos()/1000000);
 }
 void update(Location l,double[] next,int nextStage,String status){
  if(closed||map==null)return;
  if(stage!=nextStage||target[0]!=next[0]||target[1]!=next[1]){
   stage=nextStage;target=next.clone();if(route!=null){map.getOverlays().remove(route);route=null;}
   summary.setText("Nowa misja · wyznacz trasę");goal.setPosition(new GeoPoint(target[0],target[1]));goal.setTitle(stage==3?"Skarb":"Misja "+(stage+1));
  }
  fix=usable(l)?new Location(l):null;
  gps.setText("KLUCZE "+GameHudState.keys(stage)+"/3 · "+(stage==3?"FINAŁ":"MISJA "+(stage+1))+"\n"+(fix==null?"Oczekiwanie na GPS":Math.round(GpsGate.distance(fix.getLatitude(),fix.getLongitude(),target[0],target[1]))+" m do celu · w linii prostej"));
  if(fix==null)map.getOverlays().remove(player);
  else {player.setPosition(new GeoPoint(fix.getLatitude(),fix.getLongitude()));if(!map.getOverlays().contains(player))map.getOverlays().add(player);
   if(!centeredOnFix){centeredOnFix=true;recenter();}}
  routeButton.setEnabled(!busy&&fix!=null);map.invalidate();
 }
 private void recenter(){
  if(usable(fix))map.getController().setCenter(new GeoPoint(fix.getLatitude(),fix.getLongitude()));
  else map.getController().setCenter(new GeoPoint(start[0],start[1]));
 }
 private void askRoute(){
  if(!usable(fix)||busy)return;
  if(!routeApproved){new AlertDialog.Builder(host).setTitle("Trasa piesza online")
   .setMessage("Wyznaczenie trasy przesyła aktualną pozycję i współrzędne bieżącego celu do publicznego serwera FOSSGIS/OSRM, który zapisuje żądania w logach. Trasa jest orientacyjna. Nie wchodź na zamknięte ścieżki. Dzieci korzystają z mapy z dorosłym.")
   .setNegativeButton("Anuluj",null).setPositiveButton("Wyznacz",(d,w)->{routeApproved=true;requestRoute();}).show();return;}
  requestRoute();
 }
 private void requestRoute(){
  if(closed||busy||!usable(fix))return;
  long now=SystemClock.elapsedRealtime();if(now-lastRequest<2000)return;lastRequest=now;
  final int requestedStage=stage;final double[] destination=target.clone();
  final String address=RouteRules.url(fix.getLatitude(),fix.getLongitude(),destination[0],destination[1]);
  busy=true;routeButton.setEnabled(false);summary.setText("Wyznaczanie trasy pieszej…");
  worker.execute(()->{
   try{
    HttpsURLConnection con=(HttpsURLConnection)new URL(address).openConnection();
    JSONObject data;
    try{con.setConnectTimeout(12000);con.setReadTimeout(15000);con.setRequestProperty("User-Agent",AGENT);con.setRequestProperty("Accept","application/json");con.setInstanceFollowRedirects(false);
     if(con.getResponseCode()!=200)throw new java.io.IOException("HTTP "+con.getResponseCode());
     try(InputStream in=con.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
      byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1){out.write(buf,0,n);if(out.size()>2000000)throw new java.io.IOException("Odpowiedź za duża");}
      data=new JSONObject(new String(out.toByteArray(),StandardCharsets.UTF_8));
     }
    }finally{con.disconnect();}
    if(!"Ok".equals(data.optString("code")))throw new java.io.IOException("Brak trasy");
    JSONObject r=data.getJSONArray("routes").getJSONObject(0);
    JSONArray coords=r.getJSONObject("geometry").getJSONArray("coordinates");
    if(coords.length()<2||coords.length()>10000)throw new java.io.IOException("Nieprawidłowa geometria");
    List<GeoPoint> line=new ArrayList<>();
    for(int i=0;i<coords.length();i++){JSONArray pair=coords.getJSONArray(i);double lon=pair.getDouble(0),lat=pair.getDouble(1);
     if(!GpsGate.valid(lat,lon))throw new java.io.IOException("Nieprawidłowa geometria");line.add(new GeoPoint(lat,lon));}
    double distance=r.getDouble("distance"),seconds=r.getDouble("duration");
    if(!Double.isFinite(distance)||distance<0||!Double.isFinite(seconds)||seconds<0)throw new java.io.IOException("Nieprawidłowa trasa");
    host.runOnUiThread(()->{if(closed)return;busy=false;routeButton.setEnabled(usable(fix));if(stage!=requestedStage||target[0]!=destination[0]||target[1]!=destination[1])return;
     if(route!=null)map.getOverlays().remove(route);route=new Polyline();route.setPoints(line);route.setColor(theme.route);route.setWidth(dp(5));map.getOverlays().add(0,route);
     summary.setText(String.format(Locale.US,"Trasa: %.0f m · ok. %d min (od wyznaczenia)",distance,Math.max(1,Math.round(seconds/60))));map.invalidate();
    });
   }catch(Exception e){host.runOnUiThread(()->{if(closed)return;busy=false;routeButton.setEnabled(usable(fix));if(stage!=requestedStage)return;if(route!=null){map.getOverlays().remove(route);route=null;map.invalidate();}summary.setText("Brak trasy online · użyj radaru i dostępnych ścieżek");});}
  });
 }
}
