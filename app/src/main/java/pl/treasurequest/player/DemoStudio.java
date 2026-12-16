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
 interface Save {void save(JSONObject p,boolean export);}
 private final Activity host;private JSONObject pack;private QuestTheme theme;private final Save save;private final Runnable importFile;
 private boolean edit,arrived;private int stage;private LinearLayout root;
 DemoStudio(Activity h,JSONObject p,boolean edit,Save save,Runnable importFile){super(h,android.R.style.Theme_Material_NoActionBar);host=h;pack=p;theme=QuestTheme.parse(p.optString("theme"));this.edit=edit;this.save=save;this.importFile=importFile;}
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
  add(root,button("‹ Menu główne",this::dismiss,false),0);
  add(root,label("TREASURE QUEST OS · P7",12,theme.accent,true),16);
  add(root,label(edit?"Adventure Studio":"Ekspedycja testowa",30,theme.text,true),5);
  add(root,label("TRYB DEMO · bez GPS · tylko wirtualny skarb",13,theme.gold,true),5);
  root.addView(new AdventureCanvas(host,theme,false,pack.optString("title").hashCode()),new LinearLayout.LayoutParams(-1,dp(150)));
  if(edit)editor();else game();
 }
 private EditText input(LinearLayout parent,String name,String value,int max,boolean single){
  add(parent,label(name,14,theme.text,true),9);EditText e=new EditText(host);e.setText(value);e.setSingleLine(single);if(!single)e.setMinLines(2);e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(max)});ThemeStyle.input(e,theme);add(parent,e,2);return e;
 }
 private void editor(){
  LinearLayout card=card();add(root,card,12);add(card,label("1 · Wybierz świat i nazwę",20,theme.text,true),0);
  EditText name=input(card,"Nazwa przygody",pack.optString("title"),100,true);
  Spinner themes=new Spinner(host);String[] names=new String[QuestTheme.values().length];for(int i=0;i<names.length;i++)names[i]=QuestTheme.values()[i].title;
  ArrayAdapter<String> adapter=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,names);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);themes.setAdapter(adapter);themes.setSelection(theme.ordinal());add(card,themes,6);
  add(card,label("Poziom trudności (opis)",14,theme.text,true),8);Spinner difficulty=new Spinner(host);String[] levels={"Łatwy","Średni","Trudny","Ekspert"};ArrayAdapter<String> da=new ArrayAdapter<>(host,android.R.layout.simple_spinner_item,levels);da.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);difficulty.setAdapter(da);for(int i=0;i<levels.length;i++)if(levels[i].equals(pack.optString("difficulty")))difficulty.setSelection(i);add(card,difficulty,5);
  EditText[][] fields=new EditText[3][3];JSONArray a=pack.optJSONArray("missions");
  for(int i=0;i<3;i++){LinearLayout mission=card();add(root,mission,12);add(mission,label("Misja "+(i+1)+" · klucz",20,theme.gold,true),0);JSONObject m=a.optJSONObject(i);
   fields[i][0]=input(mission,"Zagadka",m.optString("q"),400,false);fields[i][1]=input(mission,"Odpowiedź",m.optString("a"),100,true);fields[i][2]=input(mission,"Podpowiedź",m.optString("hint"),400,false);
  }
  add(root,label("2 · Zapisz i uruchom. Punkty mapy demonstracyjnej są ustawiane automatycznie.",15,theme.text,false),12);
  java.util.function.Consumer<Boolean> build=export->{try{String[][] data=new String[3][3];for(int i=0;i<3;i++)for(int j=0;j<3;j++)data[i][j]=fields[i][j].getText().toString();
   JSONObject next=DemoPack.create(name.getText().toString(),QuestTheme.values()[themes.getSelectedItemPosition()],levels[difficulty.getSelectedItemPosition()],data);save.save(next,export);pack=next;theme=QuestTheme.parse(next.optString("theme"));if(!export){stage=0;arrived=false;edit=false;render();}
  }catch(Exception e){msg("Sprawdź pola: "+e.getMessage());}};
  add(root,button("Zapisz i zagraj",()->build.accept(false),true),10);add(root,button("Zapisz własny JSON",()->build.accept(true),false),6);
  add(root,button("Wczytaj JSON demo",()->new AlertDialog.Builder(host).setMessage("Wczytanie zastąpi bieżący szkic demonstracyjny.").setNegativeButton("Anuluj",null).setPositiveButton("Wczytaj",(d,w)->importFile.run()).show(),false),6);
 }
 private void game(){
  add(root,label(pack.optString("title"),25,theme.text,true),10);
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
  add(root,button("Eksportuj JSON",()->save.save(pack,true),false),5);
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
