package pl.treasurequest.player;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.graphics.*;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Vector rewards: key, opening chest, celebratory particles; no remote assets. */
final class RewardScreen extends Dialog {
 private final Activity host;
 private final QuestEvents.Event event;
 private final int stage;
 private final boolean animate;
 private RewardView graphic;
 RewardScreen(Activity host,QuestEvents.Event event,int stage,boolean animate){super(host,android.R.style.Theme_Material_NoActionBar);this.host=host;this.event=event;this.stage=stage;this.animate=animate;}
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);requestWindowFeature(Window.FEATURE_NO_TITLE);
  LinearLayout root=new LinearLayout(host);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(0xff102229);int pad=Math.round(20*host.getResources().getDisplayMetrics().density);root.setPadding(pad,pad,pad,pad);
  TextView title=new TextView(host);title.setText(QuestEvents.title(event,stage));title.setTextSize(26);title.setTextColor(0xffffd477);title.setGravity(android.view.Gravity.CENTER);root.addView(title);
  graphic=new RewardView(host,event,stage);graphic.setContentDescription(QuestEvents.title(event,stage));root.addView(graphic,new LinearLayout.LayoutParams(-1,0,1));
  TextView note=new TextView(host);note.setText(event==QuestEvents.Event.FINAL?"Ukończono przygodę · 3/3 klucze":stage==3?"Wszystkie klucze! Odszukaj skrzynię.":"Kolejna misja czeka.");note.setTextColor(Color.WHITE);note.setGravity(android.view.Gravity.CENTER);note.setTextSize(18);root.addView(note);
  Button next=new Button(host);next.setText(event==QuestEvents.Event.FINAL?"Zakończ":"Kontynuuj");next.setOnClickListener(v->dismiss());root.addView(next);setContentView(root);
 }
 @Override protected void onStart(){super.onStart();Window w=getWindow();if(w!=null)w.setLayout(WindowManager.LayoutParams.MATCH_PARENT,WindowManager.LayoutParams.MATCH_PARENT);graphic.play(animate);}
 @Override protected void onStop(){if(graphic!=null)graphic.stop();super.onStop();}
 private static final class RewardView extends View{
  final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final QuestEvents.Event event;final int stage;float progress=1;ValueAnimator animator;
  RewardView(Activity a,QuestEvents.Event e,int s){super(a);event=e;stage=s;}
  void play(boolean enabled){stop();progress=1;if(enabled&&ValueAnimator.areAnimatorsEnabled()){progress=0;animator=ValueAnimator.ofFloat(0,1);animator.setDuration(event==QuestEvents.Event.FINAL?2200:1100);animator.setInterpolator(new DecelerateInterpolator());animator.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});animator.start();}invalidate();}
  void stop(){if(animator!=null){animator.cancel();animator=null;}}
  void fill(int color){p.setColor(color);p.setStyle(Paint.Style.FILL);}
  void key(Canvas c,float x,float y,float s,int color){
   c.save();c.translate(x,y);c.scale(s,s);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(12);c.drawCircle(-35,0,20,p);p.setStyle(Paint.Style.FILL);c.drawRoundRect(-16,-6,52,6,5,5,p);c.drawRect(25,4,36,22,p);c.drawRect(43,4,52,16,p);c.restore();
  }
  @Override protected void onDraw(Canvas c){
   super.onDraw(c);float size=Math.min(getWidth(),getHeight()),cx=getWidth()/2f,cy=getHeight()/2f;if(size<=0)return;
   c.save();c.translate(cx,cy);c.scale(size/320f,size/320f);
   float t=progress;
   if(event==QuestEvents.Event.FINAL){
    fill(0xff8a4c24);c.drawRoundRect(-94,-12,94,83,12,12,p);
    fill(0xffffcb60);c.drawRect(-94,20,94,30,p);c.drawRoundRect(-10,22,10,47,3,3,p);
    c.save();c.translate(0,-12);c.scale(1,1-.75f*t);c.translate(0,-42*t);fill(0xffb87531);c.drawRoundRect(-94,-52,94,0,12,12,p);fill(0xffffcb60);c.drawRect(-94,-8,94,0,p);c.restore();
    for(int i=0;i<18;i++){double a=i*2*Math.PI/18;float r=35+95*t;fill(i%2==0?0xffffce62:0xff9eead6);c.drawCircle((float)Math.cos(a)*r,-32+(float)Math.sin(a)*r,3+(i%3),p);}
    key(c,0,-70-25*t,.8f,0xffffd474);
   }else{
    c.save();c.scale(.65f+.35f*t,.65f+.35f*t);c.rotate(-24*(1-t));key(c,0,-18,1.6f,0xffffd474);c.restore();
    for(int i=0;i<3;i++){fill(i<stage?0xffffd474:0xff42565e);c.drawCircle((i-1)*50,90,13,p);}
   }
   c.restore();
  }
 }
}
