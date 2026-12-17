package pl.treasurequest.player;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageInfo;import android.content.pm.PackageManager;import android.graphics.*;import android.location.*;import android.os.*;import android.speech.tts.TextToSpeech;import android.view.*;import android.widget.*;import org.json.*;import java.io.*;import java.nio.charset.StandardCharsets;import java.text.SimpleDateFormat;import java.util.*;

public class MainActivity extends Activity implements LocationListener {
 private final AdventureEngine engine=new AdventureEngine(); private Button cameraButton; private DemoStudio demoStudio; private CompanionLink companion; private FrameLayout shell; private QuestLauncher launcher; private boolean home; private QuestTheme theme=QuestTheme.EXPLORER; private LinearLayout themedRoot, missionCard; private LinearLayout toolsPanel; private Button toolsToggle; private LinearLayout keyTrack; private TextView themeLabel; private TeamSession team; private TextView teamStatus; private boolean teamReady; private final GpsCalibration calibration=new GpsCalibration(); private Location stablePoint; private FieldAdventure fieldWizard; private MapScreen fullMap; private OfflineStore offlineStore; private boolean onlineMapApproved, returnToMap; private LocationManager lm; private TextView status,title,quest,progress; private EditText answer; private Button submit,hint; private AdventureRadarView map; private GameHud gameHud; private TextView missionHeading; private Button inventoryButton; private QuestAudio audio; private RewardScreen reward; private boolean active,tracking,wanted,explorer; private JSONObject pack; private JSONArray missions;  private Location last; private final StringBuilder log=new StringBuilder("utc_ms,mission,accuracy_m,distance_m,age_ms,result,filter\n"); private final Handler handler=new Handler(Looper.getMainLooper());
 private boolean shownArrival,shownCamera; private final Runnable tick=new Runnable(){public void run(){if(!home&&(shownArrival!=engine.arrived(now())||shownCamera!=cameraFound()))refresh();if(tracking&&last!=null&&SystemClock.elapsedRealtime()-last.getElapsedRealtimeNanos()/1000000>GpsGate.MAX_AGE){engine.revokeArrival();calibration.resetTrack();stablePoint=null;status.setText("GPS: brak świeżego pomiaru");last=null;refresh();}if(fieldWizard!=null&&fieldWizard.isShowing())fieldWizard.updateFix();publishCompanion();handler.postDelayed(this,1000);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);lm=(LocationManager)getSystemService(LOCATION_SERVICE); theme=QuestTheme.parse(getPreferences(0).getString("theme_override","Explorer"));GameHud root=new GameHud(this);gameHud=root;themedRoot=root;root.setPadding(dp(10),dp(8),dp(10),dp(8));root.setBackgroundColor(Color.rgb(17,29,34));title=label("Twoja ekspedycja",22);title.setMaxLines(1);title.setEllipsize(android.text.TextUtils.TruncateAt.END);title.setTypeface(Typeface.DEFAULT,Typeface.BOLD);LinearLayout nav=new LinearLayout(this);button(nav,"‹ Menu",v->showHome());inventoryButton=button(nav,"Plecak · 0/3",v->showInventory());root.addView(nav);root.addView(title); status=label("Wczytaj przygodę, aby rozpocząć",13);status.setMaxLines(2);root.addView(status);progress=label("Klucz 0/3",16);root.addView(progress);keyTrack=new LinearLayout(this);keyTrack.setOrientation(LinearLayout.HORIZONTAL);root.addView(keyTrack,new LinearLayout.LayoutParams(-1,dp(6)));map=new AdventureRadarView(this);LinearLayout.LayoutParams radarParams=new LinearLayout.LayoutParams(-1,0,1);radarParams.topMargin=dp(10);radarParams.bottomMargin=dp(8);root.addView(map,radarParams);LinearLayout controls=new LinearLayout(this);button(controls,"GPS",v->{if(wanted){wanted=false;stop();status.setText("GPS wyłączony");}else {wanted=true;start();if(pack!=null&&!engine.finished()&&engine.stage()==0)audio.event(QuestEvents.Event.START,engine.stage(),null,audioAllowed());}});button(controls,"Mapa świata",v->{explorer=false;openMap();});button(controls,"Kompas",v->{explorer=true;returnToMap=false;updateRadar();});root.addView(controls);LinearLayout sheet=root.makeSheet();toolsToggle=new Button(this);toolsToggle.setAllCaps(false);toolsToggle.setText("Narzędzia organizatora  +");toolsToggle.setOnClickListener(v->{boolean show=toolsPanel.getVisibility()!=View.VISIBLE;toolsPanel.setVisibility(show?View.VISIBLE:View.GONE);toolsToggle.setText(show?"Narzędzia organizatora  −":"Narzędzia organizatora  +");});sheet.addView(toolsToggle);toolsPanel=new LinearLayout(this);toolsPanel.setOrientation(LinearLayout.VERTICAL);toolsPanel.setVisibility(View.GONE);sheet.addView(toolsPanel);LinearLayout actions=new LinearLayout(this);button(actions,"Import JSON",v->confirmImport());button(actions,"Eksport CSV",v->exportLog());button(actions,"Reset gry",v->{if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}engine.restore(0);refresh();});toolsPanel.addView(actions);LinearLayout organiser=new LinearLayout(this);button(organiser,"Przygoda testowa",v->openDemo(false,null));button(organiser,"Eksport gry JSON",v->exportAdventure());button(organiser,"Jakość GPS",v->new AlertDialog.Builder(this).setTitle("Diagnostyka GPS").setMessage(calibration.summary()+"\nFiltr pozycji nie zmienia progów zagadek.").setPositiveButton("OK",null).show());toolsPanel.addView(organiser);LinearLayout multiplayer=new LinearLayout(this);button(multiplayer,"Drużyna / QR",v->teamMenu());button(multiplayer,"Audio / animacje",v->audio.settings());button(multiplayer,"Motyw",v->chooseTheme());toolsPanel.addView(multiplayer);teamStatus=label("Tryb solo",12);toolsPanel.addView(teamStatus);themeLabel=label("",12);toolsPanel.addView(themeLabel);missionCard=new LinearLayout(this);missionCard.setOrientation(LinearLayout.VERTICAL);missionCard.setPadding(dp(12),dp(10),dp(12),dp(10));sheet.addView(missionCard,0);missionHeading=label("DZIENNIK MISJI",14);missionHeading.setLetterSpacing(.1f);missionHeading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);missionCard.addView(missionHeading);quest=label("Wczytaj przygodę, aby rozpocząć.",18);missionCard.addView(quest);answer=new EditText(this);answer.setSingleLine(true);answer.setHint("Odpowiedź");missionCard.addView(answer);LinearLayout puzzles=new LinearLayout(this);submit=button(puzzles,"Sprawdź",v->solve());hint=button(puzzles,"Podpowiedź",v->{if(engine.arrived(now())&&engine.stage()<3){try{String s=mission().getString("hint");quest.setText(mission().getString("q")+"\n"+s);speak(s);}catch(Exception ignored){}}});missionCard.addView(puzzles);LinearLayout cameraRow=new LinearLayout(this);cameraButton=button(cameraRow,"Kamera poszukiwacza",v->scanMission());missionCard.addView(cameraRow);shell=new FrameLayout(this);shell.addView(root,new FrameLayout.LayoutParams(-1,-1));setContentView(shell);applyTheme();audio=new QuestAudio(this);handler.post(tick);try{String saved=getPreferences(0).getString("pack",null);if(saved!=null){int oldIndex=getPreferences(0).getInt("index",0);load(saved,false,Math.max(0,Math.min(4,oldIndex)));}}catch(Exception ignored){}refresh();showHome();}
 private final TeamSession.Listener teamListener=new TeamSession.Listener(){
  public void state(TeamSession s,int stage,int people){if(team!=s||!teamReady)return;teamStatus.setText((s.host?"Organizator":"Drużyna")+" · "+people+"/8 · połączono");applyTeamStage(stage);}
  public void error(TeamSession s,String message){if(team==s){teamStatus.setText(message);if(home)updateHomeCard();}}
  public void joined(TeamSession s,String raw,int stage){if(team!=s)return;try{
   if(!teamReady){load(raw,true,stage);teamReady=true;refresh();if(home)updateHomeCard();}else applyTeamStage(stage);
  }catch(Exception e){leaveTeam();new AlertDialog.Builder(MainActivity.this).setMessage("Nieprawidłowy pakiet sesji.").setPositiveButton("OK",null).show();}}
 };
 private void applyTeamStage(int stage){
  if(stage==engine.stage()){if(home)updateHomeCard();return;}
  if(stage<engine.stage()||stage>4)return;
  boolean reopen=returnToMap||(fullMap!=null&&fullMap.isShowing());int previous=engine.stage();
  engine.restore(stage);engine.revokeArrival();answer.setText("");refresh();
  returnToMap=false;recordReward(previous,engine.stage());if(home)updateHomeCard();else showReward(previous,reopen);
 }
 private void leaveTeam(){if(team!=null){team.close();team=null;}teamReady=false;if(teamStatus!=null)teamStatus.setText("Tryb solo");if(home&&active)updateHomeCard();}
 private void teamMenu(){
  if(team!=null){new AlertDialog.Builder(this).setTitle("Sesja drużyny").setMessage(teamStatus.getText()).setItems(team.host?new String[]{"Pokaż QR","Opuść / zakończ sesję"}:new String[]{"Opuść sesję"},(d,w)->{if(team!=null&&team.host&&w==0)showInvitation();else leaveTeam();}).show();return;}
  new AlertDialog.Builder(this).setTitle("Gra wieloosobowa").setItems(new String[]{"Utwórz sesję (organizator)","Skanuj QR organizatora","Wklej kod zaproszenia"},(d,w)->{
   if(w==0)hostTeam();else if(w==1)new com.google.zxing.integration.android.IntentIntegrator(this).setDesiredBarcodeFormats(java.util.Collections.singletonList("QR_CODE")).setPrompt("Zeskanuj QR organizatora").setBeepEnabled(false).setOrientationLocked(false).initiateScan();else{
    EditText input=new EditText(this);input.setSingleLine(true);input.setHint("TQ6:...");
    new AlertDialog.Builder(this).setTitle("Kod sesji").setView(input).setNegativeButton("Anuluj",null).setPositiveButton("Dołącz",(a,b)->confirmJoin(input.getText().toString())).show();
   }}).show();
 }
 private void hostTeam(){
  if(pack==null||engine.finished()){Toast.makeText(this,"Najpierw przygotuj aktywną przygodę.",Toast.LENGTH_SHORT).show();return;}
  if(CameraMissions.has(pack)){Toast.makeText(this,"Misje kamerowe są na razie dostępne tylko solo.",Toast.LENGTH_LONG).show();return;}
  List<String> ips=TeamSession.addresses();if(ips.isEmpty()){Toast.makeText(this,"Połącz telefon z lokalną siecią Wi-Fi lub włącz hotspot.",Toast.LENGTH_LONG).show();return;}
  new AlertDialog.Builder(this).setTitle("Wybierz adres sieci lokalnej").setItems(ips.toArray(new String[0]),(d,w)->{
   new AlertDialog.Builder(this).setTitle("Prywatna sesja rodzinna").setMessage("Udostępnisz uczestnikom pełny pakiet gry, w tym odpowiedzi i współrzędne skarbu. Zapraszaj wyłącznie zaufane osoby w tej samej sieci. Telefon organizatora musi pozostać włączony.").setNegativeButton("Anuluj",null).setPositiveButton("Utwórz",(a,b)->{
    try{team=TeamSession.host(teamListener,ips.get(w),pack.toString(),engine.stage());teamReady=true;teamStatus.setText("Organizator · 1/8");if(home)updateHomeCard();showInvitation();}
    catch(Exception e){Toast.makeText(this,"Nie można utworzyć sesji: "+e.getMessage(),Toast.LENGTH_LONG).show();}
   }).show();
  }).show();
 }
 private void confirmJoin(String code){
  if(team!=null)return;
  try{TeamWire.Code.parse(code);}catch(Exception e){Toast.makeText(this,"Nieprawidłowy kod zaproszenia.",Toast.LENGTH_SHORT).show();return;}
  new AlertDialog.Builder(this).setTitle("Dołączyć do drużyny?").setMessage("Połączenie zastąpi obecną przygodę i postęp. Dołącz tylko do zaufanego organizatora.").setNegativeButton("Anuluj",null).setPositiveButton("Dołącz",(d,w)->{
   try{team=TeamSession.guest(teamListener,code);teamReady=false;teamStatus.setText("Łączenie…");if(home)updateHomeCard();team.startGuest();}
   catch(Exception e){leaveTeam();Toast.makeText(this,"Nie można dołączyć.",Toast.LENGTH_SHORT).show();}
  }).show();
 }
 private void showInvitation(){
  if(team==null||!team.host)return;
  String code=team.code.text();try{
   com.google.zxing.common.BitMatrix bits=new com.google.zxing.qrcode.QRCodeWriter().encode(code,com.google.zxing.BarcodeFormat.QR_CODE,420,420);
   Bitmap image=Bitmap.createBitmap(420,420,Bitmap.Config.ARGB_8888);
   for(int y=0;y<420;y++)for(int x=0;x<420;x++)image.setPixel(x,y,bits.get(x,y)?Color.BLACK:Color.WHITE);
   LinearLayout body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
   ImageView qr=new ImageView(this);qr.setImageBitmap(image);qr.setAdjustViewBounds(true);qr.setContentDescription("Kod QR prywatnej sesji");body.addView(qr,new LinearLayout.LayoutParams(-1,-2));
   TextView text=new TextView(this);text.setText(code);text.setTextIsSelectable(true);body.addView(text);
   AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Zaproszenie — tylko dla drużyny").setView(body).setPositiveButton("Zamknij",null).create();dialog.show();
  }catch(Exception e){Toast.makeText(this,"Nie można wyświetlić QR.",Toast.LENGTH_SHORT).show();}
 }
 private void openFieldWizard(){openFieldWizard(false);}
 private void openFieldWizard(boolean editAfter){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}
  if(fieldWizard!=null&&fieldWizard.isShowing())return;
  engine.revokeArrival();calibration.clearStationary();stablePoint=null;
  fieldWizard=new FieldAdventure(this,theme,()->tracking?stablePoint:null,()->{calibration.clearStationary();stablePoint=null;},raw->{
   if(editAfter){JSONObject draft=AdventurePack.parse(raw).json();if(!getPreferences(0).edit().putString("studio-field-draft",draft.toString()).commit())throw new JSONException("Nie można zapisać szkicu");handler.post(()->openStudio(draft,true));return;}
   load(raw,true);
   log.setLength(0);log.append("utc_ms,mission,accuracy_m,distance_m,age_ms,result,filter\n");
   returnToMap=false;engine.revokeArrival();calibration.resetStats();stablePoint=null;
   showGame();Toast.makeText(this,"Przygoda gotowa. Wróć do startu przed grą.",Toast.LENGTH_LONG).show();
  });
  fieldWizard.setOnDismissListener(d->{fieldWizard=null;engine.revokeArrival();if(editAfter){wanted=false;stop();}});
  fieldWizard.show();
  if(!tracking){wanted=true;start();}
 }
 private void exportAdventure(){
  if(pack==null){Toast.makeText(this,"Najpierw wczytaj lub przygotuj przygodę.",Toast.LENGTH_SHORT).show();return;}
  Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"treasure-adventure.json");startActivityForResult(i,13);
 }
  private static final int REQ_BACKUP_EXPORT=21;
 private static final int REQ_BACKUP_IMPORT=22;
 private String backupExportPayload;
 private BackupStore backupStore()throws IOException{return new BackupStore(new File(getFilesDir(),"backup").toPath());}
 private long achievementKeys(){return getSharedPreferences("quest-achievements",0).getLong("keys",0);}
 private long achievementCompleted(){return getSharedPreferences("quest-achievements",0).getLong("completed",0);}
 private void backupExport(){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję drużyny.",Toast.LENGTH_SHORT).show();return;}
  if(pack==null){Toast.makeText(this,"Najpierw wczytaj lub przygotuj przygodę.",Toast.LENGTH_SHORT).show();return;}
  try{
   String payload=BackupCodec.encode(pack.toString(),engine.stage(),achievementKeys(),achievementCompleted());
   backupExportPayload=backupStore().create(payload);
   Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);
   i.setType("application/json");
   i.addCategory(Intent.CATEGORY_OPENABLE);
   i.putExtra(Intent.EXTRA_TITLE,"treasure-quest-backup-"+new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.US).format(new Date())+".json");
   startActivityForResult(i,REQ_BACKUP_EXPORT);
  }catch(Exception e){Toast.makeText(this,"Nie można utworzyć kopii: "+e.getMessage(),Toast.LENGTH_LONG).show();}
 }
 private void exportBackupResult(int result,Intent data){
  if(result!=RESULT_OK||data==null||data.getData()==null){Toast.makeText(this,backupExportPayload!=null?"Kopia jest zapisana w pamięci aplikacji.":"Nie udało się utworzyć kopii.",Toast.LENGTH_LONG).show();return;}
  try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
   if(out==null)throw new IOException("Brak docelowego pliku");
   out.write(backupExportPayload.getBytes(StandardCharsets.UTF_8));
  }catch(Exception e){Toast.makeText(this,"Kopia jest w pamięci aplikacji, ale eksport do pliku nieudany: "+e.getMessage(),Toast.LENGTH_LONG).show();return;}
  Toast.makeText(this,"Kopia zapisana w pliku.",Toast.LENGTH_SHORT).show();
 }
 private void backupImport(){
  Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);
  i.setType("*/*");
  i.addCategory(Intent.CATEGORY_OPENABLE);
  startActivityForResult(i,REQ_BACKUP_IMPORT);
 }
 private void importBackupResult(int result,Intent data){
  if(result!=RESULT_OK||data==null||data.getData()==null)return;
  try(InputStream in=getContentResolver().openInputStream(data.getData())){
   if(in==null)throw new IOException("Brak pliku");
   ByteArrayOutputStream buffer=new ByteArrayOutputStream();
   byte[] chunk=new byte[8192];
   int total=0,n;
   while((n=in.read(chunk))!=-1){
    total+=n;
    if(total>BackupCodec.MAX_BYTES)throw new IOException("Kopia przekracza limit "+BackupCodec.MAX_BYTES+" bajtów");
    buffer.write(chunk,0,n);
   }
   confirmBackupRestore(new String(buffer.toByteArray(), StandardCharsets.UTF_8));
  }catch(Exception e){Toast.makeText(this,"Nie można odczytać kopii: "+e.getMessage(),Toast.LENGTH_LONG).show();}
 }
 private void confirmBackupRestore(String raw){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję drużyny.",Toast.LENGTH_SHORT).show();return;}
  BackupCodec.Snapshot snapshot;
  try{snapshot=BackupCodec.parse(raw);}
  catch(BackupException e){Toast.makeText(this,"Nie można przywrócić kopii: "+e.getMessage(),Toast.LENGTH_LONG).show();return;}
  new AlertDialog.Builder(this).setTitle("Przywrócić kopię?").setMessage("Zastąpi bieżącą przygodę, postęp i osiągnięcia kopiami z "+snapshot.createdAt+".\n\nPrzygoda: "+snapshot.title()+"\nEtap: "+snapshot.stage+"\nOsiągnięcia: "+snapshot.keys+" kluczy, "+snapshot.completed+" ukończonych.\n\nOperacji nie można cofnąć.").setNegativeButton("Anuluj",null).setPositiveButton("Przywróć",(d,w)->{
   try{
    String previous=backupStore().restore(snapshot.json());
    applyBackupSnapshot(snapshot);
    Toast.makeText(this,previous==null?"Kopia przywrócona.":"Kopia przywrócona (poprzednia kopia zachowana).",Toast.LENGTH_LONG).show();
   }catch(Exception e){Toast.makeText(this,"Nie przywrócono kopii: "+e.getMessage(),Toast.LENGTH_LONG).show();}
  }).show();
 }
 private void applyBackupSnapshot(BackupCodec.Snapshot snapshot)throws Exception{
  load(snapshot.pack,true,snapshot.stage);
  SharedPreferences achievements=getSharedPreferences("quest-achievements",0);
  if(!achievements.edit().putLong("keys",snapshot.keys).putLong("completed",snapshot.completed).commit())throw new IOException("Nie można zapisać osiągnięć");
  engine.revokeArrival();
  calibration.resetStats();
  stablePoint=null;
  returnToMap=false;
  if(fullMap!=null){fullMap.dismiss();fullMap=null;}
  log.setLength(0);
  log.append("utc_ms,mission,accuracy_m,distance_m,age_ms,result,filter\n");
  if(home){updateHomeCard();}
  else{showGame();wanted=true;start();}
  status.setText(engine.finished()?"Przygoda przywrócona (ukończona)":"Przygoda przywrócona. Wznów GPS, aby kontynuować.");
 }
 private void openMap(){
  if(pack==null||engine.finished()||engine.arrived(now())){Toast.makeText(this,"Wczytaj przygodę lub zakończ bieżące zadanie.",Toast.LENGTH_SHORT).show();return;}
  if(fullMap!=null&&fullMap.isShowing())return;
  try{
   double[] t=target(), start=point(pack.getJSONArray("start"));
   OfflinePackage pkg=offlineStore().currentFor(start[0]-0.1,start[1]-0.1,t[0]+0.1,t[1]+0.1,OfflineLimits.MAX_ZOOM,now());
   if(pkg==null&&!onlineMapApproved){new AlertDialog.Builder(this).setTitle("Mapa online").setMessage("Kafelki OpenStreetMap ujawniają przybliżony obszar mapy dostawcy. Trasa piesza wymaga osobnej zgody na przesłanie współrzędnych. Radar działa lokalnie.").setNegativeButton("Radar",null).setPositiveButton("Włącz mapę",(d,w)->{onlineMapApproved=true;openMap();}).show();return;}
   fullMap=new MapScreen(this,start,t,engine.stage(),theme,this::showInventory,offlineStore());
   MapScreen opened=fullMap;opened.setOnDismissListener(d->{if(fullMap==opened)fullMap=null;});opened.show();syncMap();
  }catch(Exception e){status.setText("Mapa: "+e.getMessage());}
 }

 private OfflineStore offlineStore(){
  if(offlineStore==null)offlineStore=new OfflineStore(new File(getFilesDir(),"offline"));
  return offlineStore;
 }
 private void syncMap(){if(fullMap==null||!fullMap.isShowing())return;
  if(engine.finished()||engine.arrived(now())){returnToMap=engine.arrived(now())&&!engine.finished()&&!explorer;fullMap.dismiss();return;}
  try{fullMap.update(last,target(),engine.stage(),status.getText().toString());}catch(Exception e){fullMap.dismiss();}
 }
 private void showHome(){
  clearCamera();
  home=true;returnToMap=false;wanted=false;stop();if(audio!=null)audio.stop();status.setText("GPS wstrzymany w menu");
  if(fullMap!=null)fullMap.dismiss();themedRoot.setVisibility(View.GONE);updateHomeCard();
 }
 private String homeAdventure="",homeTeam="";private int homeStage=-1;private QuestTheme homeTheme;
 private void updateHomeCard(){
  if(!home||shell==null)return;
  String name=pack==null?"":pack.optString("title","Treasure Quest"),teamText=teamStatus==null?"Tryb solo":teamStatus.getText().toString();
  if(launcher!=null&&homeTheme==theme&&homeStage==engine.stage()&&homeAdventure.equals(name)&&homeTeam.equals(teamText))return;
  int scroll=launcher==null?0:launcher.getScrollY();if(launcher!=null)shell.removeView(launcher);
  homeTheme=theme;homeStage=engine.stage();homeAdventure=name;homeTeam=teamText;
  launcher=new QuestLauncher(this,theme,name,engine.stage(),pack!=null,teamText,this::selectTile);shell.addView(launcher,new FrameLayout.LayoutParams(-1,-1));QuestLauncher current=launcher;current.post(()->current.scrollTo(0,scroll));
 }
 private void showGame(){
  home=false;if(launcher!=null){shell.removeView(launcher);launcher=null;}themedRoot.setVisibility(View.VISIBLE);refresh();
 }
 private void selectTile(QuestLauncher.Action action){
  switch(action){
   case NEW: newGameMenu();break;
   case CONTINUE: if(LauncherState.canContinue(pack!=null,engine.stage())){showGame();wanted=true;start();}break;
   case STUDIO: studioMenu();break;
   case DEMO: openDemo(false,null);break;
   case LIBRARY: libraryMenu();break;
   case TEAM: teamMenu();break;
   case MAP: if(pack==null||engine.finished()){Toast.makeText(this,"Najpierw wczytaj aktywną przygodę.",Toast.LENGTH_SHORT).show();break;}showGame();wanted=true;start();if(!engine.arrived(now())){explorer=false;openMap();}break;
   case ACHIEVEMENTS: achievements();break;
   case THEME: chooseTheme();break;
   case SETTINGS: settingsMenu();break;
   case DEVICE: deviceMenu();break;
  }
 }
 private void deviceMenu(){
  if(companion!=null){TextView code=new TextView(this);code.setText(companion.code());code.setTextIsSelectable(true);code.setPadding(20,20,20,20);
   new AlertDialog.Builder(this).setTitle(companion.connected()?"ESP32 · połączony":"ESP32 · oczekiwanie").setView(code).setMessage("Wpisz kod na Waveshare. Kod zawiera klucz prywatnej sesji.").setPositiveButton("OK",null).setNegativeButton("Rozłącz",(d,w)->{companion.close();companion=null;}).show();return;}
  List<String> ips=TeamSession.addresses();if(ips.isEmpty()){Toast.makeText(this,"Włącz Wi-Fi lub hotspot.",Toast.LENGTH_LONG).show();return;}
  new AlertDialog.Builder(this).setTitle("ESP32 · wybierz lokalny adres").setItems(ips.toArray(new String[0]),(d,w)->{
   try{companion=new CompanionLink(ips.get(w));publishCompanion();deviceMenu();}catch(Exception e){Toast.makeText(this,"Nie można uruchomić połączenia.",Toast.LENGTH_SHORT).show();}
  }).show();
 }
 private void publishCompanion(){
  if(companion==null)return;int flags=pack==null?0:CompanionWire.PACK,d=0,b=0;
  if(pack!=null&&engine.arrived(now()))flags|=CompanionWire.UNLOCKED;if(pack!=null&&engine.finished()&&engine.stage()==4)flags|=CompanionWire.FINAL;
  try{if(active&&!home&&tracking&&last!=null&&pack!=null&&!engine.finished()&&last.hasAccuracy()&&last.getAccuracy()<=35&&SystemClock.elapsedRealtime()-last.getElapsedRealtimeNanos()/1000000<=5000){double[] t=target();d=(int)Math.min(10000000,Math.round(GpsGate.distance(last.getLatitude(),last.getLongitude(),t[0],t[1])));b=(int)Math.round(GpsGate.bearing(last.getLatitude(),last.getLongitude(),t[0],t[1]))%360;flags|=CompanionWire.GPS;}}catch(Exception ignored){}
  companion.update(engine.stage(),theme.ordinal(),flags,d,b);
 }
 private void newGameMenu(){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}
  new AlertDialog.Builder(this).setTitle("Wybierz przygodę").setItems(new String[]{"Zagraj w demo bez GPS","Stwórz własny pakiet JSON","Importuj JSON (demo lub GPS)","Rozpocznij ponownie zapisaną grę"},(d,w)->{
   if(w==0)openDemo(false,null);else if(w==1)studioMenu();else if(w==2)confirmImport();else if(pack!=null)new AlertDialog.Builder(this).setTitle("Zresetować postęp?").setMessage("Zachowasz przygodę terenową, lecz zaczniesz od pierwszej misji.").setNegativeButton("Anuluj",null).setPositiveButton("Reset",(x,y)->{engine.restore(0);returnToMap=false;showGame();}).show();else Toast.makeText(this,"Brak zapisanej przygody GPS.",Toast.LENGTH_SHORT).show();
  }).show();
 }
 private void openDemo(boolean edit,JSONObject supplied){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}
  try{
   JSONObject demo=supplied;
   if(demo==null&&edit){String stored=getPreferences(0).getString("demo-draft",null);if(stored!=null)demo=DemoPack.parse(stored);}
   if(demo==null)demo=DemoPack.sample(theme);
   openStudio(demo,edit);
  }catch(Exception e){new AlertDialog.Builder(this).setMessage("Nie można otworzyć demo: "+e.getMessage()).setPositiveButton("OK",null).show();}
 }
 private void openStudio(JSONObject draft,boolean edit){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}
  if(!home)showHome();if(demoStudio!=null)demoStudio.dismiss();
  demoStudio=new DemoStudio(this,draft,edit,(value,action)->{
   AdventurePack checked=AdventurePack.parse(value.toString());boolean simulation=checked.demo();JSONObject valid=checked.json();String key=simulation?"demo-draft":"studio-field-draft";
   if(!getPreferences(0).edit().putString(key,valid.toString()).commit())throw new JSONException("Błąd zapisu szkicu");
   if(action==DemoStudio.EXPORT){if(!getPreferences(0).edit().putString("studio-export",valid.toString()).commit())throw new JSONException("Błąd przygotowania eksportu");Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("application/json");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,simulation?"treasure-quest-demo.json":"treasure-quest-field.json");startActivityForResult(i,18);}
   else if(action==DemoStudio.PLAY&&!simulation){load(valid.toString(),true);showGame();wanted=true;start();if(!valid.optString("story").trim().isEmpty()){new AlertDialog.Builder(this).setTitle(valid.optString("title")).setMessage(valid.optString("story")).setPositiveButton("Rozpocznij",null).show();speak(valid.optString("story"));}}
  },()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,19);},this::showMissionMarker);
  DemoStudio opened=demoStudio;opened.setOnDismissListener(d->{if(demoStudio==opened)demoStudio=null;});opened.show();
 }
 private void confirmImport(){
  if(pack==null){pick();return;}
  new AlertDialog.Builder(this).setTitle("Import nowej przygody").setMessage("Import zastąpi obecną przygodę i postęp. W razie potrzeby najpierw wyeksportuj JSON.").setNegativeButton("Anuluj",null).setPositiveButton("Importuj",(d,w)->pick()).show();
 }
 private void libraryMenu(){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję drużyny.",Toast.LENGTH_SHORT).show();return;}
  new AdventureLibrary(this,theme,pack,engine.stage(),(raw,stage)->{
   if(team!=null)throw new IllegalStateException("Najpierw opuść sesję.");
   wanted=false;stop();returnToMap=false;load(raw,true,stage);answer.setText("");engine.revokeArrival();calibration.resetStats();log.setLength(0);log.append("utc_ms,mission,accuracy_m,distance_m,age_ms,result,filter\n");showGame();
   status.setText(engine.finished()?"Przygoda ukończona":"Wznów GPS, aby kontynuować.");if(!engine.finished()){wanted=true;start();}
  }).show();
 }
 private void studioMenu(){
  if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}
  new AlertDialog.Builder(this).setTitle("Adventure Studio").setItems(new String[]{"Demo bez GPS","Nowa trasa — wpisz współrzędne","Wznów szkic terenowy","Edytuj aktywną przygodę GPS","Zmierz trasę w terenie","Wczytaj pakiet JSON"},(d,w)->{
   try{if(w==0)openDemo(true,null);else if(w==1)openStudio(StudioDraft.template(theme,true),true);
    else if(w==2){String raw=getPreferences(0).getString("studio-field-draft",null);if(raw==null)Toast.makeText(this,"Brak zapisanego szkicu.",Toast.LENGTH_SHORT).show();else openStudio(AdventurePack.parse(raw).json(),true);}
    else if(w==3){if(pack==null)Toast.makeText(this,"Brak aktywnej przygody GPS.",Toast.LENGTH_SHORT).show();else openStudio(new JSONObject(pack.toString()),true);}
    else if(w==4)new AlertDialog.Builder(this).setMessage("Zakończenie pomiaru zastąpi zapisany szkic terenowy, ale nie aktywną grę.").setNegativeButton("Anuluj",null).setPositiveButton("Pomiar",(a,b)->{showGame();openFieldWizard(true);}).show();
    else {Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,19);}
   }catch(Exception e){Toast.makeText(this,"Nie można otworzyć szkicu: "+e.getMessage(),Toast.LENGTH_LONG).show();}
  }).show();
 }
 private void settingsMenu(){
  new AlertDialog.Builder(this).setTitle("Ustawienia").setItems(new String[]{"Audio i animacje","Motyw graficzny","Diagnostyka GPS","Eksport CSV","Informacje o wersji","Zaawansowane: kalibracja terenowa","Eksport przygody GPS","Zadania kamerowe QR","Kopia zapasowa danych","Przywróć kopię zapasową"},(d,w)->{
   if(w==0)audio.settings();else if(w==1)chooseTheme();else if(w==2)new AlertDialog.Builder(this).setTitle("Jakość GPS").setMessage(calibration.summary()).setPositiveButton("OK",null).show();
   else if(w==3)exportLog();else if(w==4){String v;try{PackageInfo pi=getPackageManager().getPackageInfo(getPackageName(),0);v=pi.versionName+" ("+pi.versionCode+")";}catch(PackageManager.NameNotFoundException e){v="unknown";}new AlertDialog.Builder(this).setTitle("Informacje o wersji").setMessage("Treasure Quest OS\n"+v+"\nP11/P12 candidate — nie 1.0 ani stable").setPositiveButton("OK",null).show();}else if(w==5){if(team==null){showGame();openFieldWizard();}else Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();}else if(w==6)exportAdventure();else if(w==7)cameraSetup();else if(w==8)backupExport();else if(w==9)backupImport();else new AlertDialog.Builder(this).setMessage("Treasure Quest OS P7.5 CAMERA\nAndroid · GPS · OSM · LAN\n© OpenStreetMap contributors (mapy)").setPositiveButton("OK",null).show();
  }).show();
 }
 private void recordReward(int before,int after){
  int keys=LauncherState.earnedKeys(before,after);boolean done=LauncherState.completed(before,after);
  if(keys==0&&!done)return;SharedPreferences p=getSharedPreferences("quest-achievements",0);
  p.edit().putLong("keys",p.getLong("keys",0)+keys).putLong("completed",p.getLong("completed",0)+(done?1:0)).apply();
 }
 private void achievements(){
  SharedPreferences p=getSharedPreferences("quest-achievements",0);long keys=p.getLong("keys",0),done=p.getLong("completed",0);
  String text="Fragmenty kluczy: "+keys+"\nUkończone przygody: "+done+"\n\n"+(keys>0?"★ Pierwszy klucz":"☆ Pierwszy klucz")+"\n"+(done>0?"★ Zdobywca skarbu":"☆ Zdobywca skarbu")+"\n"+(done>=5?"★ Mistrz przygód":"☆ Mistrz przygód — 5 finałów")+"\n\nStatystyki lokalne od wersji 0.9.";
  new AlertDialog.Builder(this).setTitle("Osiągnięcia").setMessage(text).setPositiveButton("OK",null).show();
 }
 @Override public void onBackPressed(){if(!home)showHome();else super.onBackPressed();}
 private void chooseTheme(){
  QuestTheme[] themes=QuestTheme.values();String[] options=new String[themes.length+1];options[0]="Motyw przygody (automatyczny)";for(int i=0;i<themes.length;i++)options[i+1]=themes[i].title;
  int selected=getPreferences(0).contains("theme_override")?theme.ordinal()+1:0;
  new AlertDialog.Builder(this).setTitle("Motyw graficzny").setSingleChoiceItems(options,selected,(d,w)->{
   if(w==0){getPreferences(0).edit().remove("theme_override").apply();theme=QuestTheme.parse(pack==null?null:pack.optString("theme"));}
   else{theme=themes[w-1];getPreferences(0).edit().putString("theme_override",theme.title).apply();}
   applyTheme();d.dismiss();
  }).setNegativeButton("Zamknij",null).show();
 }
 private void applyTheme(){if(themedRoot==null)return;themedRoot.setBackgroundColor(theme.background);styleTree(themedRoot);ThemeStyle.primary(submit,theme);ThemeStyle.primary(cameraButton,theme);if(missionCard!=null)missionCard.setBackground(ThemeStyle.panel(this,theme));if(map!=null){map.setBackground(ThemeStyle.panel(this,theme));map.setClipToOutline(true);}updateKeyTrack();title.setTextColor(theme.accent);progress.setTextColor(theme.gold);themeLabel.setText("MOTYW · "+theme.title.toUpperCase(Locale.ROOT));themeLabel.setTextColor(theme.accent);updateRadar();if(home)updateHomeCard();publishCompanion();}
 private void styleTree(View v){if(v instanceof Button)ThemeStyle.button((Button)v,theme);else if(v instanceof EditText)ThemeStyle.input((EditText)v,theme);else if(v instanceof TextView)ThemeStyle.label((TextView)v,theme);if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)styleTree(g.getChildAt(i));}}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void updateKeyTrack(){if(keyTrack==null)return;keyTrack.removeAllViews();for(int i=0;i<4;i++){View v=new View(this);android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();bg.setColor(i<engine.stage()?theme.gold:theme.surface);bg.setCornerRadius(dp(4));v.setBackground(bg);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(0,0,dp(4),0);keyTrack.addView(v,lp);}}
 private TextView label(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);return t;}
 private Button button(LinearLayout row,String s,View.OnClickListener c){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setMinHeight(dp(48));b.setOnClickListener(c);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(b,lp);return b;}
 private void importDemo(JSONObject demo,boolean edit){getPreferences(0).edit().putString("demo-draft",demo.toString()).apply();openDemo(edit,demo);}
 private void pick(){if(team!=null){Toast.makeText(this,"Najpierw opuść sesję.",Toast.LENGTH_SHORT).show();return;}Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,11);}
 private void exportLog(){Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.setType("text/csv");i.addCategory(Intent.CATEGORY_OPENABLE);i.putExtra(Intent.EXTRA_TITLE,"treasure-gps-test.csv");startActivityForResult(i,12);}
 @Override protected void onActivityResult(int r,int c,Intent i){super.onActivityResult(r,c,i);if(r==21){exportBackupResult(c,i);return;}if(r==22){importBackupResult(c,i);return;}if(r==17){missionScanResult(c,i);return;}com.google.zxing.integration.android.IntentResult scanned=com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(r,c,i);if(scanned!=null){if(scanned.getContents()!=null)confirmJoin(scanned.getContents());return;}if(c!=RESULT_OK||i==null||i.getData()==null){if(r==14)getPreferences(0).edit().remove("demo-export").apply();if(r==18)getPreferences(0).edit().remove("studio-export").apply();return;}try{if(r==18){String raw=getPreferences(0).getString("studio-export",null);if(raw==null)throw new IOException("Brak eksportu");try(OutputStream out=getContentResolver().openOutputStream(i.getData())){out.write(AdventurePack.parse(raw).json().toString(2).getBytes(StandardCharsets.UTF_8));}getPreferences(0).edit().remove("studio-export").apply();Toast.makeText(this,"JSON zapisany",Toast.LENGTH_SHORT).show();}else if(r==14){String raw=getPreferences(0).getString("demo-export",null);if(raw==null)throw new IOException("Brak eksportu");try(OutputStream out=getContentResolver().openOutputStream(i.getData())){out.write(DemoPack.parse(raw).toString(2).getBytes(StandardCharsets.UTF_8));}getPreferences(0).edit().remove("demo-export").apply();Toast.makeText(this,"JSON demo zapisany",Toast.LENGTH_SHORT).show();}else if(r==11||r==16||r==19){try(InputStream in=getContentResolver().openInputStream(i.getData())){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>1000000)throw new IOException("Pakiet zbyt duży");}String raw=new String(out.toByteArray(),StandardCharsets.UTF_8);AdventurePack candidate=AdventurePack.parse(raw);if(r==19){JSONObject draft=candidate.json();openStudio(draft,true);}else if(candidate.demo()){JSONObject demo=candidate.json();if(getPreferences(0).contains("demo-draft"))new AlertDialog.Builder(this).setTitle("Zastąpić szkic demo?").setMessage("Nowy pakiet zastąpi zapisany szkic demonstracyjny.").setNegativeButton("Anuluj",null).setPositiveButton("Importuj",(dd,ww)->importDemo(demo,r==16)).show();else importDemo(demo,r==16);}else if(r==16)throw new JSONException("To nie jest pakiet demo");else {load(candidate.json().toString(),true);showGame();wanted=true;start();}}}else if(r==12){try(OutputStream out=getContentResolver().openOutputStream(i.getData())){out.write(log.toString().getBytes(StandardCharsets.UTF_8));}Toast.makeText(this,"CSV zapisany",Toast.LENGTH_SHORT).show();}else if(r==13&&pack!=null){try(OutputStream out=getContentResolver().openOutputStream(i.getData())){out.write(pack.toString(2).getBytes(StandardCharsets.UTF_8));}Toast.makeText(this,"Pakiet JSON zapisany",Toast.LENGTH_SHORT).show();}}catch(Exception e){new AlertDialog.Builder(this).setMessage("Błąd: "+e.getMessage()).setPositiveButton("OK",null).show();}}
 private static double[] point(JSONArray a)throws JSONException{if(a.length()!=2)throw new JSONException("Punkt WGS84");double x=a.getDouble(0),y=a.getDouble(1);if(!GpsGate.valid(x,y))throw new JSONException("Nieprawidłowy GPS");return new double[]{x,y};}
 private void load(String raw,boolean save)throws JSONException{load(raw,save,0);}
 private void load(String raw,boolean save,int stage)throws JSONException{
  AdventurePack parsed=AdventurePack.parse(raw);if(parsed.demo())throw new JSONException("Wymagany pakiet terenowy WGS84");
  JSONObject p=parsed.json();JSONArray ms=p.getJSONArray("missions");
  if(stage<0||stage>4)throw new JSONException("Nieprawidłowy etap");
  if(team!=null&&CameraMissions.has(p))throw new JSONException("Misje kamerowe wymagają trybu solo");
  if(save&&!getPreferences(0).edit().putString("pack",p.toString()).putInt("index",stage).commit())throw new JSONException("Nie można zapisać przygody");
  pack=p;missions=ms;engine.restore(stage);explorer="explorer".equals(p.optString("navigation"));
  title.setText(p.optString("title","Treasure Quest"));theme=QuestTheme.parse(getPreferences(0).getString("theme_override",p.optString("theme")));applyTheme();refresh();
 }
 private JSONObject mission()throws JSONException{return missions.getJSONObject(engine.stage());}
 private double[] target()throws JSONException{return point((engine.stage()<3?mission():pack.getJSONObject("treasure")).getJSONArray("location"));}
 private double radius(){try{return engine.stage()<3?mission().optDouble("radius_m",30):30;}catch(Exception e){return 30;}}
 private void showInventory(){new InventoryScreen(this,theme,pack,engine.stage()).show();}
 private void updateRadar(){if(map==null)return;boolean fix=false;double distance=Double.NaN,bearing=Double.NaN;try{if(pack!=null&&!engine.finished()&&active&&!home&&tracking&&last!=null&&last.hasAccuracy()&&GameHudState.usableFix(last.getLatitude(),last.getLongitude(),last.getAccuracy(),last.getElapsedRealtimeNanos()/1000000,now())){double[] t=target();distance=GpsGate.distance(last.getLatitude(),last.getLongitude(),t[0],t[1]);bearing=GpsGate.bearing(last.getLatitude(),last.getLongitude(),t[0],t[1]);fix=true;}}catch(Exception ignored){}map.update(theme,pack!=null,engine.stage(),fix,distance,bearing);}
 private void refresh(){
  shownArrival=engine.arrived(now());shownCamera=cameraFound();updateKeyTrack();progress.setText("Klucz "+Math.min(engine.stage(),3)+"/3 · "+(engine.finished()?"UKOŃCZONO":engine.stage()==3?"FINAŁ":"MISJA "+(engine.stage()+1)));
  boolean puzzle=pack!=null&&engine.arrived(now())&&!engine.finished(), found=engine.stage()<3&&cameraFound();String kind=CameraMissionRules.TEXT;
  try{if(puzzle&&engine.stage()<3)kind=CameraMissions.type(mission());}catch(Exception ignored){}
  GameHudState.Phase phase=GameHudState.phase(pack!=null,engine.stage(),puzzle,kind,found);
  boolean typing=phase==GameHudState.Phase.SOLVE,collect=phase==GameHudState.Phase.COLLECT;
  inventoryButton.setText("Plecak · "+GameHudState.keys(engine.stage())+"/3");
  missionHeading.setText(phase==GameHudState.Phase.SEARCH?"POSZUKIWANIE":phase==GameHudState.Phase.COLLECT?"PRZEDMIOT ODNALEZIONY":phase==GameHudState.Phase.TREASURE?"SKRZYNIA SKARBÓW":phase==GameHudState.Phase.COMPLETE?"WYPRAWA UKOŃCZONA":"DZIENNIK MISJI");
  if(gameHud!=null){
   gameHud.setGps(GameHudState.gpsLine(shownArrival,!engine.finished(),engine.finished()));
   gameHud.tick(engine,pack,kind,now());
  }
  if(puzzle&&gameHud!=null)gameHud.revealMission();
  answer.setVisibility(typing?View.VISIBLE:View.GONE);submit.setVisibility(puzzle&&(engine.stage()==3||typing||collect)?View.VISIBLE:View.GONE);
  hint.setVisibility(typing?View.VISIBLE:View.GONE);cameraButton.setVisibility(phase==GameHudState.Phase.SEARCH?View.VISIBLE:View.GONE);
  submit.setText(engine.stage()==3?"Otwórz wirtualną skrzynię":collect?"Zabierz przedmiot":"Sprawdź");
  try{
   if(puzzle&&engine.stage()<3&&!CameraMissionRules.TEXT.equals(kind)){
    JSONObject item=mission();quest.setText(found?item.getString("camera_clue")+"\n\n"+item.getString("q"):"Rozejrzyj się w pobliżu punktu. "+item.getString("q")+"\nZatrzymaj się w bezpiecznym miejscu i uruchom kamerę.");
   }else quest.setText(pack==null?"Wczytaj pakiet przygody.":engine.finished()?"Skarb zdobyty!":puzzle?(engine.stage()==3?"Dotarłeś do skarbu!":mission().getString("q")):"Idź do "+(engine.stage()==3?"skarbu":"punktu "+(engine.stage()+1))+". Zadanie odblokuje się po dotarciu.");
  }catch(Exception ignored){}
  updateRadar();syncMap();publishCompanion();if(pack!=null&&getPreferences(0).getInt("index",-1)!=engine.stage())getPreferences(0).edit().putInt("index",engine.stage()).apply();
 }
 private void clearCamera(){engine.clearCamera();}
 private long now(){return SystemClock.elapsedRealtime();}
 private boolean cameraFound(){try{return engine.found(CameraMissions.type(mission()),now());}catch(Exception e){return false;}}
 private void scanMission(){
  if(home||team!=null||engine.finished()||engine.stage()>=3)return;
  try{
   JSONObject item=mission();if(!engine.beginScan(CameraMissions.type(item),item.optString("camera_token"),now()))return;
   com.google.zxing.integration.android.IntentIntegrator scan=new com.google.zxing.integration.android.IntentIntegrator(this);
   scan.setDesiredBarcodeFormats(java.util.Collections.singletonList("QR_CODE")).setPrompt("Zatrzymaj się. Odszukaj znacznik zadania.").setBeepEnabled(false).setOrientationLocked(true);
   startActivityForResult(scan.createScanIntent(),17);
  }catch(Exception ex){engine.cancelScan();Toast.makeText(this,"Nie można uruchomić kamery.",Toast.LENGTH_SHORT).show();}
 }
 private void missionScanResult(int result,Intent data){
  if(result!=RESULT_OK||data==null||home||team!=null){engine.cancelScan();return;}
  if(!engine.acceptScan(data.getStringExtra("SCAN_RESULT"),now())){Toast.makeText(this,"Nieprawidłowy lub przedawniony znacznik.",Toast.LENGTH_SHORT).show();return;}
  // Camera Activity pauses GPS. Never complete here; require fresh dwell after resume.
  engine.revokeArrival();refresh();Toast.makeText(this,"Znacznik znaleziony. Potwierdź pozycję GPS, aby kontynuować.",Toast.LENGTH_LONG).show();
 }
 private void cameraSetup(){
  if(team!=null||pack==null){Toast.makeText(this,"Najpierw wczytaj przygodę GPS w trybie solo.",Toast.LENGTH_LONG).show();return;}
  new AlertDialog.Builder(this).setTitle("Znaczniki terenowe").setItems(new String[]{"Misja 1","Misja 2","Misja 3"},(d,w)->{
   try{
    JSONObject original=missions.getJSONObject(w);
    String[] choices={"Pokaż istniejący QR","Ustaw podpowiedź QR","Ustaw przedmiot QR","Zwykła zagadka"};
    new AlertDialog.Builder(this).setTitle("Misja "+(w+1)).setItems(choices,(x,y)->{
     if(y==0){showMissionMarker(original);return;}
     EditText input=new EditText(this);input.setHint("Treść podpowiedzi / nazwa przedmiotu");input.setText(original.optString("camera_clue",original.optString("hint")));input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(400)});
     AlertDialog.Builder confirm=new AlertDialog.Builder(this).setTitle("Zmień zadanie").setMessage("Zmiana zapisze pakiet i zresetuje postęp gry. Umieść znaczniki wyłącznie w bezpiecznych, dozwolonych miejscach.").setNegativeButton("Anuluj",null);
     if(y!=3)confirm.setView(input);
     confirm.setPositiveButton("Zapisz",(xx,yy)->{try{
      JSONObject changed=new JSONObject(pack.toString()),item=changed.getJSONArray("missions").getJSONObject(w);
      if(y==3){item.remove("task_type");item.remove("camera_token");item.remove("camera_clue");}
      else{item.put("task_type",y==1?CameraMissionRules.CLUE:CameraMissionRules.ITEM);item.put("camera_token","TQITEM:"+UUID.randomUUID().toString().replace("-",""));item.put("camera_clue",input.getText().toString().trim());}
      wanted=false;stop();load(changed.toString(),true);if(home)updateHomeCard();if(y!=3)showMissionMarker(missions.getJSONObject(w));
     }catch(Exception ex){Toast.makeText(this,"Nie zapisano: "+ex.getMessage(),Toast.LENGTH_LONG).show();}}).show();
    }).show();
   }catch(Exception ignored){}
  }).show();
 }
 private void showMissionMarker(JSONObject item){
  String token=item.optString("camera_token");if(!CameraMissionRules.token(token)){Toast.makeText(this,"Brak znacznika QR.",Toast.LENGTH_SHORT).show();return;}
  try{
   com.google.zxing.common.BitMatrix bits=new com.google.zxing.qrcode.QRCodeWriter().encode(token,com.google.zxing.BarcodeFormat.QR_CODE,420,420);
   int[] pixels=new int[420*420];for(int y=0;y<420;y++)for(int x=0;x<420;x++)pixels[y*420+x]=bits.get(x,y)?Color.BLACK:Color.WHITE;
   Bitmap image=Bitmap.createBitmap(pixels,420,420,Bitmap.Config.ARGB_8888);ImageView qr=new ImageView(this);qr.setImageBitmap(image);qr.setAdjustViewBounds(true);qr.setContentDescription("Znacznik misji QR");
   new AlertDialog.Builder(this).setTitle("Znacznik do wydruku").setMessage("Zapisz zrzut ekranu i wydrukuj kod. Możesz też wyświetlić go na drugim urządzeniu. Nie umieszczaj znaczników na cudzej własności bez zgody.").setView(qr).setPositiveButton("OK",null).show();
  }catch(Exception ex){Toast.makeText(this,"Nie można utworzyć QR.",Toast.LENGTH_SHORT).show();}
 }
 private String normalize(String s){return s.trim().replaceAll("\\s+"," ").toLowerCase(new Locale("pl","PL"));}
 private void solve(){
  if(!engine.arrived(now())||engine.finished()){refresh();return;}
  try{
   String type=engine.stage()==3?"final":CameraMissions.type(mission());
   boolean correct=engine.stage()==3||CameraMissionRules.ITEM.equals(type)||normalize(answer.getText().toString()).equals(normalize(mission().getString("a")));
   if(!correct){answer.setError("Spróbuj ponownie");audio.event(QuestEvents.Event.WRONG,engine.stage(),null,audioAllowed());return;}
   if(!engine.eligible(type,true,now())){refresh();return;}
   if(team!=null){if(!teamReady||!team.connected()){Toast.makeText(this,"Czekam na organizatora.",Toast.LENGTH_SHORT).show();return;}team.advance(engine.stage());status.setText("Synchronizacja drużyny…");return;}
   int previous=engine.stage();boolean reopen=returnToMap;if(!engine.complete(type,true,now()))return;
   answer.setText("");refresh();returnToMap=false;recordReward(previous,engine.stage());showReward(previous,reopen);
  }catch(Exception ignored){}
 }
 private boolean audioAllowed(){return pack!=null&&pack.optBoolean("audio",true);}
 private void speak(String s){if(audio!=null)audio.speak(s,audioAllowed());}
 private void showReward(int previous,boolean reopen){
  QuestEvents.Event event=QuestEvents.progress(previous,engine.stage());if(event==null||!active)return;
  if(fullMap!=null&&fullMap.isShowing())fullMap.dismiss();
  if(reward!=null){RewardScreen old=reward;reward=null;old.dismiss();}
  audio.event(event,engine.stage(),null,audioAllowed());final int stage=engine.stage();
  RewardScreen next=new RewardScreen(this,event,stage,audio.animation(),theme);reward=next;
  next.setOnDismissListener(d->{if(reward!=next)return;reward=null;if(active&&reopen&&engine.stage()==stage&&!engine.finished()&&!explorer&&!engine.arrived(now()))openMap();});
  next.show();
 }
 private void start(){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},15);return;}if(!lm.isProviderEnabled(LocationManager.GPS_PROVIDER)){status.setText("Włącz lokalizację GPS w ustawieniach Androida");wanted=false;return;}try{lm.requestLocationUpdates(LocationManager.GPS_PROVIDER,1000,0,this,Looper.getMainLooper());tracking=true;status.setText("Oczekiwanie na dokładny GPS…");}catch(Exception e){wanted=false;status.setText("GPS: "+e.getMessage());}}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==15){if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED&&wanted)start();else{wanted=false;status.setText("Wymagana dokładna lokalizacja (nie przybliżona)");}}}
 private void stop(){if(tracking)lm.removeUpdates(this);tracking=false;engine.revokeArrival();calibration.resetTrack();stablePoint=null;last=null;refresh();}
 @Override protected void onPause(){active=false;if(audio!=null)audio.foreground(false);if(reward!=null){RewardScreen old=reward;reward=null;old.dismiss();}if(fullMap!=null)fullMap.dismiss();super.onPause();stop();} @Override protected void onResume(){super.onResume();active=true;if(audio!=null)audio.foreground(true);if(wanted&&!tracking&&(!home||fieldWizard!=null))start();if(home)updateHomeCard();} @Override protected void onDestroy(){if(demoStudio!=null)demoStudio.dismiss();if(companion!=null){companion.close();companion=null;}leaveTeam();if(fieldWizard!=null)fieldWizard.dismiss();handler.removeCallbacks(tick);if(audio!=null)audio.close();super.onDestroy();}
 private Location asLocation(Location raw,GpsCalibration.Fix f){
  if(f==null)return null;Location l=new Location(raw);l.setLatitude(f.lat);l.setLongitude(f.lon);l.setAccuracy((float)f.accuracy);l.setElapsedRealtimeNanos(f.time*1000000);return l;
 }
 @Override public void onLocationChanged(Location l){
  if(!tracking)return;
  if(home&&(fieldWizard==null||!fieldWizard.isShowing()))return;
  long now=SystemClock.elapsedRealtime(),fix=l.getElapsedRealtimeNanos()/1000000;
  double a=l.hasAccuracy()?l.getAccuracy():Double.NaN,d=Double.NaN;
  GpsCalibration.Result filtered=calibration.add(new GpsCalibration.Fix(l.getLatitude(),l.getLongitude(),a,fix),now);
  last=asLocation(l,filtered.display);stablePoint=asLocation(l,calibration.stationaryFix(now));
  if(fieldWizard!=null&&fieldWizard.isShowing()){fieldWizard.updateFix();return;}
  String result="NO_MISSION";
  try{
   if(pack!=null&&!engine.finished()&&GpsGate.valid(l.getLatitude(),l.getLongitude()))d=GpsGate.distance(l.getLatitude(),l.getLongitude(),target()[0],target()[1]);
   if(!filtered.accepted()){
    if(filtered.quality!=GpsCalibration.Quality.DUPLICATE){engine.revokeArrival();refresh();}
    result=filtered.quality.name();status.setText("Szukam dokładnego sygnału GPS…");
   }else if(pack!=null&&!engine.finished()){
    double[] t=target();boolean was=engine.arrived(now);result=engine.sample(d,a,radius(),fix,now);
    status.setText("ARRIVED".equals(result)?"Jesteś w obszarze zadania": "OUTSIDE".equals(result)?"Podążaj do celu dostępnymi ścieżkami":"Ustalam pozycję · zatrzymaj się przy celu");
    if(was!=engine.arrived(now)){refresh();if(engine.arrived(now))audio.event(QuestEvents.Event.ARRIVAL,engine.stage(),engine.stage()<3?mission().getString("q"):"Dotarłeś do skarbu. Otwórz skrzynię.",audioAllowed());}
   }else status.setText(engine.finished()?"Wyprawa zakończona":"GPS gotowy");
  }catch(Exception e){status.setText("Błąd GPS");engine.revokeArrival();refresh();}
  if(log.length()<1000000)log.append(String.format(Locale.US,"%d,%d,%.2f,%.2f,%d,%s,%s\n",System.currentTimeMillis(),engine.stage(),a,d,now-fix,result,filtered.quality.name()));
  updateRadar();syncMap();
 }
 @Override public void onProviderDisabled(String s){engine.revokeArrival();calibration.resetTrack();stablePoint=null;last=null;status.setText("GPS wyłączony");refresh();} @Override public void onProviderEnabled(String s){} @Override public void onStatusChanged(String s,int a,Bundle b){}
}
