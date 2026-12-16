package pl.treasurequest.player;
import java.io.*;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class TeamWire {
 static final int LIMIT=1_100_000;
 static final SecureRandom RNG=new SecureRandom();
 static final class Code {
  final String ip;final int port;final byte[] key;
  Code(String ip,int port,byte[] key){if(!privateIp(ip)||port<1||port>65535||key.length!=32)throw new IllegalArgumentException("Invalid invitation");this.ip=ip;this.port=port;this.key=key.clone();}
  String text(){return "TQ6:"+ip+":"+port+":"+Base64.getUrlEncoder().withoutPadding().encodeToString(key);}
  static Code parse(String s){String[] p=s.trim().split(":",-1);if(p.length!=4||!p[0].equals("TQ6"))throw new IllegalArgumentException("Invalid invitation");return new Code(p[1],Integer.parseInt(p[2]),Base64.getUrlDecoder().decode(p[3]));}
 }
 static boolean privateIp(String ip){
  String[] p=ip.split("\\.",-1);if(p.length!=4)return false;int[] a=new int[4];
  try{for(int i=0;i<4;i++){a[i]=Integer.parseInt(p[i]);if(a[i]<0||a[i]>255||!Integer.toString(a[i]).equals(p[i]))return false;}}catch(NumberFormatException e){return false;}
  return a[0]==10||(a[0]==172&&a[1]>=16&&a[1]<=31)||(a[0]==192&&a[1]==168);
 }
 static byte[] key(){byte[] k=new byte[32];RNG.nextBytes(k);return k;}
 static void send(OutputStream out,byte[] key,byte direction,byte[] body)throws Exception{
  if(body.length>LIMIT-28)throw new IOException("Message too large");byte[] iv=new byte[12];RNG.nextBytes(iv);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));c.updateAAD(new byte[]{direction});
  byte[] enc=c.doFinal(body);DataOutputStream d=new DataOutputStream(out);d.writeInt(iv.length+enc.length);d.write(iv);d.write(enc);d.flush();
 }
 static byte[] receive(InputStream in,byte[] key,byte direction)throws Exception{
  DataInputStream d=new DataInputStream(in);int n=d.readInt();if(n<28||n>LIMIT)throw new IOException("Invalid frame");
  byte[] iv=new byte[12],enc=new byte[n-12];d.readFully(iv);d.readFully(enc);
  Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,new SecretKeySpec(key,"AES"),new GCMParameterSpec(128,iv));c.updateAAD(new byte[]{direction});return c.doFinal(enc);
 }
 static final class Progress {
  private int stage;Progress(int stage){if(stage<0||stage>4)throw new IllegalArgumentException();this.stage=stage;}
  synchronized int get(){return stage;}
  synchronized int advance(int expected){if(expected==stage&&stage<4)stage++;return stage;}
 }
}
