package pl.treasurequest.player;
import android.app.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.*;

/** Inventory is derived from completed mission stages, not editable local counters. */
final class InventoryScreen extends Dialog {
 private final Activity host;private final QuestTheme theme;private final JSONObject pack;private final int stage;
 InventoryScreen(Activity a,QuestTheme t,JSONObject p,int s){super(a,android.R.style.Theme_Material_NoActionBar);host=a;theme=t;pack=p;stage=s;}
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size,int color){TextView v=new TextView(host);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(host);scroll.setBackgroundColor(theme.background);
  LinearLayout root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(18),dp(20),dp(18),dp(20));scroll.addView(root);
  TextView title=text("Plecak odkrywcy",30,theme.gold);title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);root.addView(title);
  int earnedKeys=GameHudState.earnedKeys(pack!=null,stage);
  root.addView(text(earnedKeys+"/3 fragmenty klucza",16,theme.accent));
  JSONArray missions=pack==null?null:pack.optJSONArray("missions");
  for(int i=0;i<3;i++){
   boolean earned=i<earnedKeys;LinearLayout card=new LinearLayout(host);card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(12),dp(12),dp(12),dp(12));card.setBackground(ThemeStyle.panel(host,theme));
   card.addView(new PixelSpriteView(host,earned?PixelIcons.Icon.KEY:PixelIcons.Icon.LOCK,earned?theme.gold:theme.text),new LinearLayout.LayoutParams(dp(54),dp(54)));
   LinearLayout detail=new LinearLayout(host);detail.setOrientation(LinearLayout.VERTICAL);detail.setPadding(dp(12),0,0,0);card.addView(detail,new LinearLayout.LayoutParams(0,-2,1));
   detail.addView(text("Fragment "+(i+1),19,earned?theme.gold:theme.text));
   JSONObject m=missions==null?null:missions.optJSONObject(i);
   String note=earned?"Zdobyty":"Jeszcze nieodkryty";
   if(earned&&m!=null&&CameraMissionRules.ITEM.equals(CameraMissions.type(m)))note="Znaleziono: "+m.optString("camera_clue");
   detail.addView(text(note,14,theme.text));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(12);root.addView(card,lp);
  }
  LinearLayout reward=new LinearLayout(host);reward.setGravity(Gravity.CENTER_VERTICAL);reward.setPadding(dp(12),dp(12),dp(12),dp(12));reward.setBackground(ThemeStyle.panel(host,theme));
  boolean complete=pack!=null&&stage==4;
  reward.addView(new PixelSpriteView(host,PixelIcons.Icon.CHEST,complete?theme.gold:theme.text),new LinearLayout.LayoutParams(dp(48),dp(48)));
  TextView message=text(pack==null?"Wybierz przygodę, aby zdobywać skarby.":complete?"Wirtualny skarb zdobyty!":stage==3?"Wszystkie klucze zebrane. Odszukaj skrzynię.":"Zdobądź wszystkie fragmenty, aby dotrzeć do finału.",16,theme.text);
  message.setPadding(dp(12),0,0,0);reward.addView(message,new LinearLayout.LayoutParams(0,-2,1));
  LinearLayout.LayoutParams rewardLp=new LinearLayout.LayoutParams(-1,-2);rewardLp.topMargin=dp(12);rewardLp.bottomMargin=dp(12);root.addView(reward,rewardLp);
  Button close=new Button(host);close.setText("Wróć do wyprawy");close.setAllCaps(false);ThemeStyle.primary(close,theme);close.setOnClickListener(v->dismiss());root.addView(close,new LinearLayout.LayoutParams(-1,dp(52)));setContentView(scroll);
 }
 @Override protected void onStart(){super.onStart();if(getWindow()!=null)getWindow().setLayout(-1,-1);}
}
