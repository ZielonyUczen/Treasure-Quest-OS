package pl.treasurequest.player;
import java.io.*;
import java.util.Arrays;
public class TeamWireTest {
 static int n;
 static void check(boolean b){if(!b)throw new AssertionError("team "+(n+1));n++;}
 public static void main(String[] args)throws Exception{
  byte[] k=TeamWire.key(),p={1,2,3};TeamWire.Code c=new TeamWire.Code("192.168.43.1",12345,k);
  TeamWire.Code d=TeamWire.Code.parse(c.text());check(Arrays.equals(k,d.key));check(d.port==12345);check(d.ip.equals(c.ip));
  check(TeamWire.privateIp("10.0.0.1"));check(TeamWire.privateIp("172.31.0.1"));check(!TeamWire.privateIp("172.32.0.1"));check(!TeamWire.privateIp("8.8.8.8"));check(!TeamWire.privateIp("127.0.0.1"));check(!TeamWire.privateIp("192.168.01.1"));
  ByteArrayOutputStream o=new ByteArrayOutputStream();TeamWire.send(o,k,(byte)1,p);byte[] frame=o.toByteArray();check(Arrays.equals(p,TeamWire.receive(new ByteArrayInputStream(frame),k,(byte)1)));
  try{TeamWire.receive(new ByteArrayInputStream(frame),k,(byte)2);throw new AssertionError();}catch(javax.crypto.AEADBadTagException e){n++;}
  frame[frame.length-1]^=1;try{TeamWire.receive(new ByteArrayInputStream(frame),k,(byte)1);throw new AssertionError();}catch(javax.crypto.AEADBadTagException e){n++;}
  TeamWire.Progress s=new TeamWire.Progress(0);check(s.advance(0)==1);check(s.advance(0)==1);check(s.advance(3)==1);check(s.advance(1)==2);check(s.advance(2)==3);check(s.advance(3)==4);check(s.advance(4)==4);
  System.out.println("PASS: "+n+" team protocol assertions");
 }
}
