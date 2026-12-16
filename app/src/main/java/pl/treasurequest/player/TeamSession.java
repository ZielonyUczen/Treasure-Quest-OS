package pl.treasurequest.player;

import android.os.Handler;
import android.os.Looper;
import org.json.JSONObject;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.io.IOException;

/** Trusted-family session. One host owns stage. No raw GPS or names leave the device. */
final class TeamSession implements AutoCloseable {
 interface Listener {void state(TeamSession s,int stage,int people);void error(TeamSession s,String message);void joined(TeamSession s,String pack,int stage);}
 private final Listener listener;
 private final Handler ui=new Handler(Looper.getMainLooper());
 private final ScheduledExecutorService client=Executors.newSingleThreadScheduledExecutor();
 private final ExecutorService server=Executors.newSingleThreadExecutor();
 private final String player=UUID.randomUUID().toString();
 private final Map<String,Long> members=new HashMap<>();
 private final TeamWire.Progress progress;
 private final String pack;
 private final ServerSocket socket;
 final TeamWire.Code code;
 final boolean host;
 private volatile boolean closed,connected;
 private volatile int pending=-1;
 private TeamSession(Listener l,TeamWire.Code code,ServerSocket socket,String pack,int stage){
  listener=l;this.code=code;this.socket=socket;this.pack=pack;host=socket!=null;progress=new TeamWire.Progress(stage);connected=host;
 }
 static List<String> addresses(){
  List<String> result=new ArrayList<>();
  try{Enumeration<NetworkInterface> all=NetworkInterface.getNetworkInterfaces();while(all.hasMoreElements()){
   NetworkInterface n=all.nextElement();if(!n.isUp()||n.isLoopback())continue;
   Enumeration<InetAddress> a=n.getInetAddresses();while(a.hasMoreElements()){String ip=a.nextElement().getHostAddress();if(ip!=null&&TeamWire.privateIp(ip)&&!result.contains(ip))result.add(ip);}
  }}catch(Exception ignored){}return result;
 }
 static TeamSession host(Listener l,String ip,String pack,int stage)throws Exception{
  if(!addresses().contains(ip))throw new IOException("Adres nie należy do telefonu");
  if(pack.getBytes(StandardCharsets.UTF_8).length>850000)throw new IOException("Pakiet za duży dla sesji");
  ServerSocket s=new ServerSocket();try{s.bind(new InetSocketAddress(InetAddress.getByName(ip),0),8);TeamSession t=new TeamSession(l,new TeamWire.Code(ip,s.getLocalPort(),TeamWire.key()),s,pack,stage);t.server.execute(t::serve);return t;}catch(Exception e){s.close();throw e;}
 }
 static TeamSession guest(Listener l,String invitation){return new TeamSession(l,TeamWire.Code.parse(invitation),null,null,0);}
 void startGuest(){if(host)return;client.scheduleWithFixedDelay(this::poll,0,2,TimeUnit.SECONDS);}
 boolean connected(){return connected&&!closed;}
 private void notifyState(int stage,int people){ui.post(()->{if(!closed)listener.state(this,stage,people);});}
 private void notifyError(String message){ui.post(()->{if(!closed)listener.error(this,message);});}
 private synchronized int people(){long now=System.nanoTime();members.entrySet().removeIf(e->now-e.getValue()>TimeUnit.SECONDS.toNanos(15));return 1+members.size();}
 private void serve(){
  while(!closed){try(Socket peer=socket.accept()){
   peer.setSoTimeout(2500);if(!TeamWire.privateIp(peer.getInetAddress().getHostAddress()))continue;
   JSONObject req=new JSONObject(new String(TeamWire.receive(peer.getInputStream(),code.key,(byte)1),StandardCharsets.UTF_8));
   String id=req.getString("player"),nonce=req.getString("nonce"),op=req.getString("op");
   UUID.fromString(id);UUID.fromString(nonce);
   if(!op.equals("join")&&!op.equals("poll")&&!op.equals("advance"))continue;
   int stage,people;
   synchronized(this){people();if(!members.containsKey(id)&&(!op.equals("join")||members.size()>=7))continue;
    members.put(id,System.nanoTime());stage=op.equals("advance")?progress.advance(req.getInt("stage")):progress.get();people=people();}
   JSONObject reply=new JSONObject().put("nonce",nonce).put("stage",stage).put("people",people);
   if(op.equals("join"))reply.put("pack",pack);
   TeamWire.send(peer.getOutputStream(),code.key,(byte)2,reply.toString().getBytes(StandardCharsets.UTF_8));notifyState(stage,people);
  }catch(Exception e){if(closed)return;}}
 }
 private boolean joined;
 private void poll(){
  if(closed)return;
  String nonce=UUID.randomUUID().toString();int expected=pending;
  String op=!joined?"join":expected>=0?"advance":"poll";
  try(Socket s=new Socket()){
   s.connect(new InetSocketAddress(code.ip,code.port),2500);s.setSoTimeout(4000);
   JSONObject q=new JSONObject().put("player",player).put("nonce",nonce).put("op",op).put("stage",expected);
   TeamWire.send(s.getOutputStream(),code.key,(byte)1,q.toString().getBytes(StandardCharsets.UTF_8));
   JSONObject r=new JSONObject(new String(TeamWire.receive(s.getInputStream(),code.key,(byte)2),StandardCharsets.UTF_8));
   if(!nonce.equals(r.getString("nonce")))throw new IOException("Invalid response");
   int stage=r.getInt("stage"),people=r.getInt("people");if(stage<0||stage>4||people<1||people>8)throw new IOException("Invalid state");
   if(!joined){String raw=r.getString("pack");joined=true;ui.post(()->{if(!closed)listener.joined(this,raw,stage);});}
   if(expected>=0&&stage>expected&&pending==expected)pending=-1;
   connected=true;notifyState(stage,people);
  }catch(Exception e){connected=false;joined=false;notifyError("Brak połączenia z organizatorem — ponawiam. Postęp jest wstrzymany.");}
 }
 void advance(int expected){
  if(closed||!connected||expected<0||expected>=4)return;
  if(host){int n=progress.advance(expected);notifyState(n,people());}
  else pending=expected;
 }
 @Override public void close(){closed=true;connected=false;try{if(socket!=null)socket.close();}catch(IOException ignored){}client.shutdownNow();server.shutdownNow();}
}
