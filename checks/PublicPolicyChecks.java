package org.lumalan.tv;
import org.lumalan.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import java.io.*;
import java.security.*;
public final class PublicPolicyChecks {
 static int count=0;
 static void check(String id,boolean ok){if(!ok)throw new AssertionError(id);System.out.println("PASS "+id);count++;}
 interface Action {void run()throws Exception;}
 static boolean rejects(Action action){try{action.run();return false;}catch(Exception e){return true;}}
 static byte[] digest(byte[] b)throws Exception{return MessageDigest.getInstance("SHA-256").digest(b);}
 public static void main(String[] args)throws Exception{
  check("L01",LocalAddress.parse("10.1.2.3")!=null);
  check("L02",LocalAddress.parse("172.16.0.3")!=null&&LocalAddress.parse("172.31.0.1")!=null);
  check("L03",LocalAddress.parse("192.168.3.2")!=null);
  check("L04",LocalAddress.parse("8.8.8.8")==null&&LocalAddress.parse("172.32.1.1")==null);
  check("L05",LocalAddress.parse("example.invalid")==null&&LocalAddress.parse("127.0.0.1")==null&&LocalAddress.parse("::1")==null);
  check("L06",LocalAddress.parse("010.0.0.1")==null&&LocalAddress.parse("10.0.0.256")==null);
  check("L07",LocalAddress.parse("10.0.0.1:8443")==null&&LocalAddress.parse("10.0.0.1@x")==null);
  check("L08",LocalAddress.peer("10.1.2.10",24,"10.1.2.11"));
  check("L09",!LocalAddress.peer("10.1.2.10",24,"10.1.3.11"));
  check("L10",!LocalAddress.peer("10.1.2.10",24,"10.1.2.0")&&!LocalAddress.peer("10.1.2.10",24,"10.1.2.255"));
  check("L11",!LocalAddress.peer("10.1.2.10",24,"10.1.2.10")&&!LocalAddress.peer("10.1.2.10",0,"10.1.2.11"));
  check("L12",rejects(()->LocalAddress.address("example.invalid")));
  check("P01",Protocol.purpose("files")&&Protocol.purpose("show_save")&&Protocol.purpose("control"));
  check("P02",!Protocol.purpose("show")&&!Protocol.purpose("shell")&&!Protocol.transferPurpose("control"));
  check("P03",Protocol.transfer("/secure/upload")&&Protocol.transfer("/secure/status"));
  check("P04",!Protocol.allowed("/secure/upload?x")&&!Protocol.allowed("/secure/control/up/"));
  check("P05",!Protocol.allowed("/k/24")&&!Protocol.allowed("/shell")&&!Protocol.allowed("/secure/video/start"));
  check("P06",Protocol.allowed("/secure/pair")&&Protocol.allowed("/secure/control/challenge")&&Protocol.control("/secure/control/toggle"));
  check("P07",Protocol.DISCOVERY_PORT==18080&&Protocol.TLS_PORT==18443&&Protocol.DISCOVERY_PORT!=8080&&Protocol.TLS_PORT!=8443);
  check("P08",Protocol.bindingMessage("nonce","10.1.2.11","pin").equals("LumaLAN TLS binding v1\nnonce\n10.1.2.11:18443\npin")&&!Protocol.bindingMessage("nonce","10.1.2.11","pin").contains(":8443"));
  check("P09",Protocol.discoveryAuthority("10.1.2.11").equals("10.1.2.11:18080")&&LocalAddress.parse("10.1.2.11:18080")==null&&LocalAddress.parse("10.1.2.11:18443")==null);
  AtomicLong time=new AtomicLong(10);
  PairApproval approval=new PairApproval(time::get);
  check("A01",!approval.active()&&rejects(()->approval.redeem("12345678")));
  check("A02",rejects(()->approval.open(Set.of("shell")))&&rejects(()->approval.open(Set.of())));
  String code=approval.open(Set.of("files"));check("A03",code.matches("[0-9]{8}")&&approval.active());
  check("A04",approval.redeem(code).equals(Set.of("files"))&&!approval.active());
  check("A05",rejects(()->approval.redeem(code)));
  String code2=approval.open(Set.of("show_save","control"));time.set(120010);
  check("A06",!approval.active()&&rejects(()->approval.redeem(code2)));
  String code3=approval.open(Set.of("files"));String wrong=code3.equals("00000000")?"11111111":"00000000";
  for(int i=0;i<4;i++)check("A07-"+i,rejects(()->approval.redeem(wrong))&&approval.active());
  check("A08",rejects(()->approval.redeem(wrong))&&!approval.active()&&rejects(()->approval.redeem(code3)));
  approval.open(Set.of("control"));approval.close();check("A09",!approval.active());
  ControlReplay replay=new ControlReplay(time::get);String owner=Secrets.random(32),other=Secrets.random(32);
  String challenge=replay.issue(owner,"up");
  check("C01",challenge.matches("[A-Za-z0-9_-]{32}")&&replay.issue(owner,"shell")==null);
  check("C02",!replay.consume(other,"up",challenge)&&!replay.consume(owner,"down",challenge));
  check("C03",replay.consume(owner,"up",challenge)&&!replay.consume(owner,"up",challenge));
  String expired=replay.issue(owner,"toggle");time.addAndGet(5000);check("C04",!replay.consume(owner,"toggle",expired));
  for(int i=0;i<64;i++)if(replay.issue(owner,"back")==null)throw new AssertionError("capacity");
  check("C05",replay.issue(owner,"back")==null);time.addAndGet(5000);check("C06",replay.issue(owner,"back")!=null);
  byte[] data=new byte[1024*1024+17];new Random(42).nextBytes(data);byte[] sha=digest(data);
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  check("F01",Arrays.equals(VerifiedStream.copy(new ByteArrayInputStream(data),out,data.length,n->{}),sha)&&Arrays.equals(data,out.toByteArray()));
  check("F02",rejects(()->VerifiedStream.copy(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length+1,n->{})));
  check("F03",rejects(()->VerifiedStream.copy(new ByteArrayInputStream(data),new ByteArrayOutputStream(),data.length,n->{throw new IOException();})));
  String hex=TransferLedger.hex(sha);
  check("F04",PublishedFileIntegrity.readback(new ByteArrayInputStream(out.toByteArray()),data.length,hex,n->{}).equals(hex));
  check("F05",rejects(()->PublishedFileIntegrity.readback(new ByteArrayInputStream(data),data.length-1,hex,n->{})));
  check("F06",rejects(()->PublishedFileIntegrity.readback(new ByteArrayInputStream(data),data.length+1,hex,n->{})));
  data[10]^=1;check("F07",rejects(()->PublishedFileIntegrity.readback(new ByteArrayInputStream(data),data.length,hex,n->{})));
  check("F08",PublishedFileIntegrity.allowedName("film.mp4","film (2).mp4")&&!PublishedFileIntegrity.allowedName("film.mp4","other.mp4"));
  check("F09",PublishedFileIntegrity.allowedName("film.mp4","film.mp4")&&!TransferLedger.safeName("../film.mp4"));
  DirectPendingState state=new DirectPendingState();check("D01",rejects(state::published));state.beginWrite();
  check("D02",rejects(state::beginWrite));state.written();check("D03",rejects(state::published));state.verified();state.published();
  check("D04",!state.abort()&&rejects(state::published));DirectPendingState cancelled=new DirectPendingState();check("D05",cancelled.abort()&&!cancelled.abort()&&rejects(cancelled::beginWrite));
  TransferLedger.Spec spec=new TransferLedger.Spec("a.mp4","video/mp4",4);TransferLedger ledger=new TransferLedger(owner,TransferLedger.Mode.SHOW_SAVE,List.of(spec),0,1000,4);
  String session=ledger.id(),token=ledger.tokens(owner,session,1).get("0");
  check("T01",rejects(()->ledger.begin(other,session,"0",token,4,2)));
  check("T02",rejects(()->ledger.begin(owner,session,"0",token,3,2)));
  check("T03",ledger.begin(owner,session,"0",token,4,2)==spec&&rejects(()->ledger.begin(owner,session,"0",token,4,2)));
  ledger.received(owner,session,"0",token,4,sha,3);check("T04",rejects(()->ledger.authorizeDisplay(owner,session,3)));
  ledger.verifyDigest(owner,session,"0",token,sha,4);ledger.markCommitted(owner,session,"0",token,"a (1).mp4");
  check("T05",ledger.receipt(owner,session,"0",token,5).name.equals("a (1).mp4"));
  check("T06",ledger.authorizeDisplay(owner,session,5).equals(List.of(spec))&&rejects(()->ledger.authorizeDisplay(owner,session,5)));
  check("T07",rejects(()->ledger.fail(owner,session,"0",token,6))&&rejects(()->ledger.receipt(other,session,"0",token,6)));
  TransferLedger only=new TransferLedger(owner,TransferLedger.Mode.FILES,List.of(new TransferLedger.Spec("zero.bin","application/octet-stream",0)),0,10,1);
  check("T08",rejects(()->only.authorizeDisplay(owner,only.id(),1))&&rejects(()->only.tokens(owner,only.id(),10)));
  check("T09",rejects(()->new TransferLedger(owner,TransferLedger.Mode.SHOW_SAVE,List.of(new TransferLedger.Spec("a.apk","application/octet-stream",1)),0,10,1)));
  System.out.println("TOTAL "+count);
 }
}
