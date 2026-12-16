package pl.treasurequest.player;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.Locale;
final class CompanionWire {
 static final int GPS=1, PACK=2, UNLOCKED=4, FINAL=8;
 static final int REQUEST=16, RESPONSE=32;
 static String hex(byte[] b){StringBuilder s=new StringBuilder();for(byte v:b)s.append(String.format(Locale.ROOT,"%02x",v&255));return s.toString();}
 static byte[] readRequest(InputStream input,byte[] key)throws Exception{
  DataInputStream d=new DataInputStream(input);int n=d.readInt();if(n!=REQUEST+28)throw new IOException("invalid frame");
  ByteArrayOutputStream b=new ByteArrayOutputStream();new DataOutputStream(b).writeInt(n);byte[] f=new byte[n];d.readFully(f);b.write(f);return TeamWire.receive(new ByteArrayInputStream(b.toByteArray()),key,(byte)3);
 }
 static byte[] response(byte[] nonce,int stage,int theme,int flags,int distance,int bearing,int sequence){
  if(nonce.length!=REQUEST||stage<0||stage>4||theme<0||theme>5||flags<0||flags>15||distance<0||bearing<0||bearing>=360)throw new IllegalArgumentException();
  return ByteBuffer.allocate(RESPONSE).put(nonce).put((byte)stage).put((byte)theme).put((byte)flags).put((byte)0).putInt(distance).putInt(bearing).putInt(sequence).array();
 }
 static boolean nonceMatches(byte[] expected,byte[] response){return response.length==RESPONSE&&expected.length==REQUEST&&Arrays.equals(expected,Arrays.copyOf(response,REQUEST));}
}
