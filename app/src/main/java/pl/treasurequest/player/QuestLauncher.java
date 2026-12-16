package pl.treasurequest.player;
import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Native launcher; actions invoke existing modules instead of launching duplicate activities. */
final class QuestLauncher extends ScrollView {
 enum Action { NEW, CONTINUE, STUDIO, TEAM, MAP, ACHIEVEMENTS, THEME, SETTINGS, DEVICE }
 interface Select {void select(Action action);}
 private final Activity host;
 private final QuestTheme theme;
 private final LinearLayout content;
 QuestLauncher(Activity host,QuestTheme theme,String adventure,int stage,boolean hasPack,String team,Select select){
  super(host);this.host=host;this.theme=theme;setFillViewport(true);setBackgroundColor(theme.background);
  content=new LinearLayout(host);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(18),dp(22),dp(18),dp(18));addView(content,new ScrollView.LayoutParams(-1,-2));
  TextView brand=label("TREASURE QUEST OS",13,theme.accent);brand.setLetterSpacing(.15f);content.addView(brand);
  TextView heading=label("Twoja przygoda",30,theme.text);heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);content.addView(heading);
  TextView sub=label("ANDROID · 0.9 ALPHA / "+theme.title.toUpperCase(java.util.Locale.ROOT),12,theme.accent);content.addView(sub);
  LinearLayout card=new LinearLayout(host);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(16),dp(16),dp(16),dp(16));
  GradientDrawable bg=new GradientDrawable();bg.setColor(theme.surface);bg.setCornerRadius(dp(theme.radius));bg.setStroke(dp(1),theme.accent);card.setBackground(bg);
  card.addView(label(hasPack?adventure:"Brak wczytanej przygody",20,theme.text));
  card.addView(label(hasPack?(stage==4?"Skarb zdobyty!":"Klucz "+Math.min(stage,3)+"/3 · "+(stage==3?"FINAŁ":"MISJA "+(stage+1))):"Utwórz grę lub importuj pakiet JSON.",14,theme.gold));
  card.addView(label(team,13,theme.text));
  LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(16),0,dp(12));content.addView(card,cp);
  tileRow(select,new String[]{"▶\nKontynuuj","＋\nNowa gra"},new Action[]{Action.CONTINUE,Action.NEW},new boolean[]{LauncherState.canContinue(hasPack,stage),true});
  tileRow(select,new String[]{"✦\nAdventure Studio","◎\nMultiplayer / QR"},new Action[]{Action.STUDIO,Action.TEAM},new boolean[]{true,true});
  tileRow(select,new String[]{"⌖\nMapy i radar","★\nOsiągnięcia"},new Action[]{Action.MAP,Action.ACHIEVEMENTS},new boolean[]{true,true});
  tileRow(select,new String[]{"◈\nMotywy","⚙\nUstawienia"},new Action[]{Action.THEME,Action.SETTINGS},new boolean[]{true,true});
  tileRow(select,new String[]{"⌁\nESP32-S3 · status"},new Action[]{Action.DEVICE},new boolean[]{true});
  TextView footer=label("Tryb rodzinny · GPS · lokalne dane",12,theme.accent);footer.setGravity(Gravity.CENTER);footer.setPadding(0,dp(12),0,0);content.addView(footer);
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView label(String text,int size,int color){TextView v=new TextView(host);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;}
 private void tileRow(Select select,String[] names,Action[] actions,boolean[] enabled){
  LinearLayout row=new LinearLayout(host);row.setOrientation(LinearLayout.HORIZONTAL);content.addView(row);
  for(int i=0;i<names.length;i++){final Action action=actions[i];Button b=new Button(host);b.setAllCaps(false);b.setText(names[i]);b.setTextSize(15);b.setGravity(Gravity.CENTER);b.setMinHeight(dp(92));b.setPadding(dp(8),dp(12),dp(8),dp(12));b.setEnabled(enabled[i]);ThemeStyle.button(b,theme);b.setOnClickListener(v->select.select(action));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(b,lp);}
 }
}
