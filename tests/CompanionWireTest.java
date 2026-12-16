package pl.treasurequest.player;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Arrays;
public class CompanionWireTest {
 public static void main(String[] args)throws Exception{
  byte[] k=TeamWire.key(),n=new byte[16];Arrays.fill(n,(byte)42);
  ByteArrayOutputStream o=new ByteArrayOutputStream();TeamWire.send(o,k,(byte)3,n);
  if(!Arrays.equals(n,CompanionWire.readRequest(new ByteArrayInputStream(o.toByteArray()),k)))throw new AssertionError();
  byte[] p=CompanionWire.response(n,4,5,10,123,270,5);
  ByteBuffer b=ByteBuffer.wrap(p);b.position(16);
  if(!CompanionWire.nonceMatches(n,p)||b.get()!=4||b.get()!=5||b.get()!=10||b.get()!=0||b.getInt()!=123||b.getInt()!=270||b.getInt()!=5)throw new AssertionError();
  try{CompanionWire.readRequest(new ByteArrayInputStream(new byte[]{0,0,1,0}),k);throw new AssertionError();}catch(IOException expected){}
  System.out.println("PASS: companion frame and state");
 }
}
