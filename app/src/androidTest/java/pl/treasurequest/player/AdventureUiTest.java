package pl.treasurequest.player;

import android.content.Context;
import android.graphics.Bitmap;
import android.content.SharedPreferences;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import org.junit.runner.RunWith;
import org.json.*;
import java.io.*;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.*;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.*;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AdventureUiTest {
 private SharedPreferences prefs;
 @Before public void setup(){
  Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
  prefs=c.getSharedPreferences("MainActivity",Context.MODE_PRIVATE);
  assertTrue(prefs.edit().clear().commit());
 }
 @After public void cleanup(){prefs.edit().clear().commit();}
 private void awaitFocus(ActivityScenario<MainActivity> scenario,String name)throws Exception{
  long deadline=android.os.SystemClock.elapsedRealtime()+30000L;
  java.util.concurrent.atomic.AtomicBoolean focused=new java.util.concurrent.atomic.AtomicBoolean();
  while(android.os.SystemClock.elapsedRealtime()<deadline){
   scenario.onActivity(a->focused.set(a.hasWindowFocus()&&!a.getWindow().getDecorView().isLayoutRequested()));
   if(focused.get())return;
   android.os.SystemClock.sleep(250);
  }
  try{
   capture("focus-timeout-"+name);
   Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
   File dir=c.getExternalFilesDir("qa");
   if(dir!=null){
    dir.mkdirs();
    try(InputStream in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand("dumpsys window"));
        OutputStream out=new FileOutputStream(new File(dir,"window-focus-"+name+".txt"))){
     byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
    }
   }
  }catch(Exception diagnostic){android.util.Log.e("TQ-QA","Could not capture focus diagnostics",diagnostic);}
  fail("Activity did not gain stable window focus: "+name);
 }
 private void tap(String label){onView(withText(label)).inRoot(isDialog()).perform(scrollTo(),click());}
 private void enter(String value){onView(isAssignableFrom(android.widget.EditText.class)).inRoot(isDialog()).perform(scrollTo(),replaceText(value));closeSoftKeyboard();}
 private void capture(String name)throws Exception{
  Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();File dir=c.getExternalFilesDir("qa");
  if(dir==null)throw new IOException("Screenshot directory unavailable");dir.mkdirs();
  Bitmap bitmap=InstrumentationRegistry.getInstrumentation().getUiAutomation().takeScreenshot();
  assertNotNull(bitmap);try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));}finally{bitmap.recycle();}
 }
 @Test public void nativeDemoFullJourney()throws Exception{
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   awaitFocus(scenario,"demo-launch");
   onView(allOf(withText("Przygoda testowa"),isDescendantOfA(isAssignableFrom(QuestLauncher.class)))).perform(scrollTo(),click());
   capture("island");
   tap("Ekwipunek · 0/3");
   onView(withContentDescription("Rubinowy klucz, niezdobyte")).inRoot(isDialog()).perform(click());
   onView(withText("Ukończ misję 3, aby zdobyć ten klucz.")).inRoot(isDialog()).check(matches(isDisplayed()));
   capture("ruby");
   tap("Wróć do wyprawy");
   onView(withText("Ekwipunek · 0/3")).inRoot(isDialog()).check(matches(isDisplayed()));
   tap("Symuluj dojście do punktu");enter("błąd");tap("Sprawdź odpowiedź");
   onView(withText("Mam cztery nogi, ale nie chodzę. Co to jest?")).inRoot(isDialog()).perform(scrollTo()).check(matches(isDisplayed()));
   tap("Podpowiedź");onView(withText("Możesz przy mnie zjeść obiad.")).inRoot(isDialog()).perform(scrollTo()).check(matches(isDisplayed()));
   capture("demo-mission");enter("stół");tap("Sprawdź odpowiedź");
   tap("Symuluj dojście do punktu");enter("3");tap("Sprawdź odpowiedź");
   tap("Symuluj dojście do punktu");enter("zegar");tap("Sprawdź odpowiedź");
   tap("Symuluj dojście do skarbu");tap("Otwórz skarb");
   onView(withText("Skarb zdobyty!")).inRoot(isDialog()).perform(scrollTo()).check(matches(isDisplayed()));
   capture("demo-final");
   assertFalse(prefs.contains("pack"));assertEquals(0,prefs.getInt("index",0));
  }
 }
 @Test public void restoreFieldProgressAcrossRecreation()throws Exception{
  JSONObject draft=StudioDraft.template(QuestTheme.PIRATE,true);
  String[][] words={{"Pytanie","tak","Hint"},{"Pytanie","tak","Hint"},{"Pytanie","tak","Hint"}};
  JSONObject p=StudioDraft.build(draft,"Test terenowy",QuestTheme.PIRATE,"Łatwy","Fabuła",false,words,new String[]{"text","text","text"},new String[]{"","",""},new String[]{"","",""},new double[][]{{51.50,-.1},{51.501,-.1},{51.502,-.1},{51.503,-.1},{51.504,-.1}});
  assertTrue(prefs.edit().putString("pack",p.toString()).putInt("index",2).commit());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   awaitFocus(scenario,"field-launch");
   onView(allOf(withText("Klucz 2/3 · MISJA 3"),isDescendantOfA(isAssignableFrom(QuestLauncher.class)))).perform(scrollTo()).check(matches(isDisplayed()));
   scenario.recreate();
   awaitFocus(scenario,"field-recreate");
   onView(allOf(withText("Klucz 2/3 · MISJA 3"),isDescendantOfA(isAssignableFrom(QuestLauncher.class)))).perform(scrollTo()).check(matches(isDisplayed()));
   assertEquals(2,prefs.getInt("index",-1));capture("restored-launcher");
  }
 }
 @Test public void mapActionWidth(){
  assertTrue(MapScreen.splitActions(320,1f));
  assertTrue(MapScreen.splitActions(400,1.8f));
  assertFalse(MapScreen.splitActions(400,1f));
 }

 @Test public void inventoryLayout()throws Exception{
  JSONObject pack=StudioDraft.template(QuestTheme.PIRATE,true);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   awaitFocus(scenario,"inventory");
   scenario.onActivity(a->new InventoryScreen(a,QuestTheme.PIRATE,pack,2).show());
   onView(withText("Wróć do wyprawy")).inRoot(isDialog()).perform(scrollTo()).check(matches(isDisplayed()));
   onView(withText("Wróć do wyprawy")).inRoot(isDialog()).check((v,e)->{
    if(e!=null)throw e;
    android.widget.TextView label=(android.widget.TextView)v;
    assertTrue(label.getLayout().getHeight()<=label.getHeight()-label.getCompoundPaddingTop()-label.getCompoundPaddingBottom());
   });
   capture("inventory");
   androidx.test.espresso.Espresso.pressBack();

  }
 }
 @Test public void settingsShowsInstalledVersion()throws Exception{
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   awaitFocus(scenario,"settings-launch");
   onView(allOf(withText("Ustawienia"),isDescendantOfA(isAssignableFrom(QuestLauncher.class)))).perform(scrollTo(),click());
   androidx.test.espresso.Espresso.onData(org.hamcrest.Matchers.is("Informacje o wersji")).inRoot(isDialog()).perform(click());
   Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
   android.content.pm.PackageInfo info=context.getPackageManager().getPackageInfo(context.getPackageName(),0);
   onView(withText(org.hamcrest.Matchers.containsString("Wersja: "+info.versionName))).inRoot(isDialog()).check(matches(isDisplayed()));
   capture("settings-version");
   tap("OK");
  }
 }

 @Test public void screenManagerMaintainsSingleLauncherAndGameView(){
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(activity->{
    android.view.View game=new android.view.View(activity);
    ScreenManager manager=new ScreenManager(activity,game,action->{});
    assertEquals(1,manager.root().getChildCount());
    manager.showHome(QuestTheme.EXPLORER,"",0,false,"Tryb solo");
    assertEquals(android.view.View.GONE,game.getVisibility());
    assertEquals(2,manager.root().getChildCount());
    android.view.View first=manager.root().getChildAt(1);
    manager.showHome(QuestTheme.EXPLORER,"",0,false,"Tryb solo");
    assertSame(first,manager.root().getChildAt(1));
    manager.showHome(QuestTheme.EXPLORER,"",0,true,"Tryb solo");
    assertNotSame(first,manager.root().getChildAt(1));
    assertEquals(2,manager.root().getChildCount());
    manager.showGame();
    manager.showGame();
    assertEquals(android.view.View.VISIBLE,game.getVisibility());
    assertEquals(1,manager.root().getChildCount());
    manager.showHome(QuestTheme.PIRATE,"Test",2,true,"Tryb solo");
    assertEquals(2,manager.root().getChildCount());
   });
  }
 }

}
