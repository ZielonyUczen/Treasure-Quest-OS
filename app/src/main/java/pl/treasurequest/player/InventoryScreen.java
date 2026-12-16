package pl.treasurequest.player;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.view.Gravity;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;

/** Inventory derived from completed mission stages, not editable local counters. */
final class InventoryScreen extends Dialog {
 private final Activity host;
 private final QuestTheme theme;
 private final JSONObject pack;
 private final int stage;

 InventoryScreen(Activity a,QuestTheme t,JSONObject p,int s){
  super(a,android.R.style.Theme_Material_NoActionBar);
  host=a;theme=t;pack=p;stage=s;
 }

 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}

 private TextView text(String s,int size,int color){
  TextView v=new TextView(host);
  v.setText(s);
  v.setTextSize(size);
  v.setTextColor(color);
  return v;
 }

 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(host);
  scroll.setBackgroundColor(theme.background);
  LinearLayout root=new LinearLayout(host);
  root.setOrientation(LinearLayout.VERTICAL);
  root.setPadding(dp(18),dp(20),dp(18),dp(20));
  scroll.addView(root);

  boolean valid=InventoryState.valid(pack,stage);
  InventoryState.Entry[] entries=InventoryState.entries(pack,stage);

  TextView title=text("Plecak odkrywcy",30,theme.gold);
  title.setTypeface(android.graphics.Typeface.MONOSPACE,android.graphics.Typeface.BOLD);
  root.addView(title);
  root.addView(text(valid?GameHudState.keysLabel(stage):"Postęp niedostępny",16,theme.accent));

  for(int i=0;i<InventoryState.FRAGMENTS;i++){
   boolean earned=entries[i].earned;
   LinearLayout card=new LinearLayout(host);
   card.setOrientation(LinearLayout.HORIZONTAL);
   card.setGravity(Gravity.CENTER_VERTICAL);
   card.setPadding(dp(12),dp(12),dp(12),dp(12));
   card.setBackground(ThemeStyle.panel(host,theme));
   card.addView(new PixelSpriteView(host,earned?PixelIcons.Icon.KEY:PixelIcons.Icon.LOCK,earned?theme.gold:theme.text),new LinearLayout.LayoutParams(dp(54),dp(54)));
   LinearLayout detail=new LinearLayout(host);
   detail.setOrientation(LinearLayout.VERTICAL);
   detail.setPadding(dp(12),0,0,0);
   card.addView(detail,new LinearLayout.LayoutParams(0,-2,1));
   detail.addView(text(GameHudState.fragmentLabel(i),19,earned?theme.gold:theme.text));
   String note=earned?(entries[i].clue.isEmpty()?"Zdobyty":"Znaleziono: "+entries[i].clue):"Jeszcze nieodkryty";
   detail.addView(text(note,14,theme.text));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
   lp.topMargin=dp(12);
   root.addView(card,lp);
  }

  LinearLayout reward=new LinearLayout(host);
  reward.setGravity(Gravity.CENTER_VERTICAL);
  reward.setPadding(dp(12),dp(12),dp(12),dp(12));
  reward.setBackground(ThemeStyle.panel(host,theme));
  boolean complete=InventoryState.complete(pack,stage);
  reward.addView(new PixelSpriteView(host,PixelIcons.Icon.CHEST,complete?theme.gold:theme.text),new LinearLayout.LayoutParams(dp(48),dp(48)));
  TextView message=text(InventoryState.message(pack,stage),16,theme.text);
  message.setPadding(dp(12),0,0,0);
  reward.addView(message,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams rewardLp=new LinearLayout.LayoutParams(-1,-2);
  rewardLp.topMargin=dp(12);
  rewardLp.bottomMargin=dp(12);
  root.addView(reward,rewardLp);

  root.addView(text("Stan wyliczony z silnika. Wirtualna skrzynia nie otwiera fizycznej skrzyni.",12,theme.accent));

  Button close=new Button(host);
  close.setText("Wróć do wyprawy");
  close.setAllCaps(false);
  close.setMinHeight(dp(48));
  ThemeStyle.primary(close,theme);
  close.setOnClickListener(v->dismiss());
  root.addView(close,new LinearLayout.LayoutParams(-1,dp(52)));
  setContentView(scroll);
 }

 @Override protected void onStart(){super.onStart();if(getWindow()!=null)getWindow().setLayout(-1,-1);}
}