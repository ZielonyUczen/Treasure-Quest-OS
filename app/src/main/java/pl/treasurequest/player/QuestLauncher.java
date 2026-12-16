package pl.treasurequest.player;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** P7.1: offline adventure catalogue-inspired launcher; existing actions unchanged. */
final class QuestLauncher extends ScrollView {
 enum Action { NEW, CONTINUE, STUDIO, TEAM, MAP, ACHIEVEMENTS, THEME, SETTINGS, DEVICE, LIBRARY }
 interface Select {void select(Action action);}
 private final Activity host;
 private final QuestTheme theme;
 private final LinearLayout content;
 QuestLauncher(Activity host,QuestTheme theme,String adventure,int stage,boolean hasPack,String team,Select select){
  super(host);this.host=host;this.theme=theme;
  setFillViewport(true);setBackgroundColor(theme.background);setClipToPadding(false);
  content=new LinearLayout(host);content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(dp(18),dp(24),dp(18),dp(24));addView(content,new ScrollView.LayoutParams(-1,-2));
  TextView brand=label("TREASURE QUEST OS",12,theme.accent);brand.setLetterSpacing(.14f);brand.setTypeface(Typeface.DEFAULT,Typeface.BOLD);content.addView(brand);
  TextView heading=label("Twoje przygody",32,theme.text);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(content,heading,8);
  space(content,label("Odkrywaj świat. Rozwiązuj zagadki. Znajdź skarb.",15,theme.text),5);
  LinearLayout hero=new LinearLayout(host);hero.setOrientation(LinearLayout.VERTICAL);
  hero.setBackground(shape(theme.surface,20,0));hero.setClipToOutline(true);
  hero.addView(new Cover(host),new LinearLayout.LayoutParams(-1,dp(150)));
  LinearLayout details=new LinearLayout(host);details.setOrientation(LinearLayout.VERTICAL);details.setPadding(dp(16),dp(14),dp(16),dp(16));hero.addView(details);
  TextView badge=label(hasPack?"TWOJA PRZYGODA":"TRYB OFFLINE",11,theme.accent);badge.setLetterSpacing(.12f);details.addView(badge);
  TextView title=label(hasPack?adventure:"Rozpocznij ekspedycję",23,theme.text);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(details,title,6);
  space(details,label(hasPack?(stage==4?"Skarb zdobyty!":"Klucz "+Math.min(stage,3)+"/3 · "+(stage==3?"FINAŁ":"MISJA "+(stage+1))):"Utwórz przygodę lub wczytaj własny pakiet JSON.",14,theme.gold),5);
  if(hasPack){
   LinearLayout track=new LinearLayout(host);track.setOrientation(LinearLayout.HORIZONTAL);
   for(int i=0;i<4;i++){View segment=new View(host);segment.setBackground(shape(i<stage?theme.accent:theme.background,4,0));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(5),1);p.setMargins(0,0,dp(4),0);track.addView(segment,p);}space(details,track,12);
   if(team!=null&&!team.isEmpty())space(details,label(team,13,theme.text),8);
  }
  boolean resume=LauncherState.canContinue(hasPack,stage);
  Button primary=button(resume?"Kontynuuj przygodę  ›":"Rozpocznij nową grę  ›",resume?Action.CONTINUE:Action.NEW,select);
  ThemeStyle.primary(primary,theme);space(details,primary,16);
  space(content,hero,22);
  section("Graj i odkrywaj");
  row(select,new String[]{"＋","▶"},new String[]{"Nowa gra","Kontynuuj"},new String[]{"Utwórz lub importuj","Wróć do misji"},new Action[]{Action.NEW,Action.CONTINUE},new boolean[]{true,resume});
  row(select,new String[]{"⌖","◎"},new String[]{"Mapy i radar","Multiplayer"},new String[]{"Nawigacja GPS","Drużyny i QR"},new Action[]{Action.MAP,Action.TEAM},new boolean[]{true,true});
  section("Twój świat");
  row(select,new String[]{"▤"},new String[]{"Biblioteka przygód"},new String[]{"Lokalne zapisy i postępy"},new Action[]{Action.LIBRARY},new boolean[]{true});
  row(select,new String[]{"✦","★"},new String[]{"Adventure Studio","Osiągnięcia"},new String[]{"Zaprojektuj przygodę","Twoje postępy"},new Action[]{Action.STUDIO,Action.ACHIEVEMENTS},new boolean[]{true,true});
  section("Dostosuj system");
  row(select,new String[]{"◈","⚙"},new String[]{"Motywy","Ustawienia"},new String[]{"Wybierz styl","Audio i diagnostyka"},new Action[]{Action.THEME,Action.SETTINGS},new boolean[]{true,true});
  row(select,new String[]{"⌁"},new String[]{"ESP32-S3"},new String[]{"Terminal i skrzynia"},new Action[]{Action.DEVICE},new boolean[]{true});
  TextView footer=label("Dane lokalne • GPS • "+theme.title,12,theme.accent);footer.setGravity(Gravity.CENTER);space(content,footer,18);
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView label(String text,int size,int color){TextView v=new TextView(host);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;}
 private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 private void space(LinearLayout parent,View view,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(view,lp);}
 private void section(String title){TextView v=label(title,21,theme.text);v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(content,v,24);}
 private Button button(String text,Action a,Select select){Button b=new Button(host);b.setAllCaps(false);b.setText(text);b.setTextSize(15);b.setMinHeight(dp(52));ThemeStyle.button(b,theme);b.setOnClickListener(v->select.select(a));return b;}
 private void row(Select select,String[] icons,String[] titles,String[] subtitles,Action[] actions,boolean[] enabled){
  LinearLayout row=new LinearLayout(host);row.setOrientation(LinearLayout.HORIZONTAL);space(content,row,9);
  for(int i=0;i<titles.length;i++){
   final Action action=actions[i];LinearLayout tile=new LinearLayout(host);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(12),dp(12),dp(12),dp(12));tile.setMinimumHeight(dp(110));tile.setBackground(shape(theme.surface,16,0));tile.setGravity(Gravity.CENTER_VERTICAL);
   TextView icon=label(icons[i],25,theme.accent);tile.addView(icon);
   TextView title=label(titles[i],16,theme.text);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(tile,title,4);
   space(tile,label(subtitles[i],12,theme.text),3);
   tile.setContentDescription(titles[i]+", "+subtitles[i]);tile.setFocusable(enabled[i]);tile.setClickable(enabled[i]);tile.setEnabled(enabled[i]);tile.setAlpha(enabled[i]?1f:.48f);
   if(enabled[i]){android.util.TypedValue value=new android.util.TypedValue();if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,value,true))tile.setForeground(host.getDrawable(value.resourceId));tile.setOnClickListener(v->select.select(action));}
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i==0?0:dp(5),0,i==titles.length-1?0:dp(5),0);row.addView(tile,lp);
  }
 }
 /** Original, generated-on-device map motif; no remote images or assets. */
 private final class Cover extends View {
  private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  Cover(Activity a){super(a);setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);float w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
   p.setShader(new android.graphics.LinearGradient(0,0,w,h,theme.surface,theme.background,android.graphics.Shader.TileMode.CLAMP));c.drawRect(0,0,w,h,p);p.setShader(null);
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(1));p.setColor(theme.grid);
   for(int i=0;i<8;i++){Path path=new Path();float y=h*(i-1)/6f;path.moveTo(-w*.1f,y);path.cubicTo(w*.25f,y-h*.4f,w*.6f,y+h*.42f,w*1.1f,y-h*.15f);c.drawPath(path,p);}
   float x=w*.69f,y=h*.51f,r=h*.31f;p.setColor(theme.gold);p.setStrokeWidth(dp(2));c.drawCircle(x,y,r,p);c.drawCircle(x,y,r*.78f,p);
   p.setColor(theme.accent);p.setStrokeWidth(dp(2));p.setPathEffect(new android.graphics.DashPathEffect(new float[]{dp(5),dp(5)},0));Path trail=new Path();trail.moveTo(w*.07f,h*.75f);trail.lineTo(w*.23f,h*.38f);trail.lineTo(w*.38f,h*.65f);trail.lineTo(w*.48f,h*.28f);c.drawPath(trail,p);p.setPathEffect(null);
   p.setStyle(Paint.Style.FILL);p.setColor(theme.gold);Path arrow=new Path();arrow.moveTo(x,y-r*.72f);arrow.lineTo(x-r*.27f,y+r*.36f);arrow.lineTo(x,y+r*.12f);arrow.lineTo(x+r*.27f,y+r*.36f);arrow.close();c.drawPath(arrow,p);
   p.setColor(theme.text);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(12));p.setTypeface(Typeface.DEFAULT_BOLD);c.drawText("N",x,y-r-dp(5),p);p.setTypeface(Typeface.DEFAULT);p.setTextAlign(Paint.Align.LEFT);
  }
 }
}
