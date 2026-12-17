package pl.treasurequest.player;

import android.app.*;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import static pl.treasurequest.player.ExpeditionArt.*;

/** Read-only key collection and expedition journal. */
final class InventoryScreen extends Dialog {
 private static final String[] NAMES={"Szmaragdowy klucz","Szafirowy klucz","Rubinowy klucz","Skrzynia skarbów"};
 private final Activity host;
 private final QuestTheme theme;
 private final JSONObject pack;
 private final int stage;
 private final InventoryState.Entry[] entries;
 private final ExpeditionArt[] slots=new ExpeditionArt[4];
 private ExpeditionArt preview;
 private TextView name,description,category;

 InventoryScreen(Activity a,QuestTheme t,JSONObject p,int s){
  super(a,android.R.style.Theme_Material_NoActionBar);
  host=a;theme=t;pack=p;stage=s;
  entries=InventoryState.entries(pack,stage);
 }
 private int dp(int n){return Math.round(n*host.getResources().getDisplayMetrics().density);}
 private LinearLayout column(){
  LinearLayout box=new LinearLayout(host);
  box.setOrientation(LinearLayout.VERTICAL);
  return box;
 }
 private TextView text(LinearLayout parent,String value,int size,int color){
  TextView v=new TextView(host);
  v.setText(value);v.setTextSize(size);v.setTextColor(color);
  v.setPadding(0,dp(3),0,dp(3));parent.addView(v);
  return v;
 }
 private boolean owned(int i){return i==3?InventoryState.complete(pack,stage):entries[i].earned;}
 private void inspect(int index){
  for(int i=0;i<4;i++){
   slots[i].setSelected(i==index);
   slots[i].setBackground(frame(0xff080809,i==index?GOLD:0xff514537));
   slots[i].setAlpha(i==index||owned(i)?1f:.65f);
  }
  preview.select(index);
  category.setText(host.getString(R.string.item_status,index==3?"FINAŁ":"MISJA "+(index+1),owned(index)?"ZDOBYTO":"NIEZDOBYTE"));
  name.setText(NAMES[index]);
  String note;
  if(!InventoryState.valid(pack,stage)||index==3)note=InventoryState.message(pack,stage);
  else if(!owned(index))note="Ukończ misję "+(index+1)+", aby zdobyć ten klucz.";
  else note=entries[index].clue.isEmpty()?"Jeden z trzech kluczy do wirtualnej skrzyni.":"Wskazówka: "+entries[index].clue;
  description.setText(note);
 }
 @Override protected void onCreate(Bundle b){
  super.onCreate(b);
  requestWindowFeature(Window.FEATURE_NO_TITLE);
  ScrollView scroll=new ScrollView(host);
  scroll.setBackgroundColor(NIGHT);
  LinearLayout root=column();
  root.setPadding(dp(16),dp(16),dp(16),dp(24));scroll.addView(root);
  boolean valid=InventoryState.valid(pack,stage);
  text(root,"EKWIPUNEK    /    "+(valid?GameHudState.keysLabel(stage):"Postęp niedostępny"),13,GOLD).setLetterSpacing(.12f);
  text(root,"Plecak odkrywcy",26,theme.text).setTypeface(Typeface.SERIF,Typeface.BOLD);
  LinearLayout row=new LinearLayout(host);
  root.addView(row);
  for(int i=0;i<4;i++){
   int index=i;
   ExpeditionArt slot=slots[i]=new ExpeditionArt(host,-1,null);
   slot.select(i);
   slot.setContentDescription(NAMES[i]+(owned(i)?", zdobyto":", niezdobyte"));
   slot.setFocusable(true);
   slot.setOnClickListener(v->inspect(index));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(70),1);
   lp.setMargins(dp(2),dp(10),dp(2),dp(10));row.addView(slot,lp);
  }
  boolean wide=host.getResources().getConfiguration().screenWidthDp>=600;
  LinearLayout detail=new LinearLayout(host);
  detail.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
  detail.setBackgroundColor(0xff080809);root.addView(detail);
  preview=new ExpeditionArt(host,-1,null);
  preview.setContentDescription(null);
  detail.addView(preview,new LinearLayout.LayoutParams(wide?0:-1,dp(196),wide?1:0));
  LinearLayout paper=column();
  paper.setPadding(dp(16),dp(14),dp(16),dp(14));
  detail.addView(paper,new LinearLayout.LayoutParams(wide?0:-1,-2,wide?1:0));
  category=text(paper,"",12,INK);
  name=text(paper,"",23,INK);name.setTypeface(Typeface.SERIF,Typeface.BOLD);
  description=text(paper,"",16,INK);
  paper.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
  parchment(paper);
  inspect(valid&&stage>=3?3:valid&&stage==2?1:0);
  TextView journal=text(root,"DZIENNIK WYPRAWY",13,GOLD);
  journal.setPadding(0,dp(18),0,dp(6));journal.setLetterSpacing(.12f);
  if(valid)root.addView(new ExpeditionArt(host,stage,DemoPack.isDemo(pack)?pack:null),new LinearLayout.LayoutParams(-1,-2));
  text(root,InventoryState.message(pack,stage),15,theme.text);
  text(root,"Wirtualny skarb nie otwiera fizycznej skrzyni.",13,GOLD);
  Button close=new Button(host);
  close.setText("Wróć do wyprawy");close.setAllCaps(false);
  close.setMinHeight(dp(52));close.setSingleLine(false);
  action(close,true);close.setOnClickListener(v->dismiss());
  root.addView(close,new LinearLayout.LayoutParams(-1,-2));
  setContentView(scroll);
 }
 @Override protected void onStart(){super.onStart();if(getWindow()!=null)getWindow().setLayout(-1,-1);}
}
