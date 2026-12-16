package pl.treasurequest.player;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.*;
import org.json.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Explicit local snapshots; never silently evicts a saved adventure. */
final class AdventureLibrary extends Dialog {
 interface Open {void restore(String raw,int stage) throws Exception;}
 private final Activity host;private final QuestTheme theme;private final JSONObject current;
 private final int stage;private final Open open;private final SharedPreferences storage;
 private LinearLayout list;private TextView note;private Button save;private JSONArray entries;
 AdventureLibrary(Activity host,QuestTheme theme,JSONObject current,int stage,Open open){
  super(host,android.R.style.Theme_Material_NoActionBar);this.host=host;this.theme=theme;this.current=current;this.stage=stage;this.open=open;
  storage=host.getSharedPreferences("quest-library-v1",0);
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private int bytes(String s){return s.getBytes(StandardCharsets.UTF_8).length;}
 private TextView text(String s,int size,int color){TextView t=new TextView(host);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private Button button(String title,View.OnClickListener action,boolean primary){Button b=new Button(host);b.setAllCaps(false);b.setText(title);b.setMinHeight(dp(48));b.setOnClickListener(action);if(primary)ThemeStyle.primary(b,theme);else ThemeStyle.button(b,theme);return b;}
 private void add(LinearLayout root,View v,int gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);root.addView(v,lp);}
 @Override protected void onCreate(Bundle state){
  super.onCreate(state);requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(host);scroll.setFillViewport(true);scroll.setBackgroundColor(theme.background);
  LinearLayout root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(16),dp(16),dp(16));scroll.addView(root);
  add(root,button("‹ Menu główne",v->dismiss(),false),0);
  TextView title=text("Biblioteka przygód",28,theme.text);title.setTypeface(Typeface.DEFAULT_BOLD);add(root,title,16);
  add(root,text("Zapisuj kopie gry i postęp. Zapis nie aktualizuje się automatycznie.",15,theme.text),6);
  save=button("Zapisz bieżącą przygodę",v->saveCurrent(),true);add(root,save,12);
  note=text("",14,theme.gold);add(root,note,8);list=new LinearLayout(host);list.setOrientation(LinearLayout.VERTICAL);add(root,list,8);
  setContentView(scroll);
  try{
   String raw=storage.getString("entries","[]");entries=new JSONArray(raw);
   if(!LibraryRules.fits(entries.length(),bytes(raw)))throw new JSONException("limit");
   for(int i=0;i<entries.length();i++){JSONObject e=entries.getJSONObject(i);e.getString("id");if(!LibraryRules.stage(e.getInt("stage"))||!LibraryRules.packFits(bytes(e.getJSONObject("pack").toString())))throw new JSONException("entry");}
   render();
  }catch(Exception e){entries=null;save.setEnabled(false);note.setText("Nie można odczytać biblioteki. Nie nadpisano danych.");}
 }
 @Override protected void onStart(){super.onStart();if(getWindow()!=null)getWindow().setLayout(-1,-1);}
 private void message(String s){Toast.makeText(host,s,Toast.LENGTH_LONG).show();}
 private boolean persist(JSONArray next){
  String raw=next.toString();
  if(!LibraryRules.fits(next.length(),bytes(raw))){message("Limit biblioteki: 12 przygód / 4 MB. Usuń wybrany zapis.");return false;}
  if(!storage.edit().putString("entries",raw).commit()){message("Nie udało się zapisać biblioteki.");return false;}
  entries=next;render();return true;
 }
 private void saveCurrent(){
  if(current==null||entries==null)return;
  try{
   String raw=current.toString();if(!LibraryRules.packFits(bytes(raw))||!LibraryRules.stage(stage)){message("Pakiet przekracza limit lub postęp jest nieprawidłowy.");return;}
   JSONArray next=new JSONArray(entries.toString());
   JSONObject record=new JSONObject().put("id",UUID.randomUUID().toString()).put("pack",new JSONObject(raw)).put("stage",stage);
   // Exact same serialized package updates its existing snapshot, not a same-title unrelated game.
   int match=-1;for(int i=0;i<next.length();i++)if(next.getJSONObject(i).getJSONObject("pack").toString().equals(raw)){match=i;break;}
   if(match>=0){final int at=match;record.put("id",next.getJSONObject(at).getString("id"));
    new AlertDialog.Builder(host).setTitle("Aktualizować zapis?").setMessage("Zastąpisz zapisany postęp bieżącym.").setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(d,w)->{try{next.put(at,record);persist(next);}catch(JSONException e){message("Błąd zapisu.");}}).show();
   }else{next.put(record);persist(next);}
  }catch(Exception e){message("Błąd zapisu.");}
 }
 private void render(){
  list.removeAllViews();save.setEnabled(current!=null);
  note.setText(entries.length()+"/"+LibraryRules.MAX_ENTRIES+" zapisów · "+(entries.length()==0?"Biblioteka jest pusta.":"Dane pozostają na tym urządzeniu."));
  for(int i=0;i<entries.length();i++){
   final JSONObject e=entries.optJSONObject(i);if(e==null)continue;JSONObject pack=e.optJSONObject("pack");if(pack==null)continue;
   final String id=e.optString("id");final int saved=e.optInt("stage",-1);final String raw=pack.toString();
   QuestTheme palette=QuestTheme.parse(pack.optString("theme"));
   LinearLayout card=new LinearLayout(host);card.setOrientation(LinearLayout.VERTICAL);card.setBackground(ThemeStyle.panel(host,palette));card.setPadding(dp(12),dp(12),dp(12),dp(12));
   card.addView(new Cover(host,palette),new LinearLayout.LayoutParams(-1,dp(88)));
   TextView title=text(pack.optString("title","Treasure Quest"),21,palette.text);title.setTypeface(Typeface.DEFAULT_BOLD);add(card,title,8);
   add(card,text(palette.title+" · "+pack.optString("difficulty","—")+" · "+(saved==4?"Ukończona":"Klucze "+Math.min(saved,3)+"/3"),14,palette.gold),5);
   LinearLayout row=new LinearLayout(host);Button launch=button("Otwórz zapis",v->new AlertDialog.Builder(host).setTitle("Otworzyć przygodę?").setMessage("Zastąpi aktywną grę zapisanym postępem. Niezapisane zmiany aktywnej gry zostaną utracone.").setNegativeButton("Anuluj",null).setPositiveButton("Otwórz",(d,w)->{try{open.restore(raw,saved);dismiss();}catch(Exception ex){message("Nie można otworzyć zapisu.");}}).show(),true);
   Button remove=button("Usuń zapis",v->new AlertDialog.Builder(host).setTitle("Usunąć zapis z biblioteki?").setMessage("Aktywna gra nie zostanie usunięta.").setNegativeButton("Anuluj",null).setPositiveButton("Usuń",(d,w)->{try{JSONArray next=new JSONArray();for(int j=0;j<entries.length();j++){JSONObject item=entries.getJSONObject(j);if(!id.equals(item.getString("id")))next.put(item);}persist(next);}catch(Exception ex){message("Błąd usuwania.");}}).show(),false);
   row.addView(launch,new LinearLayout.LayoutParams(0,-2,1));row.addView(remove,new LinearLayout.LayoutParams(0,-2,1));add(card,row,10);add(list,card,12);
  }
 }
 private static final class Cover extends View{
  private final QuestTheme t;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Cover(Activity a,QuestTheme t){super(a);this.t=t;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(Canvas c){float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
   p.setStyle(Paint.Style.FILL);p.setShader(new LinearGradient(0,0,w,h,t.background,t.surface,Shader.TileMode.CLAMP));c.drawRoundRect(0,0,w,h,12,12,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(t.grid);
   for(int i=0;i<6;i++){Path line=new Path();float y=h*i/5;line.moveTo(0,y);line.cubicTo(w*.25f,y-h*.55f,w*.55f,y+h*.55f,w,y);c.drawPath(line,p);}
   float x=w*.76f,y=h*.5f,r=h*.32f;p.setColor(t.gold);c.drawCircle(x,y,r,p);c.drawCircle(x,y,r*.75f,p);
   p.setStyle(Paint.Style.FILL);Path arrow=new Path();arrow.moveTo(x,y-r*.65f);arrow.lineTo(x-r*.27f,y+r*.45f);arrow.lineTo(x,y+r*.18f);arrow.lineTo(x+r*.27f,y+r*.45f);arrow.close();c.drawPath(arrow,p);
   p.setTextSize(h*.23f);p.setTypeface(Typeface.DEFAULT_BOLD);p.setColor(t.accent);c.drawText(t.title.toUpperCase(java.util.Locale.ROOT),w*.06f,h*.58f,p);
  }
 }
}
