package org.lumalan.tv;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** In-memory ledger for one approved TLS transfer session. Adapter owns actual IO, time and authentication. */
public final class TransferLedger {
    public enum Mode { FILES, SHOW, SHOW_SAVE }
    public enum State { WAITING, RECEIVING, RECEIVED, VERIFIED, PUBLISHED, ABORTED }
    private static final int MAX_FILES=100;
    private static final SecureRandom RAND=new SecureRandom();
    private final String session=secret(), owner;
    private final Mode mode;
    private final long expires;
    private final LinkedHashMap<String,Entry> entries=new LinkedHashMap<>();
    private boolean cancelled, displayStarted;
    public static final class Spec {
        public final String name,mime; public final long length;
        public Spec(String name,String mime,long length){this.name=name;this.mime=mime;this.length=length;}
    }
    private static final class Entry {
        final Spec spec; final String token=secret(); State state=State.WAITING;
        byte[] receivedHash; String savedName;
        Entry(Spec spec){this.spec=spec;}
    }
    static String secret(){byte[] b=new byte[32];RAND.nextBytes(b);return hex(b);}
    static String hex(byte[] b){StringBuilder s=new StringBuilder(b.length*2);for(byte x:b){s.append(Character.forDigit((x&255)>>>4,16));s.append(Character.forDigit(x&15,16));}return s.toString();}
    private static boolean equal(String a,String b){return a!=null&&b!=null&&MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8),b.getBytes(StandardCharsets.UTF_8));}
    static boolean safeName(String name){
        if(name==null||name.isEmpty()||name.length()>128||name.equals(".")||name.equals("..")||name.contains("/")||name.contains("\\")||name.indexOf(0)>=0)return false;
        for(int i=0;i<name.length();i++){char c=name.charAt(i);if(Character.isISOControl(c)||Character.getType(c)==Character.FORMAT)return false;}return true;
    }
    static boolean showMime(String mime){return Arrays.asList("image/jpeg","image/png","image/webp","image/gif","video/mp4","video/webm","video/3gpp","video/x-matroska").contains(mime);}
    public TransferLedger(String authenticatedOwner,Mode m,List<Spec> specs,long now,long ttl,long maxBytes){
        if(authenticatedOwner==null||authenticatedOwner.length()<32||m==null||specs==null||specs.isEmpty()||specs.size()>MAX_FILES||ttl<=0||maxBytes<0||now<0||now>Long.MAX_VALUE-ttl)throw new IllegalArgumentException();
        owner=authenticatedOwner;mode=m;expires=now+ttl;long remaining=maxBytes;int index=0;
        for(Spec s:specs){
            if(s==null||!safeName(s.name)||s.mime==null||s.mime.length()>100||!s.mime.matches("[A-Za-z0-9.+-]+/[A-Za-z0-9.+-]+")||s.length<0||s.length>remaining||m!=Mode.FILES&&!showMime(s.mime))throw new IllegalArgumentException();
            remaining-=s.length;entries.put(Integer.toString(index++),new Entry(s));
        }
    }
    public String id(){return session;}
    private void owner(String who,String supplied,long now){
        if(!equal(who,owner)||!equal(supplied,session)||now<0||now>=expires||cancelled)throw new IllegalStateException("unauthorized or expired");
    }
    public synchronized Map<String,String> tokens(String who,String supplied,long now){
        owner(who,supplied,now);LinkedHashMap<String,String> tokens=new LinkedHashMap<>();
        for(Map.Entry<String,Entry> e:entries.entrySet())tokens.put(e.getKey(),e.getValue().token);
        return Collections.unmodifiableMap(tokens);
    }
    private Entry item(String who,String supplied,String id,String token,long now){
        owner(who,supplied,now);Entry e=entries.get(id);
        if(e==null||!equal(token,e.token))throw new IllegalStateException("unauthorized file");return e;
    }
    private static void require(Entry e,State state){if(e.state!=state)throw new IllegalStateException("file transition/replay");}
    public synchronized Spec begin(String who,String supplied,String id,String token,long length,long now){
        Entry e=item(who,supplied,id,token,now);require(e,State.WAITING);
        if(length!=e.spec.length)throw new IllegalArgumentException("metadata length mismatch");
        e.state=State.RECEIVING;return e.spec;
    }
    public synchronized void received(String who,String supplied,String id,String token,long actualLength,byte[] actualHash,long now){
        Entry e=item(who,supplied,id,token,now);require(e,State.RECEIVING);
        if(actualLength!=e.spec.length||actualHash==null||actualHash.length!=32){e.state=State.ABORTED;throw new IllegalArgumentException("invalid body");}
        e.receivedHash=actualHash.clone();e.state=State.RECEIVED;
    }
    /** Receiver-provided actualHash MUST be computed locally from received bytes, not read from untrusted headers. */
    public synchronized void verifyDigest(String who,String supplied,String id,String token,byte[] senderHash,long now){
        Entry e=item(who,supplied,id,token,now);require(e,State.RECEIVED);
        if(senderHash==null||!MessageDigest.isEqual(e.receivedHash,senderHash)){e.receivedHash=null;e.state=State.ABORTED;throw new IllegalArgumentException("checksum mismatch");}
        e.state=State.VERIFIED;
    }
    /** Called only after successful real atomic publish; legacy SHOW stores verified media queue; SHOW_SAVE requires durable Downloads publication. */
    public synchronized void markPublished(String who,String supplied,String id,String token,long now){
        Entry e=item(who,supplied,id,token,now);mark(e,e.spec.name);
    }
    private static void mark(Entry e,String name){require(e,State.VERIFIED);e.savedName=name;e.state=State.PUBLISHED;}
    /** Adapter ONLY calls after the already-authorized commit has physically published.
     * A clock tick after atomic publish cannot erase the fact of publication. */
    synchronized void markCommitted(String who,String sessionId,String id,String token,String name){
        if(!equal(who,owner)||!equal(sessionId,session))throw new IllegalStateException();Entry e=entries.get(id);
        if(e==null||!equal(token,e.token))throw new IllegalStateException();mark(e,name);
    }
    static final class Receipt {
        final State state;final long length;final String hash,name;
        Receipt(Entry e){state=e.state;length=e.spec.length;hash=e.receivedHash==null?null:hex(e.receivedHash);name=e.savedName;}
    }
    synchronized Receipt receipt(String who,String sessionId,String id,String token,long now){
        if(!equal(who,owner)||!equal(sessionId,session)||now<0||now>=expires)throw new IllegalStateException();Entry e=entries.get(id);
        if(e==null||!equal(token,e.token))throw new IllegalStateException();return new Receipt(e);
    }
    synchronized Spec authorizedSpec(String who,String sessionId,String id,String token,long now){return item(who,sessionId,id,token,now).spec;}
    public synchronized void fail(String who,String supplied,String id,String token,long now){
        Entry e=item(who,supplied,id,token,now);
        if(e.state==State.PUBLISHED)throw new IllegalStateException("cannot retract published result");
        e.receivedHash=null;e.state=State.ABORTED;
    }
    /** One-shot ordered play authorization after all items published to a private verified media queue. */
    public synchronized List<Spec> authorizeDisplay(String who,String supplied,long now){
        owner(who,supplied,now);if(mode==Mode.FILES||displayStarted)throw new IllegalStateException("wrong mode or replay");
        List<Spec> order=new ArrayList<>();for(Entry e:entries.values()){require(e,State.PUBLISHED);order.add(e.spec);}
        displayStarted=true;return Collections.unmodifiableList(order);
    }
    public synchronized void cancel(String who,String supplied,long now){
        owner(who,supplied,now);cancelled=true;for(Entry e:entries.values())if(e.state!=State.PUBLISHED){e.receivedHash=null;e.state=State.ABORTED;}
    }
    public synchronized int publishedCount(String who,String supplied,long now){
        if(!equal(who,owner)||!equal(supplied,session)||now<0||now>=expires)throw new IllegalStateException();
        int n=0;for(Entry e:entries.values())if(e.state==State.PUBLISHED)n++;return n;
    }
}
