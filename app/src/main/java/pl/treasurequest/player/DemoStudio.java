package pl.treasurequest.player;

import android.app.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.text.InputFilter;
import org.json.*;

 /** Local sandbox. No LocationManager, team, companion or achievement access. */
final class DemoStudio extends Dialog {
 interface Save {void save(JSONObject p,int action)throws Exception;}
  interface Marker {void show(JSONObject mission);}
  interface DraftBuilder {JSONObject build()throws JSONException;}
 static final int DRAFT=0,EXPORT=1,PLAY=2;
 private final Activity host;private JSONObject pack;private QuestTheme theme;private final Save save;private final Runnable importFile;private final Marker marker;private final boolean demo;
 private boolean edit,arrived;private int stage;private LinearLayout root;
 DemoStudio(Activity h,JSONObject p,boolean edit,Save save,Runnable importFile,Marker marker){super(h,android.R.style.Theme_Material_NoActionBar);host=h;pack=p;theme=QuestTheme.parse(p.optString("theme"));this.demo=DemoPack.isDemo(p);this.edit=edit||!demo;this.save=save;this.importFile=importFile;this.marker=marker;}
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 @Override protected void onCreate(Bundle b){super.onCreate(b);requestWindowFeature(Window.FEATURE_NO_TITLE);render();}
 @Override protected void onStart(){super.onStart();if(getWindow()!=null)getWindow().setLayout(-1,-1);}
 private void add(LinearLayout parent,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);parent.addView(v,lp);}
 private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(host);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;}
 private Button button(String s,Runnable action,boolean primary){Button b=new Button(host);b.setAllCaps(false);b.setText(s);b.setMinHeight(dp(48));if(primary)ThemeStyle.primary(b,theme);else ThemeStyle.button(b,theme);b.setOnClickListener(v->action.run());return b;}
 private LinearLayout card(){LinearLayout l=new LinearLayout(host);l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(14),dp(12),dp(14),dp(12));l.setBackground(ThemeStyle.panel(host,theme));return l;}
 private void msg(String s){Toast.makeText(host,s,Toast.LENGTH_LONG).show();}
 private void render(){
  ScrollView scroll=new ScrollView(host);scroll.setFillViewport(true);scroll.setBackgroundColor(theme.background);root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(16),dp(16),dp(24));scroll.addView(root);setContentView(scroll);
  add(root,button("‹ Menu główne",this::closeEditor,false),0);
  add(root,label("TREASURE QUEST OS · P7",12,theme.accent,true),16);
  add(root,label(edit?"Adventure Studio":"Ekspedycja testowa",30,theme.text,true),5);
  add(root,label(demo?"TRYB DEMO · bez GPS · tylko wirtualny skarb":"TRYB TERENOWY · GPS · zadania kamerowe",13,theme.gold,true),5);
  root.addView(new AdventureCanvas(host,theme,false,pack.optString("title").hashCode()),new LinearLayout.LayoutParams(-1,dp(150)));
  if(edit)editor();else game();
 }
 private EditText input(LinearLayout parent,String name,String value,int max,boolean single){
  add(parent,label(name,14,theme.text,true),9);EditText e=new EditText(host);e.setText(value);e.setSingleLine(single);if(!single)e.setMinLines(2);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});ThemeStyle.input(e,theme);add(parent,e,2);return e;
 }
 private void closeEditor(){if(!edit){dismiss();return;}new AlertDialog.Builder(host).setMessage("Zamknąć edytor? Niezapisane zmiany zostaną utracone.").setNegativeButton("Wróć",null).setPositiveButton("Zamknij",(x,y)->dismiss()).show();}
 @Override public void onBackPressed(){closeEditor();}
 private Spinner choices(LinearLayout root,String title,String[] values,int selected){
  add(root,label(title,14,theme.text,true),8);Spinner s=new Spinner(host);ArrayAdapter<String> a=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,values);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);s.setSelection(Math.max(0,selected));add(root,s,4);return s;
 }
 private static int selected(String[] a,String value){for(int i=0;i<a.length;i++)if(a[i].equals(value))return i;return 0;}
 private void coordinate(LinearLayout card,EditText[][] coords,int i,JSONArray value){
  coords[i][0]=input(card,"Szerokość geograficzna (lat)",value==null?"":value.optString(0,""),24,true);
  coords[i][1]=input(card,"Długość geograficzna (lon)",value==null?"":value.optString(1,""),24,true);
  for(EditText e:coords[i])e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_SIGNED|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
 }
 private void editor(){
  LinearLayout info=card();add(root,info,12);add(info,label("1 · Fabuła i świat",20,theme.gold,true),0);
  EditText name=input(info,"Nazwa przygody",pack.optString("title"),100,true),story=input(info,"Wprowadzenie fabularne",pack.optString("story"),2000,false);
  String[] names=new String[QuestTheme.values().length];for(int i=0;i<names.length;i++)names[i]=QuestTheme.values()[i].title;
  Spinner themes=choices(info,"Motyw",names,theme.ordinal());
  String[] levels={"Łatwy","Średni","Trudny","Ekspert"},types={"text","qr_clue","qr_item"};
  Spinner difficulty=choices(info,"Trudność (opis)",levels,selected(levels,pack.optString("difficulty")));
  CheckBox audio=new CheckBox(host);audio.setText("Narrator / audio w grze terenowej");audio.setTextColor(theme.text);audio.setChecked(!demo&&pack.optBoolean("audio",true));audio.setEnabled(!demo);add(info,audio,6);
  EditText[][] fields=new EditText[3][3],coords=new EditText[5][2];EditText[] clues=new EditText[3];Spinner[] kinds=new Spinner[3];String[] tokens=new String[3];
  if(!demo){LinearLayout start=card();add(root,start,12);add(start,label("2 · Punkt startowy",20,theme.gold,true),0);coordinate(start,coords,0,pack.optJSONArray("start"));}
  JSONArray a=pack.optJSONArray("missions");
  for(int i=0;i<3;i++){final int at=i;LinearLayout mission=card();add(root,mission,12);add(mission,label("Misja "+(i+1)+" · klucz",20,theme.gold,true),0);JSONObject m=a.optJSONObject(i);
   if(!demo){coordinate(mission,coords,i+1,m.optJSONArray("location"));kinds[i]=choices(mission,"Typ zadania",new String[]{"Zagadka","Podpowiedź QR","Przedmiot QR"},selected(types,CameraMissions.type(m)));}
   fields[i][0]=input(mission,"Zagadka / instrukcja",m.optString("q"),400,false);fields[i][1]=input(mission,"Odpowiedź",m.optString("a"),100,true);fields[i][2]=input(mission,"Podpowiedź",m.optString("hint"),400,false);
   if(!demo){tokens[i]=m.optString("camera_token");clues[i]=input(mission,"Treść znaleziska QR",m.optString("camera_clue"),400,false);
    add(mission,button("Pokaż znacznik QR",()->{if(kinds[at].getSelectedItemPosition()==0){msg("Wybierz typ zadania QR.");return;}try{tokens[at]=StudioDraft.marker(tokens[at]);marker.show(new JSONObject().put("camera_token",tokens[at]));}catch(Exception e){msg("Nie można pokazać znacznika.");}},false),6);
   }
  }
  if(!demo){LinearLayout finish=card();add(root,finish,12);add(finish,label("Finał · punkt skarbu",20,theme.gold,true),0);coordinate(finish,coords,4,pack.optJSONObject("treasure").optJSONArray("location"));add(finish,label("Sprawdź trasę osobiście. Używaj dostępnych ścieżek i znaczników tylko za zgodą. QR nie steruje fizycznym zamkiem.",14,theme.text,false),6);}
  DraftBuilder candidate=()->{
   String[][] data=new String[3][3];String[] type=new String[3],clue=new String[3];
   for(int i=0;i<3;i++){for(int j=0;j<3;j++)data[i][j]=fields[i][j].getText().toString();type[i]=demo?"text":types[kinds[i].getSelectedItemPosition()];clue[i]=demo?"":clues[i].getText().toString();if(!"text".equals(type[i]))tokens[i]=StudioDraft.marker(tokens[i]);}
   double[][] points=null;if(!demo){points=new double[5][2];for(int i=0;i<5;i++)for(int j=0;j<2;j++)points[i][j]=Double.parseDouble(coords[i][j].getText().toString().trim().replace(',','.'));}
   return StudioDraft.build(pack,name.getText().toString(),QuestTheme.values()[themes.getSelectedItemPosition()],levels[difficulty.getSelectedItemPosition()],story.getText().toString(),!demo&&audio.isChecked(),data,type,clue,tokens,points);
  };
  java.util.function.IntConsumer build=action->{try{
   JSONObject next=candidate.build();
   StudioPreview.Model model=StudioPreview.preview(next);
   if(!model.ready()){msg("Nie zapisano: "+firstIssue(model));return;}
   String note=model.warnings()>0?"Zapisano z "+model.warnings()+" uwagami.":null;
   if(action==PLAY&&!demo){new AlertDialog.Builder(host).setTitle("Rozpocząć grę terenową?").setMessage("Potwierdź, że sprawdziłeś trasę, masz zgodę na znaczniki i zapewnisz dzieciom opiekę dorosłego. Zastąpi to aktywną grę GPS.").setNegativeButton("Anuluj",null).setPositiveButton("Potwierdzam",(x,y)->deliver(next,action,note)).show();}else deliver(next,action,note);
  }catch(Exception e){msg("Sprawdź pola: "+e.getMessage());}};
  add(root,button("Podgląd przygody",()->{try{showPreview(StudioPreview.preview(candidate.build()));}catch(Exception e){msg("Sprawdź pola: "+e.getMessage());}},false),8);
  add(root,button("Zapisz szkic",()->build.accept(DRAFT),false),8);add(root,button("Eksportuj JSON 1.0",()->build.accept(EXPORT),false),6);add(root,button("Zapisz i zagraj",()->build.accept(PLAY),true),6);
  add(root,button("Wczytaj inny JSON",()->new AlertDialog.Builder(host).setMessage("Niezapisane zmiany zostaną utracone po wczytaniu.").setNegativeButton("Anuluj",null).setPositiveButton("Wczytaj",(x,y)->importFile.run()).show(),false),6);
 }
 private void deliver(JSONObject next,int action){deliver(next,action,null);}
 private void deliver(JSONObject next,int action,String note){try{save.save(next,action);pack=next;if(action==DRAFT){msg(note==null?"Szkic zapisany lokalnie.":note);}else if(action==PLAY){if(!demo)dismiss();else{theme=QuestTheme.parse(next.optString("theme"));stage=0;arrived=false;edit=false;render();}}}catch(Exception e){msg("Nie zapisano: "+e.getMessage());}}
 private String firstIssue(StudioPreview.Model model){for(StudioPreview.Issue issue:model.issues)if(issue.error())return issue.message;return "słuchaj uwag";}
 private static String typeLabel(String type){if(CameraMissionRules.TEXT.equals(type))return "Zagadka";if("qr_clue".equals(type))return "Podpowiedź QR";if("qr_item".equals(type))return "Przedmiot QR";return type;}
 private void showPreview(StudioPreview.Model model){
  AlertDialog.Builder dialog=new AlertDialog.Builder(host);
  dialog.setTitle("Podgląd przygody");
  LinearLayout content=new LinearLayout(host);
  content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(dp(16),dp(8),dp(16),dp(8));
  add(content,label(model.demo?"TRYB DEMO · bez GPS · skarb wirtualny":"TRYB TERENOWY · GPS · symulacja",13,theme.gold,true),4);
  add(content,label(model.title,24,theme.text,true),4);
  add(content,label(model.theme+" · "+(model.difficulty.isEmpty()?"—":model.difficulty)+(model.audio?" · z narratorem":" · bez narratora"),14,theme.text,false),4);
  if(!model.story.trim().isEmpty())add(content,label(model.story,15,theme.text,false),8);
  add(content,label("Walidacja szkicu (nie zapisuje zmian)",16,theme.gold,true),10);
  if(model.ready()&&model.warnings()==0)add(content,label("Błędy: 0 · Uwagi: 0 — szkic gotowy do zapisu lub eksportu.",15,theme.gold,true),4);
  else{add(content,label("Błędy: "+model.errors()+" · Uwagi: "+model.warnings(),15,theme.text,true),4);
   for(StudioPreview.Issue issue:model.issues){TextView item=label((issue.error()?"Błąd: ":"Uwaga: ")+issue.message,14,issue.error()?0xFFFF6B6B:theme.gold,false);item.setMinLines(2);add(content,item,4);}
  }
  add(content,label("Misje i trasa",16,theme.gold,true),10);
  for(int i=0;i<model.missions.size();i++){
   StudioPreview.Mission mission=model.missions.get(i);
   LinearLayout card=card();
   add(card,label("Misja "+mission.index+" · "+typeLabel(mission.type),20,theme.gold,true),0);
   add(card,label(mission.question,16,theme.text,false),4);
   add(card,label("Odpowiedź: "+mission.answer,14,theme.text,false),2);
   add(card,label("Podpowiedź: "+(mission.hint.isEmpty()?"—":mission.hint),14,theme.text,false),2);
   add(card,label("Współrzędne: "+mission.coordinateLabel(),14,theme.text,false),2);
   int from=model.demo?i:i+1,to=model.demo?i+1:i+2;
   if(from<model.route.size()&&to<model.route.size()){
    double[] a=model.route.get(from),b=model.route.get(to);
    double distance=model.geo?GpsGate.distance(a[0],a[1],b[0],b[1]):0;
    add(card,label("Odcinek do "+(to==model.route.size()-1?"skarbu":"misji "+(i+2))+": "+(model.geo?StudioPreview.meters(distance):"punkt demo"),14,theme.text,false),2);
   }
   add(content,card,8);
  }
  add(content,label(model.demo?"Trasa demo: 4 punkty na mapie 640 × 172.":"Trasa: start → 3 misje → skarb · "+StudioPreview.meters(model.routeMeters),14,theme.text,false),6);
  RouteMap map=new RouteMap(host,model);
  map.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(190)));
  add(content,map,10);
  ScrollView scroll=new ScrollView(host);
  scroll.setFillViewport(true);
  scroll.addView(content);
  dialog.setView(scroll);
  dialog.setNegativeButton("Zamknij",(d,w)->d.dismiss());
  dialog.show();
 }
 private final class RouteMap extends View{
   private final StudioPreview.Model model;
   private final Paint routePaint=new Paint(Paint.ANTI_ALIAS_FLAG);
   private final Paint textPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
   private final float[] xs=new float[8];
   private final float[] ys=new float[8];
   RouteMap(Activity host,StudioPreview.Model model){super(host);this.model=model;setContentDescription("Podgląd trasy przygody");textPaint.setTextSize(dp(16));textPaint.setTextAlign(Paint.Align.CENTER);}
  @Override protected void onDraw(Canvas canvas){
   super.onDraw(canvas);
   canvas.drawColor(theme.surface);
   float pad=dp(12);
   float w=getWidth()-pad*2,h=getHeight()-pad*2;
   if(w<=0||h<=0)return;
   float minLon,maxLon,minLat,maxLat;
   if(model.demo){minLon=0;maxLon=640;minLat=0;maxLat=172;}
   else{minLon=(float)model.minLon;maxLon=(float)model.maxLon;minLat=(float)model.minLat;maxLat=(float)model.maxLat;}
   float spanLon=Math.max(0.0001f,(float)(maxLon-minLon));
   float spanLat=Math.max(0.0001f,(float)(maxLat-minLat));
   float scale=Math.min(w/spanLon,h/spanLat);
   float mapW=spanLon*scale,mapH=spanLat*scale;
   float offX=pad+(w-mapW)/2,offY=pad+(h-mapH)/2;
   Paint paint=routePaint;
      paint.setColor(theme.grid);
      paint.setStrokeWidth(dp(2));
      for(int i=1;i<4;i++){float y=offY+mapH*i/4;canvas.drawLine(offX,y,offX+mapW,y,paint);}
      for(int i=1;i<6;i++){float x=offX+mapW*i/6;canvas.drawLine(x,offY,x,offY+mapH,paint);}
      int points=Math.min(model.route.size(),xs.length);
      for(int i=0;i<points;i++){
       double[] point=model.route.get(i);
       if(model.demo){xs[i]=offX+(float)(point[0]/640)*mapW;ys[i]=offY+(float)(point[1]/172)*mapH;}
       else{xs[i]=offX+(float)((point[1]-minLon)/spanLon)*mapW;ys[i]=offY+(float)((maxLat-point[0])/spanLat)*mapH;}
      }
      paint.setStrokeWidth(dp(3));
      paint.setColor(theme.route);
      for(int i=1;i<points;i++)canvas.drawLine(xs[i-1],ys[i-1],xs[i],ys[i],paint);
      Paint text=textPaint;
      for(int i=0;i<points;i++){
       boolean last=i==points-1;
       paint.setColor(last?theme.gold:(i==0?theme.player:theme.accent));
       canvas.drawCircle(xs[i],ys[i],dp(9),paint);
       text.setColor(AdventureGraphics.ink(paint.getColor()));
       canvas.drawText(last?"S":String.valueOf(i),xs[i],ys[i]+dp(6),text);
      }
  }
 }
 private void game(){
  add(root,label(pack.optString("title"),25,theme.text,true),10);if(stage==0&&!arrived&&!pack.optString("story").trim().isEmpty())add(root,label(pack.optString("story"),16,theme.text,false),5);
  LinearLayout progress=new LinearLayout(host);for(int i=0;i<4;i++){TextView t=label(i<3?"Klucz "+(i+1):"Skarb",12,i<stage?AdventureGraphics.ink(theme.gold):theme.text,true);t.setGravity(Gravity.CENTER);t.setPadding(0,dp(8),0,dp(8));t.setBackgroundColor(i<stage?theme.gold:theme.surface);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(0,0,dp(3),0);progress.addView(t,lp);}add(root,progress,10);
  root.addView(new MapPreview(host),new LinearLayout.LayoutParams(-1,dp(120)));
  LinearLayout mission=card();add(root,mission,10);
  if(stage==4){add(mission,label("Skarb zdobyty!",27,theme.gold,true),0);add(mission,label("3/3 klucze · ukończono symulację",16,theme.text,false),5);add(mission,button("Zagraj ponownie",()->{stage=0;arrived=false;render();},true),8);}
  else if(!arrived){add(mission,label(stage==3?"Finał · odnajdź skrzynię":"Misja "+(stage+1)+" z 3",23,theme.gold,true),0);add(mission,label("Przejście symulowane. Nie musisz wychodzić z domu.",15,theme.text,false),6);add(mission,button("Symuluj dojście do "+(stage==3?"skarbu":"punktu"),()->{arrived=true;render();},true),8);}
  else if(stage==3){add(mission,label("Wirtualna skrzynia",24,theme.gold,true),0);add(mission,button("Otwórz skarb",()->advance(true),true),10);}
  else{JSONObject m=pack.optJSONArray("missions").optJSONObject(stage);add(mission,label(m.optString("q"),21,theme.text,true),0);EditText answer=input(mission,"Twoja odpowiedź","",100,true);
   add(mission,button("Sprawdź odpowiedź",()->{if(DemoRules.matches(answer.getText().toString(),m.optString("a")))advance(true);else answer.setError("Spróbuj ponownie");},true),8);
   TextView hint=label("",15,theme.gold,false);add(mission,hint,5);add(mission,button("Podpowiedź",()->hint.setText(m.optString("hint")),false),5);
  }
  add(root,button("Edytuj własną przygodę",()->{edit=true;render();},false),12);
  add(root,button("Eksportuj JSON",()->{try{save.save(pack,EXPORT);}catch(Exception e){msg("Nie zapisano: "+e.getMessage());}},false),5);
 }
 private void advance(boolean correct){stage=DemoRules.next(stage,arrived,correct);arrived=false;render();}
 private final class MapPreview extends View{
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);MapPreview(Activity a){super(a);setContentDescription("Schemat demonstracyjny, nie rzeczywista mapa");}
  @Override protected void onDraw(Canvas c){super.onDraw(c);c.drawColor(theme.surface);AdventureGraphics.Frame f=AdventureGraphics.fit(getWidth(),getHeight(),640,172);if(!f.valid())return;c.save();c.translate(f.x,f.y);c.scale(f.width/640,f.height/172);
   float x=55,y=100;JSONArray a=pack.optJSONArray("missions");for(int i=0;i<4;i++){JSONObject m=i<3?a.optJSONObject(i):pack.optJSONObject("treasure");float nx=(float)m.optDouble("x"),ny=(float)m.optDouble("y");p.setColor(theme.grid);p.setStrokeWidth(5);c.drawLine(x,y,nx,ny,p);x=nx;y=ny;}
   for(int i=0;i<4;i++){JSONObject m=i<3?a.optJSONObject(i):pack.optJSONObject("treasure");float nx=(float)m.optDouble("x"),ny=(float)m.optDouble("y");p.setColor(i<stage?theme.gold:i==stage?theme.accent:theme.background);c.drawCircle(nx,ny,17,p);p.setColor(AdventureGraphics.ink(i<stage?theme.gold:i==stage?theme.accent:theme.background));p.setTextSize(20);p.setTextAlign(Paint.Align.CENTER);c.drawText(i==3?"S":String.valueOf(i+1),nx,ny+7,p);}
   c.restore();
  }
 }
}
