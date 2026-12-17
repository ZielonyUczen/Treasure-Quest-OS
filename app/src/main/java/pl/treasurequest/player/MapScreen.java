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
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.ITileSource;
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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.Executors;
import javax.net.ssl.HttpsURLConnection;

/** Full-window, optional online map. Only the current quest target is provided. */
final class MapScreen extends Dialog {
 private static final String AGENT="TreasureQuestOS/0.3 (Android; private alpha)";
 private final Activity host; private final QuestTheme theme; private final Runnable inventory;
 private final OfflineStore store;
 private final double[] start;
 private double[] target;
 private int stage;
 private OfflinePackage offline;
 private OfflineTiles.Handle tilesHandle;
 private RouteOutcome outcome;
 private boolean routeDirty = true;
 private MapView map;
 private Marker player, goal;
 private Polyline route;
 private TextView gps, summary;
 private Button routeButton;
 private Location fix;
 private boolean closed, busy, centeredOnFix, routeApproved;
 private long lastRequest=-10000;
 private final ExecutorService worker=Executors.newSingleThreadExecutor();

 MapScreen(Activity host,double[] start,double[] target,int stage,QuestTheme theme,Runnable inventory,OfflineStore store){
  super(host,android.R.style.Theme_Material_NoActionBar);
  this.host=host;this.theme=theme;this.start=start.clone();this.target=target.clone();this.stage=stage;this.inventory=inventory;this.store=store;
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView panel(String text,int size){
  TextView t=new TextView(host);t.setText(text);t.setTextColor(theme.text);t.setTextSize(size);t.setPadding(dp(10),dp(5),dp(10),dp(5));return t;
 }
 // 32dp for panel margins and padding, 80dp per action at default scale.
 static boolean splitActions(int widthDp,float fontScale){
  return widthDp-32 < 4*80*Math.max(1f,fontScale);
 }

 private Button button(LinearLayout row,String title,View.OnClickListener action){
  Button b=new Button(host);b.setText(title);b.setAllCaps(false);b.setTextSize(12);b.setOnClickListener(action);ThemeStyle.button(b,theme);
  b.setMinHeight(dp(48));b.setPadding(dp(4),dp(6),dp(4),dp(6));
  row.addView(b,new LinearLayout.LayoutParams(0,-2,1));return b;
 }
 private void setupTiles() throws OfflineException {
  double pad=0.1;
  OfflinePackage p=store==null?null:store.currentFor(start[0]-pad,start[1]-pad,target[0]+pad,target[1]+pad,OfflineLimits.MAX_ZOOM,System.currentTimeMillis());
  if(p==null){
    map.setTileSource(new XYTileSource("OSM-Standard",0,19,256,".png",new String[]{"https://tile.openstreetmap.org/"}));
    map.getController().setZoom(17.0);
    return;
  }
  offline=p;
  ITileSource source=new XYTileSource("Offline-"+p.manifest.packageId,0,p.manifest.maxZoom,256,".png",new String[0]);
  tilesHandle=OfflineTiles.create(host,p.tileFile(),source);
  map.setTileProvider(tilesHandle.provider());
  map.getController().setZoom(Math.min(17.0,p.manifest.maxZoom));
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
  map.setMultiTouchControls(true);
  try { setupTiles(); } catch (OfflineException e) { throw new IllegalStateException("Mapa offline: " + e.getMessage(), e); }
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
  button(row,"Kompas",v->dismiss());button(row,"Plecak",v->inventory.run());
  // Keep action names readable on narrow displays and with enlarged text.
  android.content.res.Configuration config=host.getResources().getConfiguration();
  boolean compact=splitActions(config.screenWidthDp,config.fontScale);
  LinearLayout navigation=compact?new LinearLayout(host):row;
  button(navigation,"Wycentruj",v->recenter());
  routeButton=button(navigation,"Wyznacz",v->askRoute());ThemeStyle.primary(routeButton,theme);routeButton.setEnabled(false);bottom.addView(row);
  if(compact)bottom.addView(navigation);
  LinearLayout row2=new LinearLayout(host);
  button(row2,"Licencje",v->showLicenses());
  if(offline==null) button(row2,"Pobierz pakiet",v->showDownloadDialog());
  bottom.addView(row2);
  String creditsText=offline==null?"© OpenStreetMap contributors · OSRM / FOSSGIS · Popraw mapę"
   :"© OpenStreetMap contributors · "+offline.manifest.packageId+" · "+offline.manifest.dataVintageUtc+" · ODbL-1.0 · Popraw mapę";
  TextView credits=panel(creditsText,11);
  credits.setOnClickListener(v->{try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")));}catch(Exception ignored){}});
  bottom.addView(credits);
  TextView edit=panel("Popraw dane mapy (OpenStreetMap)",11);
  edit.setOnClickListener(v->{try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/fixthemap")));}catch(Exception ignored){}});
  bottom.addView(edit);FrameLayout.LayoutParams bottomParams=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);bottomParams.setMargins(dp(10),0,dp(10),dp(10));frame.addView(bottom,bottomParams);
  if(offline!=null){
   outcome=OfflineRouting.resolve(offline,start[0],start[1],target[0],target[1],stage,System.currentTimeMillis());
   routeDirty=true;
   if(outcome.kind==RouteKind.PRECOMPUTED)drawRoute(outcome,fix);
   else if(outcome.kind==RouteKind.NONE)summary.setText(outcome.message);
  }
  setContentView(frame);
 }
 @Override protected void onStart(){super.onStart();Window w=getWindow();if(w!=null){w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}map.onResume();}
 @Override protected void onStop(){if(map!=null)map.onPause();super.onStop();}
 @Override public void dismiss(){super.dismiss();if(!closed){closed=true;worker.shutdownNow();if(tilesHandle!=null){tilesHandle.release();tilesHandle=null;}if(map!=null)map.onDetach();}}
 private boolean usable(Location l){
  return l!=null&&l.hasAccuracy()&&RouteRules.usable(l.getLatitude(),l.getLongitude(),l.getAccuracy(),SystemClock.elapsedRealtime()-l.getElapsedRealtimeNanos()/1000000);
 }
 void update(Location l,double[] next,int nextStage,String status){
  if(closed||map==null)return;
  if(stage!=nextStage||target[0]!=next[0]||target[1]!=next[1]){
   stage=nextStage;target=next.clone();
   if(offline!=null){outcome=OfflineRouting.resolve(offline,start[0],start[1],target[0],target[1],stage,System.currentTimeMillis());routeDirty=true;}
   else {if(route!=null){map.getOverlays().remove(route);route=null;}summary.setText("Nowa misja · wyznacz trasę");}
   goal.setPosition(new GeoPoint(target[0],target[1]));goal.setTitle(stage==3?"Skarb":"Misja "+(stage+1));
  }
  fix=usable(l)?new Location(l):null;
  String mode=offline==null?"ONLINE":"OFFLINE · "+offline.manifest.packageId+" · "+offline.daysLeft(System.currentTimeMillis())+" dni";
  gps.setText("KLUCZE "+GameHudState.keys(stage)+"/3 · "+(stage==3?"FINAŁ":"MISJA "+(stage+1))+"\n"+(fix==null?"Oczekiwanie na GPS":Math.round(GpsGate.distance(fix.getLatitude(),fix.getLongitude(),target[0],target[1]))+" m do celu · w linii prostej")+"\n"+mode);
  if(fix==null)map.getOverlays().remove(player);
  else {player.setPosition(new GeoPoint(fix.getLatitude(),fix.getLongitude()));if(!map.getOverlays().contains(player))map.getOverlays().add(player);
   if(!centeredOnFix){centeredOnFix=true;recenter();}}
  routeButton.setEnabled(!busy&&fix!=null);
  if(offline!=null&&outcome!=null){
   boolean need=routeDirty||(route==null&&outcome.kind==RouteKind.STRAIGHT_LINE&&fix!=null);
   if(need){drawRoute(displayOutcome(),fix);routeDirty=false;}
  }else if(route!=null){map.getOverlays().remove(route);route=null;}
  map.invalidate();
 }
 private RouteOutcome displayOutcome(){
  if(offline==null||outcome==null)return outcome;
  if(outcome.kind==RouteKind.STRAIGHT_LINE&&fix!=null)
   return RouteOutcome.straight(fix.getLatitude(),fix.getLongitude(),target[0],target[1]);
  return outcome;
 }
 private void drawRoute(RouteOutcome o,Location fix){
  if(route!=null){map.getOverlays().remove(route);route=null;}
  if(o==null||o.kind==RouteKind.NONE){if(o!=null)summary.setText(o.message);return;}
  List<GeoPoint> line=new ArrayList<>();
  for(double[] p:o.line)line.add(new GeoPoint(p[0],p[1]));
  route=new Polyline();route.setPoints(line);
  if(o.isRoute()){route.setColor(theme.route);route.setWidth(dp(5));}
  else{route.setColor(Color.GRAY);route.setWidth(dp(3));}
  map.getOverlays().add(0,route);
  summary.setText(o.message);
 }
 private void showLicenses(){
  String msg=offline==null?
   "© OpenStreetMap contributors · OSRM / FOSSGIS\nDane OSM na licencji ODbL 1.0. Trasa online wymaga zgody na przesłanie współrzędnych; serwer może logować żądania."
   :"Atrybucja: "+offline.manifest.attribution+"\nLicencja: "+offline.manifest.license+"\nObszar: "+offline.manifest.areaName+" ("+offline.manifest.country+")\nData danych: "+offline.manifest.dataVintageUtc+"\nWażność do: "+offline.manifest.expiresUtc()+"\nTrasy w pakiecie: "+offline.manifest.routeCount+"\n\nDane OSM na ODbL 1.0; pakiet jest bazą pochodną. Kopie danych/środki odtworzenia udostępniane są na żądanie. Mapa: © OpenStreetMap contributors.";
  new AlertDialog.Builder(host).setTitle("Licencje danych").setMessage(msg)
   .setPositiveButton("OK",null)
   .setNeutralButton("OpenStreetMap",(d,w)->{try{host.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")));}catch(Exception ignored){}})
   .show();
 }

 private void showDownloadDialog(){
  EditText input=new EditText(host);
  input.setHint("https://…/katalog z manifest.json");
  input.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
  new AlertDialog.Builder(host)
   .setTitle("Pobierz pakiet offline")
   .setMessage("Podaj adres HTTPS katalogu z plikami manifest.json i SHA256SUMS. Pobieranie następuje po pokazaniu rozmiaru i zgodzie; po instalacji mapa działa bez sieci.")
   .setView(input)
   .setPositiveButton("Sprawdź",(d,w)->{String url=input.getText().toString().trim();if(!url.startsWith("https://")){summary.setText("Adres pakietu musi zaczynać się od https://");return;}inspectDownload(url);})
   .setNegativeButton("Anuluj",null).show();
 }

 private void inspectDownload(String url){
  summary.setText("Sprawdzam pakiet…");
  worker.execute(()->{
   try{
    OfflineManifest m=OfflineDownloader.inspect(new OfflineHttpSource(url,AGENT,new AtomicBoolean(false)),new AtomicBoolean(false));
    host.runOnUiThread(()->{if(!closed)showInstallDialog(m,url);});
   }catch(Exception e){
    host.runOnUiThread(()->{if(!closed)summary.setText("Nie można sprawdzić pakietu: "+e.getMessage());});
   }
  });
 }

 private void showInstallDialog(OfflineManifest m,String url){
  if(closed)return;
  new AlertDialog.Builder(host)
   .setTitle(m.packageId)
   .setMessage("Obszar: "+m.areaName+" ("+m.country+")\nRozmiar: "+(m.totalBytes()/1048576)+" MB\nWażność do: "+m.expiresUtc()+"\nTrasy: "+m.routeCount+"\n\nZainstalować w danych aplikacji? Po instalacji mapa działa bez sieci.")
   .setPositiveButton("Pobierz",(d,w)->downloadPackage(url))
   .setNegativeButton("Anuluj",null).show();
 }

 private void downloadPackage(String url){
  final AtomicBoolean cancelled=new AtomicBoolean(false);
  final AlertDialog[] progressRef=new AlertDialog[1];
  final AlertDialog progress=new AlertDialog.Builder(host)
   .setTitle("Pobieranie…").setMessage("Można anulować w każdej chwili.")
   .setNegativeButton("Anuluj",(d,w)->{cancelled.set(true);progressRef[0].dismiss();})
   .show();
  progressRef[0]=progress;
  worker.execute(()->{
   try{
    OfflinePackage p=OfflineDownloader.install(new OfflineHttpSource(url,AGENT,cancelled),store,cancelled,System.currentTimeMillis());
    host.runOnUiThread(()->{progress.dismiss();applyOffline(p,true);summary.setText("Zainstalowano "+p.manifest.packageId+" · "+(p.manifest.totalBytes()/1048576)+" MB");});
   }catch(OfflineCancelledException e){
    host.runOnUiThread(()->{if(!closed)progress.dismiss();});
   }catch(Exception e){
    host.runOnUiThread(()->{progress.dismiss();if(!closed)summary.setText("Nie można zainstalować pakietu: "+e.getMessage());});
   }
  });
 }

 private void applyOffline(OfflinePackage p,boolean redraw){
  if(tilesHandle!=null){tilesHandle.release();tilesHandle=null;}
  offline=p;
  try{
   ITileSource source=new XYTileSource("Offline-"+p.manifest.packageId,0,p.manifest.maxZoom,256,".png",new String[0]);
   tilesHandle=OfflineTiles.create(host,p.tileFile(),source);
   map.setTileProvider(tilesHandle.provider());
   map.getController().setZoom(Math.min(17.0,p.manifest.maxZoom));
   outcome=OfflineRouting.resolve(p,start[0],start[1],target[0],target[1],stage,System.currentTimeMillis());
   routeDirty=redraw;
   if(redraw)drawRoute(displayOutcome(),fix);
  }catch(OfflineException e){
   offline=null;tilesHandle=null;
   summary.setText("Nie można użyć pakietu offline: "+e.getMessage());
  }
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
