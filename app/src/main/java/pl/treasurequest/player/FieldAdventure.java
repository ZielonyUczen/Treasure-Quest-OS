package pl.treasurequest.player;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;
import java.util.function.Supplier;
import org.json.JSONArray;
import org.json.JSONObject;

/** Records a real, organizer-walked route; never generates random locations. */
final class FieldAdventure extends Dialog {
 interface OnReady {void accept(String json)throws Exception;}
 private static final String[] NAMES={"Start","Misja 1","Misja 2","Misja 3","Skarb"};
 private final Activity host; private final QuestTheme theme;
 private final Supplier<Location> fixes;
 private final OnReady onReady; private final Runnable resetStationary;
 private final SharedPreferences prefs;
 private final double[][] points=new double[FieldRules.COUNT][2];
 private int count;
 private TextView instructions,quality,pointsView;
 private Button capture,undo,finish;
 private CheckBox approved;
 FieldAdventure(Activity host,QuestTheme theme,Supplier<Location> fixes,Runnable resetStationary,OnReady onReady){
  super(host,android.R.style.Theme_Material_NoActionBar);
  this.host=host;this.theme=theme;this.fixes=fixes;this.onReady=onReady;this.resetStationary=resetStationary;
  prefs=host.getSharedPreferences("field-draft",0);
  restore();
 }
 private void restore(){
  try{JSONArray a=new JSONArray(prefs.getString("points","[]"));
   for(int i=0;i<Math.min(a.length(),FieldRules.COUNT);i++){
    JSONArray p=a.getJSONArray(i);double lat=p.getDouble(0),lon=p.getDouble(1);
    if(!FieldRules.separated(points,count,lat,lon))break;points[count][0]=lat;points[count][1]=lon;count++;
   }
  }catch(Exception ignored){count=0;}
 }
 private JSONArray point(int i)throws Exception{return new JSONArray().put(points[i][0]).put(points[i][1]);}
 private void persist(){try{JSONArray a=new JSONArray();for(int i=0;i<count;i++)a.put(point(i));prefs.edit().putString("points",a.toString()).apply();}catch(Exception ignored){}}
 private TextView text(LinearLayout root,String value,int size){
  TextView t=new TextView(host);t.setText(value);t.setTextColor(theme.text);t.setTextSize(size);root.addView(t);return t;
 }
 private Button button(LinearLayout root,String title,Runnable action){
  Button b=new Button(host);b.setText(title);b.setAllCaps(false);b.setOnClickListener(v->action.run());ThemeStyle.button(b,theme);root.addView(b);return b;
 }
 @Override protected void onCreate(Bundle saved){
  super.onCreate(saved);requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(host);LinearLayout root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);
  int pad=Math.round(18*host.getResources().getDisplayMetrics().density);root.setPadding(pad,pad,pad,pad);root.setBackgroundColor(theme.background);scroll.addView(root);
  text(root,"Adventure Studio · Pomiar trasy",24);
  text(root,"W dzień, z dorosłym: przejdź bezpieczną trasę po publicznych ścieżkach. Przy każdym punkcie zatrzymaj się na 10–20 sekund, aż pojawi się stabilna średnia GPS, a następnie zapisz punkt. Punkty i szkic pozostają na urządzeniu.",15);
  instructions=text(root,"",18);quality=text(root,"",15);pointsView=text(root,"",15);
  capture=button(root,"Zapisz aktualną pozycję",this::capture);
  undo=button(root,"Cofnij ostatni punkt",()->{if(count>0){count--;persist();approved.setChecked(false);render();}});
  approved=new CheckBox(host);approved.setText("Sprawdziłem dostępność i bezpieczeństwo trasy oraz zgodę na umieszczenie skrzyni. Przygoda jest dla rodziny pod opieką dorosłego.");approved.setTextColor(theme.text);root.addView(approved);
  approved.setOnCheckedChangeListener((b,c)->render());
  finish=button(root,"Zakończ pomiar",this::finish);
  button(root,"Zamknij — zachowaj szkic",this::dismiss);
  setContentView(scroll);render();
 }
 @Override protected void onStart(){super.onStart();Window w=getWindow();if(w!=null){w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}}
 private boolean usable(Location l){return l!=null&&l.hasAccuracy()&&FieldRules.usable(l.getLatitude(),l.getLongitude(),l.getAccuracy(),SystemClock.elapsedRealtime()-l.getElapsedRealtimeNanos()/1000000);}
 void updateFix(){if(quality==null)return;Location l=fixes.get();
  quality.setText(l==null?"GPS: czekam na stabilną serię pomiarów (min. 8 s)":String.format(Locale.US,"GPS ±%.1f m · %s",l.hasAccuracy()?l.getAccuracy():Double.NaN,usable(l)?"gotowy":"wymagana dokładność do 10 m"));
  capture.setEnabled(count<FieldRules.COUNT&&usable(l));
 }
 private void render(){
  if(instructions==null||approved==null||finish==null)return;
  instructions.setText(count==FieldRules.COUNT?"Wszystkie punkty zapisane. Sprawdź trasę.":"Następny punkt: "+NAMES[count]+" ("+(count+1)+"/5)");
  StringBuilder s=new StringBuilder();
  for(int i=0;i<count;i++)s.append(String.format(Locale.US,"%s: %.6f, %.6f\n",NAMES[i],points[i][0],points[i][1]));
  double length=FieldRules.length(points,count);s.append(String.format(Locale.US,"Suma odcinków w linii prostej: %.0f m\nCel: 300–500 m; rzeczywista droga może być dłuższa.",length));
  if(count==FieldRules.COUNT&&(length<300||length>500))s.append("\nTrasa poza zakresem testowym — cofnij punkt i dostosuj trasę.");
  pointsView.setText(s.toString());undo.setEnabled(count>0);finish.setEnabled(count==FieldRules.COUNT&&length>=300&&length<=500&&approved.isChecked());updateFix();
 }
 private void capture(){
  Location l=fixes.get();if(count>=FieldRules.COUNT||!usable(l)){updateFix();return;}
  if(!FieldRules.separated(points,count,l.getLatitude(),l.getLongitude())){
   new AlertDialog.Builder(host).setMessage("Ten punkt jest bliżej niż 60 m od wcześniej zapisanego punktu. Wybierz inną dostępną ścieżkę.").setPositiveButton("OK",null).show();return;
  }
  points[count][0]=l.getLatitude();points[count][1]=l.getLongitude();count++;persist();resetStationary.run();approved.setChecked(false);render();
 }
 private void finish(){
  double length=FieldRules.length(points,count);if(count!=FieldRules.COUNT||length<300||length>500||!approved.isChecked())return;
  new AlertDialog.Builder(host).setTitle("Rozpocząć nową przygodę?")
   .setMessage("Zapisane punkty posłużą do utworzenia przygody. Sprawdź, czy trasa jest bezpieczna. W trybie zaawansowanym zastąpi to bieżącą grę; w Studio powstanie szkic.")
   .setNegativeButton("Anuluj",null).setPositiveButton("Utwórz",(d,w)->{
    try{onReady.accept(makePack());prefs.edit().remove("points").apply();dismiss();}
    catch(Exception e){new AlertDialog.Builder(host).setMessage("Błąd pakietu: "+e.getMessage()).setPositiveButton("OK",null).show();}
   }).show();
 }
 private String makePack()throws Exception{
  JSONObject p=new JSONObject();
  p.put("schema_version","0.3").put("coordinate_system","WGS84").put("title","Tajemnica trzech kluczy").put("theme",theme.title).put("difficulty","Łatwy").put("navigation","map").put("mode","Współpraca rodzinna").put("audio",true).put("start",point(0));
  String[][] puzzles={{"Mam cztery nogi, ale nie chodzę. Co to jest?","stół","Możesz przy mnie zjeść obiad."},{"Ile boków ma trójkąt?","3","Policz trzy proste krawędzie."},{"Co pokazuje godziny, ale nie mówi?","zegar","Ma wskazówki lub cyfry."}};
  JSONArray missions=new JSONArray();
  for(int i=0;i<3;i++)missions.put(new JSONObject().put("id","field_"+(i+1)).put("location",point(i+1)).put("radius_m",FieldRules.RADIUS_M).put("q",puzzles[i][0]).put("a",puzzles[i][1]).put("hint",puzzles[i][2]));
  p.put("missions",missions).put("treasure",new JSONObject().put("location",point(4)).put("physical",true).put("virtual",true));
  return p.toString(2);
 }
}
