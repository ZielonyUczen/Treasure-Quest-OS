package pl.treasurequest.player;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import java.util.Locale;
import java.util.Set;

/** Device-local Polish TTS and short synthesized effects. No audio downloads. */
final class QuestAudio implements AutoCloseable {
 private final Activity host;
 private final SharedPreferences prefs;
 private final Handler h=new Handler(Looper.getMainLooper());
 private TextToSpeech tts;
 private ToneGenerator tones;
 private boolean ready,closed,foreground=true;
 QuestAudio(Activity host){
  this.host=host;prefs=host.getSharedPreferences("quest-audio",0);
  tts=new TextToSpeech(host,result->new Handler(Looper.getMainLooper()).post(()->init(result)));
 }
 private void init(int result){
  if(closed||tts==null||result!=TextToSpeech.SUCCESS)return;
  Set<Voice> voices=tts.getVoices();Voice best=null;
  if(voices!=null)for(Voice v:voices){
   if(!"pl".equals(v.getLocale().getLanguage())||v.isNetworkConnectionRequired()||(v.getFeatures()!=null&&v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)))continue;
   if(best==null||v.getQuality()>best.getQuality())best=v;
  }
  if(best==null)return;
  ready=tts.setVoice(best)==TextToSpeech.SUCCESS;
  if(ready){tts.setSpeechRate(.92f);tts.setPitch(1f);tts.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());}
 }
 boolean animation(){return prefs.getBoolean("animation",true);}
 private boolean narration(){return prefs.getBoolean("narrator",true);}
 private boolean effects(){return prefs.getBoolean("effects",true);}
 void settings(){
  boolean[] checked={narration(),effects(),animation()};
  new AlertDialog.Builder(host).setTitle("Audio i animacje")
   .setMultiChoiceItems(new String[]{"Polski narrator (offline)","Efekty dźwiękowe","Animacje nagród"},checked,(d,w,c)->checked[w]=c)
   .setNeutralButton("Stan głosu",(d,w)->new AlertDialog.Builder(host).setMessage(ready?"Polski głos lokalny dostępny.":"Brak polskiego głosu offline. Pobierz polski pakiet syntezy mowy w ustawieniach Androida i uruchom aplikację ponownie. Tekst pozostaje dostępny.").setPositiveButton("OK",null).show())
   .setNegativeButton("Anuluj",null).setPositiveButton("Zapisz",(d,w)->{prefs.edit().putBoolean("narrator",checked[0]).putBoolean("effects",checked[1]).putBoolean("animation",checked[2]).apply();stop();}).show();
 }
 void speak(String text,boolean allowed){
  if(!closed&&foreground&&allowed&&narration()&&ready&&tts!=null&&text!=null&&!text.isEmpty())tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"quest");
 }
 void event(QuestEvents.Event event,int stage,String extra,boolean allowed){
  stop();if(!allowed||closed||!foreground)return;
  int[] sequence;
  switch(event){
   case START:sequence=new int[]{ToneGenerator.TONE_PROP_BEEP,ToneGenerator.TONE_PROP_ACK};break;
   case ARRIVAL:sequence=new int[]{ToneGenerator.TONE_PROP_BEEP2};break;
   case WRONG:sequence=new int[]{ToneGenerator.TONE_PROP_NACK};break;
   case KEY:sequence=new int[]{ToneGenerator.TONE_PROP_BEEP,ToneGenerator.TONE_PROP_BEEP2,ToneGenerator.TONE_PROP_ACK};break;
   case FINAL:sequence=new int[]{ToneGenerator.TONE_PROP_BEEP,ToneGenerator.TONE_PROP_BEEP2,ToneGenerator.TONE_PROP_ACK,ToneGenerator.TONE_PROP_ACK};break;
   default:sequence=new int[0];
  }
  int delay=0;
  if(effects()){
   try{if(tones==null)tones=new ToneGenerator(AudioManager.STREAM_MUSIC,35);
    for(int tone:sequence){final int t=tone;h.postDelayed(()->{if(!closed&&foreground&&tones!=null)tones.startTone(t,140);},delay);delay+=190;}
   }catch(RuntimeException ignored){}
  }
  String phrase=QuestEvents.narration(event,stage)+(extra==null||extra.isEmpty()?"":" "+extra);
  if(event==QuestEvents.Event.ARRIVAL&&extra!=null&&extra.length()>1000)phrase=QuestEvents.narration(event,stage)+" Przeczytaj zagadkę na ekranie.";
  final String words=phrase;h.postDelayed(()->speak(words,true),delay);
 }
 void stop(){h.removeCallbacksAndMessages(null);if(tts!=null)tts.stop();if(tones!=null)tones.stopTone();}
 void foreground(boolean active){foreground=active;if(!active)stop();}
 @Override public void close(){closed=true;stop();if(tts!=null){tts.shutdown();tts=null;}if(tones!=null){tones.release();tones=null;}}
}
