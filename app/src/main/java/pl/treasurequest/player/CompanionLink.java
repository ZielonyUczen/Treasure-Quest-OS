package pl.treasurequest.player;
import java.net.*;
import java.io.*;
import java.util.concurrent.*;
import android.os.SystemClock;
final class CompanionLink implements AutoCloseable {
 private final ServerSocket server;
 private final byte[] key=TeamWire.key();
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private volatile boolean closed;
 private volatile long lastPeer=-100000;
 private volatile Snapshot state=new Snapshot(0,0,0,0,0,0);
 private int seq;
 static final class Snapshot{
  final int stage,theme,flags,distance,bearing,sequence;final long time;
  Snapshot(int s,int t,int f,int d,int b,int q){stage=s;theme=t;flags=f;distance=d;bearing=b;sequence=q;time=SystemClock.elapsedRealtime();}
 }
 CompanionLink(String ip)throws IOException{
  if(!TeamSession.addresses().contains(ip))throw new IOException("Nieprawidłowy adres");
  server=new ServerSocket();server.bind(new InetSocketAddress(InetAddress.getByName(ip),0),4);worker.execute(this::serve);
 }
 String code(){return "TQ5:"+server.getInetAddress().getHostAddress()+":"+server.getLocalPort()+":"+CompanionWire.hex(key);}
 boolean connected(){return !closed&&SystemClock.elapsedRealtime()-lastPeer<5000;}
 void update(int stage,int theme,int flags,int distance,int bearing){state=new Snapshot(stage,theme,flags,distance,bearing,++seq);}
 private void serve(){
  while(!closed){try(Socket peer=server.accept()){
   peer.setSoTimeout(1800);if(!TeamWire.privateIp(peer.getInetAddress().getHostAddress()))continue;
   byte[] nonce=CompanionWire.readRequest(peer.getInputStream(),key);Snapshot s=state;
   int flags=SystemClock.elapsedRealtime()-s.time>3500?s.flags&~CompanionWire.GPS:s.flags;
   TeamWire.send(peer.getOutputStream(),key,(byte)4,CompanionWire.response(nonce,s.stage,s.theme,flags,s.distance,s.bearing,s.sequence));
   lastPeer=SystemClock.elapsedRealtime();
  }catch(Exception ignored){if(closed)return;}}
 }
 @Override public void close(){closed=true;try{server.close();}catch(IOException ignored){}worker.shutdownNow();}
}
