package pl.treasurequest.player;

import android.app.Activity;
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
 enum Action { NEW, CONTINUE, STUDIO, TEAM, MAP, ACHIEVEMENTS, THEME, SETTINGS, DEVICE, LIBRARY, DEMO }
 interface Select {void select(Action action);}
 private final Activity host;
 private final QuestTheme theme;
 private final LinearLayout content;
 private LinearLayout menu;
 private final boolean wide;
 QuestLauncher(Activity host,QuestTheme theme,String adventure,int stage,boolean hasPack,String team,Select select){
  super(host);this.host=host;this.theme=theme;
  wide=host.getResources().getConfiguration().screenWidthDp>=720 && host.getResources().getConfiguration().screenHeightDp>=360;
  setFillViewport(true);setBackgroundColor(ExpeditionArt.NIGHT);setClipToPadding(false);
  content=new LinearLayout(host);content.setOrientation(LinearLayout.VERTICAL);
  content.setPadding(dp(18),dp(24),dp(18),dp(24));addView(content,new ScrollView.LayoutParams(-1,-2));
  LinearLayout brandRow=new LinearLayout(host);brandRow.setOrientation(LinearLayout.HORIZONTAL);brandRow.setGravity(Gravity.CENTER_VERTICAL);
    brandRow.addView(new PixelSpriteView(host,PixelIcons.Icon.CHEST,theme.gold),new LinearLayout.LayoutParams(dp(30),dp(30)));
    TextView brand=label("TREASURE QUEST   /   3D",13,ExpeditionArt.GOLD);brand.setLetterSpacing(.08f);brand.setTypeface(Typeface.SERIF,Typeface.BOLD);
    LinearLayout.LayoutParams brandParams=new LinearLayout.LayoutParams(-2,-2);brandParams.leftMargin=dp(10);brandRow.addView(brand,brandParams);
    content.addView(brandRow,new LinearLayout.LayoutParams(-1,-2));
    TextView heading=label("Twoje przygody",Typography.HEADING_SP,theme.text);heading.setTypeface(Typeface.SERIF,Typeface.BOLD);space(content,heading,8);
  space(content,label("Odkrywaj świat. Rozwiązuj zagadki. Znajdź skarb.",15,theme.text),5);
  LinearLayout hero=new LinearLayout(host);hero.setOrientation(LinearLayout.VERTICAL);
  hero.setBackground(ExpeditionArt.frame(0xff20282e,ExpeditionArt.GOLD));hero.setClipToOutline(true);
  hero.addView(new ExpeditionArt(host,hasPack?stage:-1,null),new LinearLayout.LayoutParams(-1,-2));
  LinearLayout details=new LinearLayout(host);details.setOrientation(LinearLayout.VERTICAL);details.setPadding(dp(16),dp(14),dp(16),dp(16));hero.addView(details);
  TextView badge=label(hasPack?"TWOJA PRZYGODA":"TRYB OFFLINE",11,ExpeditionArt.GOLD);badge.setLetterSpacing(.12f);details.addView(badge);
  TextView title=label(hasPack?adventure:"Rozpocznij ekspedycję",23,theme.text);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(details,title,6);
  space(details,label(hasPack?(stage==4?"Skarb zdobyty!":"Klucz "+Math.min(stage,3)+"/3 · "+(stage==3?"FINAŁ":"MISJA "+(stage+1))):"Utwórz przygodę lub wczytaj własny pakiet JSON.",14,theme.gold),5);
  if(hasPack){
   LinearLayout track=new LinearLayout(host);track.setOrientation(LinearLayout.HORIZONTAL);
   for(int i=0;i<4;i++){View segment=new View(host);segment.setBackground(shape(i<stage?ExpeditionArt.GOLD:theme.background,4,0));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(5),1);p.setMargins(0,0,dp(4),0);track.addView(segment,p);}space(details,track,12);
   if(team!=null&&!team.isEmpty())space(details,label(team,13,theme.text),8);
  }
  boolean resume=LauncherState.canContinue(hasPack,stage);
  Button enter=new Button(host);
  enter.setText("Graj w 3D · Zaginione Królestwo");
  enter.setAllCaps(false);enter.setMinHeight(dp(52));
  ExpeditionArt.action(enter,true);
  enter.setOnClickListener(v->host.startActivity(new android.content.Intent(host,KingdomActivity.class)));
  space(details,enter,12);
  Button primary=button(resume?"Kontynuuj przygodę  ›":"Rozpocznij nową grę  ›",resume?Action.CONTINUE:Action.NEW,select);
  ExpeditionArt.action(primary,false);space(details,primary,8);
  if(wide){
   LinearLayout columns=new LinearLayout(host);columns.setOrientation(LinearLayout.HORIZONTAL);
   columns.setGravity(Gravity.TOP);space(content,columns,22);
   LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-2,2);left.rightMargin=dp(20);
   columns.addView(hero,left);
   menu=new LinearLayout(host);menu.setOrientation(LinearLayout.VERTICAL);
   columns.addView(menu,new LinearLayout.LayoutParams(0,-2,3));
  }else{space(content,hero,22);menu=content;}
  section("Graj i odkrywaj");
  row(select,new String[]{"▶","✦"},new String[]{"Przygoda testowa","Własny JSON"},new String[]{"Bez GPS · zagraj od razu","Kreator przygód offline"},new Action[]{Action.DEMO,Action.STUDIO},new boolean[]{true,true});
  row(select,new String[]{"＋","▶"},new String[]{"Nowa gra","Kontynuuj"},new String[]{"Utwórz lub importuj","Wróć do misji"},new Action[]{Action.NEW,Action.CONTINUE},new boolean[]{true,resume});
  row(select,new String[]{"⌖","◎"},new String[]{"Mapy i radar","Multiplayer"},new String[]{"Nawigacja GPS","Drużyny i QR"},new Action[]{Action.MAP,Action.TEAM},new boolean[]{true,true});
  section("Twój świat");
  row(select,new String[]{"▤"},new String[]{"Biblioteka przygód"},new String[]{"Lokalne zapisy i postępy"},new Action[]{Action.LIBRARY},new boolean[]{true});
  row(select,new String[]{"✦","★"},new String[]{"Adventure Studio","Osiągnięcia"},new String[]{"Zaprojektuj przygodę","Twoje postępy"},new Action[]{Action.STUDIO,Action.ACHIEVEMENTS},new boolean[]{true,true});
  section("Dostosuj system");
  row(select,new String[]{"◈","⚙"},new String[]{"Motywy","Ustawienia"},new String[]{"Wybierz styl","Audio i diagnostyka"},new Action[]{Action.THEME,Action.SETTINGS},new boolean[]{true,true});
  row(select,new String[]{"⌁"},new String[]{"ESP32-S3"},new String[]{"Terminal i skrzynia"},new Action[]{Action.DEVICE},new boolean[]{true});
  TextView footer=label("Dane lokalne • GPS • "+theme.title,12,ExpeditionArt.GOLD);footer.setGravity(Gravity.CENTER);space(content,footer,18);
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView label(String text,int size,int color){TextView v=new TextView(host);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setTypeface(ThemeStyle.body(host));return v;}
 private GradientDrawable shape(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(0);d.setStroke(dp(2),stroke==0?theme.grid:stroke);return d;}
 private void space(LinearLayout parent,View view,int top){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(top);parent.addView(view,lp);}
 private void section(String title){TextView v=label(title,Typography.SECTION_SP,theme.text);v.setTypeface(Typeface.SERIF,Typeface.BOLD);space(menu,v,24);}
 private Button button(String text,Action a,Select select){Button b=new Button(host);b.setAllCaps(false);b.setText(text);b.setTextSize(15);b.setMinHeight(dp(52));ThemeStyle.button(b,theme);b.setOnClickListener(v->select.select(a));return b;}
 private static PixelIcons.Icon sprite(Action action){
  switch(action){
   case NEW:return PixelIcons.Icon.PLUS;
   case CONTINUE:case DEMO:return PixelIcons.Icon.PLAY;
   case STUDIO:return PixelIcons.Icon.QUILL;
   case TEAM:return PixelIcons.Icon.TEAM;
   case MAP:return PixelIcons.Icon.COMPASS;
   case ACHIEVEMENTS:return PixelIcons.Icon.STAR;
   case THEME:return PixelIcons.Icon.THEME;
   case SETTINGS:return PixelIcons.Icon.GEAR;
   case DEVICE:return PixelIcons.Icon.CHIP;
   case LIBRARY:return PixelIcons.Icon.BOOK;
   default:throw new AssertionError(action);
  }
 }
 private void row(Select select,String[] icons,String[] titles,String[] subtitles,Action[] actions,boolean[] enabled){
  LinearLayout row=new LinearLayout(host);row.setOrientation(LinearLayout.HORIZONTAL);space(menu,row,9);
  for(int i=0;i<titles.length;i++){
   final Action action=actions[i];LinearLayout tile=new LinearLayout(host);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(12),dp(12),dp(12),dp(12));tile.setMinimumHeight(dp(110));tile.setBackground(ExpeditionArt.frame(0xff20282e,0xff6b583c));tile.setGravity(Gravity.CENTER_VERTICAL);
   tile.addView(new PixelSpriteView(host,sprite(action),ExpeditionArt.GOLD),new LinearLayout.LayoutParams(dp(32),dp(32)));
   TextView title=label(titles[i],16,theme.text);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);space(tile,title,4);
   space(tile,label(subtitles[i],12,theme.text),3);
   tile.setContentDescription(titles[i]+", "+subtitles[i]);tile.setFocusable(enabled[i]);tile.setClickable(enabled[i]);tile.setEnabled(enabled[i]);tile.setAlpha(enabled[i]?1f:.48f);
   if(enabled[i]){android.util.TypedValue value=new android.util.TypedValue();if(host.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,value,true))tile.setForeground(host.getDrawable(value.resourceId));tile.setOnClickListener(v->select.select(action));}
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i==0?0:dp(5),0,i==titles.length-1?0:dp(5),0);row.addView(tile,lp);
  }
 }
}
