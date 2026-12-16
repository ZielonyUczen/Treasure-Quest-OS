package pl.treasurequest.player;

import android.content.Context;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONObject;

/** Persistent game HUD: read-only phase strip plus a bounded mission sheet.
 *  Every value comes from GameHudState projections of AdventureEngine; the HUD
 *  never authorizes a mission, a scan or a chest unlock. */
final class GameHud extends LinearLayout {
 private final LinearLayout header;
 private final TextView phaseLabel;
 private final TextView progressLabel;
 private final TextView questLabel;
 private final TextView gpsLabel;
 private final Sheet sheet;
 private final LinearLayout body;
 private String quest="";
 private String gps="";

 GameHud(Context c){this(c,QuestTheme.EXPLORER);}

 GameHud(Context c,QuestTheme t){
  super(c);
  setOrientation(VERTICAL);
  setBackgroundColor(t.background);
  header=new LinearLayout(c);
  header.setOrientation(LinearLayout.HORIZONTAL);
  header.setGravity(Gravity.CENTER_VERTICAL);
  header.setPadding(dp(2),dp(2),dp(2),dp(2));
  phaseLabel=text(GameHudState.heading(GameHudState.Phase.EMPTY),14,t.accent);
  phaseLabel.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
  phaseLabel.setLetterSpacing(.1f);
  phaseLabel.setMaxLines(1);
  phaseLabel.setEllipsize(TextUtils.TruncateAt.END);
  progressLabel=text(GameHudState.keysLabel(0),14,t.gold);
  progressLabel.setGravity(Gravity.END);
  header.addView(phaseLabel,new LinearLayout.LayoutParams(0,-2,1));
  header.addView(progressLabel,new LinearLayout.LayoutParams(-2,-2));
  addView(header,new LinearLayout.LayoutParams(-1,-2));

  sheet=new Sheet(c);
  sheet.setFillViewport(false);
  sheet.setClipToPadding(false);
  body=new LinearLayout(c);
  body.setOrientation(LinearLayout.VERTICAL);
  questLabel=text("",18,t.text);
  questLabel.setPadding(0,dp(4),0,0);
  body.addView(questLabel,new LinearLayout.LayoutParams(-1,-2));
  gpsLabel=text("",12,t.accent);
  gpsLabel.setPadding(0,dp(2),0,0);
  body.addView(gpsLabel,new LinearLayout.LayoutParams(-1,-2));
  sheet.addView(body,new ScrollView.LayoutParams(-1,-2));
  addView(sheet,new LinearLayout.LayoutParams(-1,-2));
  header.setVisibility(View.VISIBLE);
  sheet.setVisibility(View.VISIBLE);
 }

 /** Builds the scrollable body used by the organizer tools; idempotent. */
 LinearLayout makeSheet(){
  if(sheet.getParent()==null)addView(sheet,new LinearLayout.LayoutParams(-1,-2));
  sheet.setVisibility(View.VISIBLE);
  return body;
 }

 /** Projects engine + pack + mission type once; no local counters or GPS bypass. */
 void tick(AdventureEngine engine,JSONObject pack,String missionType,long now){
  GameHudState.Phase phase=GameHudState.project(pack!=null,engine,missionType,now);
  int stage=engine==null?0:engine.stage();
  phaseLabel.setText(GameHudState.heading(phase));
  progressLabel.setText(GameHudState.keysLabel(stage));
  questLabel.setText(quest);
  gpsLabel.setText(gps);
 }

 void setQuest(String value){quest=value==null?"" :value;questLabel.setText(quest);}

 void setGps(String value){gps=value==null?"" :value;gpsLabel.setText(gps);}

 void applyTheme(QuestTheme t){
  setBackgroundColor(t.background);
  phaseLabel.setTextColor(t.accent);
  progressLabel.setTextColor(t.gold);
  questLabel.setTextColor(t.text);
  gpsLabel.setTextColor(t.accent);
 }

 void revealMission(){if(sheet.getParent()!=null)sheet.smoothScrollTo(0,0);}

 @Override protected void onMeasure(int w,int h){
  if(sheet!=null){int height=View.MeasureSpec.getSize(h);sheet.limit=height>0?(int)(height*.48f):Integer.MAX_VALUE;}
  super.onMeasure(w,h);
 }

 private TextView text(String s,int size,int color){
  TextView v=new TextView(getContext());
  v.setText(s);
  v.setTextSize(size);
  v.setTextColor(color);
  return v;
 }

 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}

 private static final class Sheet extends ScrollView {
  int limit=Integer.MAX_VALUE;
  Sheet(Context c){super(c);}
  @Override protected void onMeasure(int w,int h){
   int cap=View.MeasureSpec.getMode(h)==View.MeasureSpec.UNSPECIFIED?limit:Math.min(limit,View.MeasureSpec.getSize(h));
   super.onMeasure(w,cap==Integer.MAX_VALUE?h:View.MeasureSpec.makeMeasureSpec(Math.max(0,cap),View.MeasureSpec.AT_MOST));
  }
 }
}