package org.lumalan.tv;
import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import java.io.*;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.*;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Transfer-only routes reached from a successfully handshaken TLS socket. */
final class SecureQueue {
    static final long MAX_TOTAL=3L*1024*1024*1024,MAX_ITEM=2L*1024*1024*1024,MAX_IMAGE=24L*1024*1024,SPACE=128L*1024*1024;
    private static volatile Session current;
    private static final java.util.concurrent.ConcurrentHashMap<String,Session> retained=new java.util.concurrent.ConcurrentHashMap<>();
    private static final int MAX_RECEIPTS=64;
    private static final java.util.concurrent.ScheduledExecutorService expiryWorker=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    static synchronized void initialize(Context ctx)throws IOException{}
    static synchronized void shutdown(){if(current!=null){current.close();current=null;}retained.clear();}
    static long now(){return SystemClock.elapsedRealtime();}
    private static final class Session {
        final String owner,purpose,request; final long expiry;
        final TransferLedger book;
        final java.util.List<TransferLedger.Spec> specs;
        final FileReceive.PendingDownload[] pending;final FileReceive.SavedVideo[] published;final java.util.concurrent.atomic.AtomicLongArray uploadMillis; Socket upload; volatile boolean closed;
        volatile boolean completionAttempted,completionRunning;volatile JSONObject completionResult;volatile String completionFailure;
        Session(String owner,String purpose,long expiry,List<TransferLedger.Spec> specs,String request)throws IOException{
            this.owner=owner;this.purpose=purpose;this.request=request;this.expiry=expiry;this.specs=specs;
            book=new TransferLedger(owner,TransferPurpose.SHOW_SAVE.equals(purpose)?TransferLedger.Mode.SHOW_SAVE:TransferLedger.Mode.FILES,specs,now(),Math.max(1,expiry-now()),MAX_TOTAL);
            pending=new FileReceive.PendingDownload[specs.size()];published=new FileReceive.SavedVideo[specs.size()];uploadMillis=new java.util.concurrent.atomic.AtomicLongArray(specs.size());
        }
        synchronized void close(){closed=true;if(upload!=null)try{upload.close();}catch(Exception ignored){} for(FileReceive.PendingDownload item:pending)if(item!=null)item.abort();Arrays.fill(pending,null);}
    }
    private static final class Headers {
        final Map<String,String> h=new HashMap<>();final long size;
        Headers(InputStream in)throws IOException{
            int count=0;
            while(true){String line=FileReceive.readLine(in,4096);count+=line.length()+2;if(count>16384||h.size()>40)throw new IOException("invalid_headers");if(line.isEmpty())break;
                int colon=line.indexOf(':');if(colon<1||!line.substring(0,colon).matches("[A-Za-z0-9-]+"))throw new IOException("invalid_headers");
                String key=line.substring(0,colon).toLowerCase(Locale.ROOT);if(h.put(key,line.substring(colon+1).trim())!=null)throw new IOException("duplicate_header");
            }
            if(h.containsKey("transfer-encoding")||h.containsKey("expect"))throw new IOException("invalid_framing");
            String len=h.get("content-length");if(len==null)size=0;else{if(!len.matches("[0-9]{1,19}"))throw new IOException("invalid_length");try{size=Long.parseLong(len);}catch(Exception e){throw new IOException("invalid_length");}}
        }
        String get(String key){return h.get(key);}
        JSONObject json(InputStream in)throws Exception{
            if(size<1||size>65536)throw new IOException("invalid_json_length");
            byte[] b=new byte[(int)size];int off=0;while(off<b.length){int n=in.read(b,off,b.length-off);if(n<0)throw new EOFException();off+=n;}
            return new JSONObject(new String(b,StandardCharsets.UTF_8));
        }
    }
    static synchronized Session prepare(String owner,String purpose,long expires,List<TransferLedger.Spec> specs,String request)throws Exception{
        prune();
        if(request!=null)for(Session previous:retained.values())if(request.equals(previous.request)&&owner.equals(previous.owner)&&purpose.equals(previous.purpose))throw new IOException("request_replay");
        if(current!=null){if(current.expiry>now()&&!current.closed)throw new IOException("busy");current.close();current=null;}
        if(retained.size()>=MAX_RECEIPTS)throw new IOException("receipt_capacity");
        long sum=0;
        for(TransferLedger.Spec s:specs){
            long max=TransferPurpose.displays(purpose)&&s.mime.startsWith("image/")?MAX_IMAGE:MAX_ITEM;
            if(s.length<0||s.length>max||s.length>MAX_TOTAL-sum||TransferPurpose.displays(purpose)&&s.length==0)throw new IOException("invalid_item_size");
            sum+=s.length;
        }
        if(android.os.Environment.getExternalStorageDirectory().getUsableSpace()<sum+SPACE)throw new IOException("insufficient_space");
        final Session created=new Session(owner,purpose,expires,specs,request);current=created;retained.put(created.book.id(),created);
        expiryWorker.schedule(()->{
            synchronized(SecureQueue.class){if(current==created){created.close();current=null;}retained.remove(created.book.id());}
        },Math.max(1,expires-now()),java.util.concurrent.TimeUnit.MILLISECONDS);
        return created;
    }
    private static void prune(){Iterator<Session> i=retained.values().iterator();while(i.hasNext()){Session s=i.next();if(now()>=s.expiry){s.close();if(current==s)current=null;i.remove();}}}
    private static synchronized Session session(String owner,String purpose,String id)throws IOException{
        prune();Session s=retained.get(id);
        if(s==null||now()>=s.expiry||!s.owner.equals(owner)||!s.purpose.equals(purpose))throw new IOException("session_unavailable");return s;
    }
    /** Read-only lookup does not wait for the mutation lock during disk fsync. */
    private static Session receiptSession(String owner,String purpose,String id)throws IOException{
        if(id==null)throw new IOException("session_unavailable");Session s=retained.get(id);
        if(s==null||now()>=s.expiry||!s.owner.equals(owner)||!s.purpose.equals(purpose))throw new IOException("session_unavailable");return s;
    }
    private static synchronized void release(Session s){if(current==s){s.close();current=null;}}
    private static JSONObject receipt(Session s,String item,String token)throws Exception{
        // Ledger snapshot is authenticated and synchronized only for a brief
        // metadata read. VERIFIED never means PUBLISHED; the adapter marks
        // PUBLISHED only after the existing durable Downloads commit.
        TransferLedger.Receipt r=s.book.receipt(s.owner,s.book.id(),item,token,now());
        JSONObject j=ok().put("state",r.state.name().toLowerCase(Locale.ROOT)).put("length",r.length);
        if(r.hash!=null)j.put("sha256",r.hash);if(r.name!=null)j.put("name",r.name);long duration=s.uploadMillis.get(index(item,s.pending.length));if(duration>0&&r.hash!=null)j.put("uploadMillis",duration);
        j.put("completion",s.completionResult!=null?"done":s.completionRunning?"pending":s.completionAttempted?"unconfirmed":"not_started");if(s.completionFailure!=null)j.put("displayFailure",s.completionFailure);return j;
    }
    private static Session findPrepared(String owner,String purpose,String request)throws IOException{
        if(request==null||!request.matches("[a-f0-9]{64}"))throw new IOException("invalid_request");
        for(Session s:retained.values())if(!s.closed&&now()<s.expiry&&s.owner.equals(owner)&&s.purpose.equals(purpose)&&request.equals(s.request))return s;
        throw new IOException("session_unavailable");
    }
    private static JSONObject prepared(Session s)throws Exception{if(s.closed)throw new IOException("session_unavailable");return ok().put("session",s.book.id()).put("tokens",new JSONObject(s.book.tokens(s.owner,s.book.id(),now())));}
    private static JSONObject ok()throws JSONException{return new JSONObject().put("ok",true);}
    static void handle(Context ctx,Socket socket,InputStream in,String method,String route)throws Exception{
        JSONObject result=null;String status="200 OK";
        try{
            if(!method.equals("POST")||!org.lumalan.net.Protocol.transfer(route)||!SecureTlsServer.local(socket))throw new IOException("post_required");
            Headers h=new Headers(in);
            String owner=h.get("authorization"),purpose=h.get("x-purpose");
            if(!TransferPurpose.valid(purpose)||!SecureTlsServer.valid(socket.getInetAddress(),purpose,owner)){SecureTlsServer.respond(socket,"401 Unauthorized",new JSONObject().put("ok",false));return;}
            long expiry=MediaPlaylist.secureGrant(socket,owner,purpose);
            if(route.equals("/secure/session")){
                if(h.size!=0)throw new IOException("unexpected_body");result=ok();
            }else if(route.equals("/secure/prepare")){
                JSONObject input=h.json(in);String request=input.optString("request",null);if(request==null||!request.matches("[a-f0-9]{64}"))throw new IOException("invalid_request");JSONArray items=input.getJSONArray("items");if(items.length()<1||items.length()>(TransferPurpose.SHOW_SAVE.equals(purpose)?32:50))throw new IOException("invalid_count");
                if(TransferPurpose.downloads(purpose)&&Build.VERSION.SDK_INT<29)throw new IOException("unsupported");
                List<TransferLedger.Spec> specs=new ArrayList<>();
                for(int n=0;n<items.length();n++){JSONObject item=items.getJSONObject(n);specs.add(new TransferLedger.Spec(item.getString("name"),item.getString("mime"),item.getLong("length")));}
                Session s=prepare(owner,purpose,expiry,specs,request);result=prepared(s);
            }else if(route.equals("/secure/prepare-status")){
                String request=h.json(in).getString("request");result=prepared(findPrepared(owner,purpose,request));
            }else{
                String id=h.get("x-session"),item=h.get("x-file"),token=h.get("x-file-token");
                Session s=route.equals("/secure/status")?receiptSession(owner,purpose,id):session(owner,purpose,id);
                switch(route){
                    case "/secure/status":result=receipt(s,item,token);break;
                    case "/secure/upload":result=receive(ctx,socket,in,h,s,item,token);break;
                    case "/secure/commit":result=commit(ctx,socket,h,s,item,token,in);break;
                    case "/secure/cancel":synchronized(s){if(!s.closed)s.book.cancel(owner,id,now());int sent=s.book.publishedCount(owner,id,now());result=ok().put("completed",sent);}release(s);break;
                    case "/secure/complete":
                        synchronized(s){
                            if(s.completionResult!=null){result=s.completionResult;break;}
                            if(s.closed||s.completionAttempted||s.book.publishedCount(owner,id,now())!=s.specs.size())throw new IOException("incomplete");
                            s.completionAttempted=true;s.completionRunning=true;
                            try{if(TransferPurpose.SHOW_SAVE.equals(purpose)){
                                s.book.authorizeDisplay(owner,id,now());
                                result=MediaPlaylist.playPublished(ctx,socket,owner,Arrays.asList(s.published),s.specs);
                            }else result=ok().put("completed",s.specs.size());
                            s.completionResult=result;
                            }catch(Exception displayFailure){if(TransferPurpose.SHOW_SAVE.equals(purpose)){
                                String reason=displayFailure.getMessage();
                                s.completionFailure="unsupported_or_corrupt_video".equals(reason)?"unsupported_or_corrupt_video":"published_media_unavailable".equals(reason)?"published_media_unavailable":"display_not_confirmed";
                            }throw displayFailure;}finally{s.completionRunning=false;}
                        }
                        release(s);break;
                    default:throw new IOException("route_not_found");
                }
            }
        }catch(Exception e){status="400 Bad Request";result=new JSONObject().put("ok",false).put("error","secure_transfer_failed");}
        SecureTlsServer.respond(socket,status,result);
    }
    private static int index(String item,int max)throws IOException{
        if(item==null||!item.matches("0|[1-9][0-9]?"))throw new IOException("invalid_index");
        int n=Integer.parseInt(item);if(n>=max)throw new IOException("invalid_index");return n;
    }
    private static JSONObject receive(Context ctx,Socket socket,InputStream in,Headers h,Session s,String item,String token)throws Exception{
        if(!"application/octet-stream".equalsIgnoreCase(h.get("content-type")))throw new IOException("invalid_content_type");
        int i=index(item,s.pending.length);FileReceive.PendingDownload pending=null;
        synchronized(s){if(s.closed||s.upload!=null)throw new IOException("upload_busy");s.book.begin(s.owner,s.book.id(),item,token,h.size,now());s.upload=socket;}
        boolean stored=false;
        try{
            String name=FileReceive.sanitizeName(s.specs.get(i).name);
            pending=FileReceive.beginDirectDownload(ctx,name,s.specs.get(i).mime,h.size);
            synchronized(s){if(s.closed)throw new IOException("cancelled");s.pending[i]=pending;}
            final FileReceive.PendingDownload destination=pending;long start=SystemClock.elapsedRealtime();
            VerifiedStream.FlowGuard guard=new VerifiedStream.FlowGuard(){
                private int timeout=-1;private long checked;
                private void valid(boolean force)throws IOException{long tick=now(),time=s.expiry-tick;if(time<=0||s.closed)throw new IOException("expired or cancelled");if(force||tick-checked>=1000){if(!SecureTlsServer.local(socket)||!MediaPlaylist.secureGrantStillValid(socket.getInetAddress(),s.owner,s.purpose))throw new IOException("grant_or_LAN_changed");checked=tick;}}
                public void beforeRead(int next)throws IOException{valid(false);int target=(int)Math.min(s.expiry-now(),15000);if(target<=0)throw new IOException("expired");if(timeout!=target){socket.setSoTimeout(target);timeout=target;}}
                public void beforeWrite(int next)throws IOException{valid(false);if(destination.usableSpace()<SPACE+next)throw new IOException("insufficient_space");}
                public void complete()throws IOException{valid(true);}
            };
            byte[] digest=pending.writeFrom(in,guard);long duration=Math.max(1,SystemClock.elapsedRealtime()-start);
            synchronized(s){if(s.closed)throw new IOException("cancelled");s.uploadMillis.set(i,duration);s.book.received(s.owner,s.book.id(),item,token,h.size,digest,now());stored=true;}
            return ok().put("sha256",TransferLedger.hex(digest)).put("uploadMillis",duration);
        }finally{synchronized(s){if(s.upload==socket)s.upload=null;if(!stored){if(pending!=null)pending.abort();if(s.pending[i]==pending)s.pending[i]=null;try{s.book.fail(s.owner,s.book.id(),item,token,now());}catch(Exception ignored){}}}}
    }
    private static byte[] bytes(String value)throws IOException{
        if(value==null||!value.matches("[0-9a-f]{64}"))throw new IOException("invalid_hash");
        byte[] b=new byte[32];for(int i=0;i<32;i++)b[i]=(byte)Integer.parseInt(value.substring(i*2,i*2+2),16);return b;
    }
    private static JSONObject commit(Context ctx,Socket socket,Headers h,Session s,String item,String token,InputStream in)throws Exception{
        byte[] expected=bytes(h.json(in).getString("sha256"));int i=index(item,s.pending.length);
        synchronized(s){
            TransferLedger.Receipt previous=s.book.receipt(s.owner,s.book.id(),item,token,now());
            if(previous.state==TransferLedger.State.PUBLISHED){if(!TransferLedger.hex(expected).equals(previous.hash))throw new IOException("checksum_mismatch");return receipt(s,item,token);}
            FileReceive.PendingDownload pending=s.pending[i];if(s.closed||pending==null)throw new IOException("missing_item");
            boolean yes=false;
            try{
                s.book.verifyDigest(s.owner,s.book.id(),item,token,expected,now());
                final long exactLength=s.specs.get(i).length;
                FileReceive.SavedVideo published=pending.publish(TransferLedger.hex(expected),new FileReceive.VideoCommit(){
                    public void progress(long done)throws IOException{if(now()>=s.expiry||s.closed)throw new IOException("expired");}
                    public void verify(String digest,long length)throws IOException{if(length!=exactLength||!TransferLedger.hex(expected).equals(digest)||!SecureTlsServer.local(socket)||!MediaPlaylist.secureGrantStillValid(socket.getInetAddress(),s.owner,s.purpose))throw new IOException("destination_hash_or_grant");}
                });
                s.published[i]=published;s.book.markCommitted(s.owner,s.book.id(),item,token,published.name);yes=true;s.pending[i]=null;
                return receipt(s,item,token);
            }finally{if(!yes){pending.abort();s.pending[i]=null;try{s.book.fail(s.owner,s.book.id(),item,token,now());}catch(Exception ignored){}}}
        }
    }
}
