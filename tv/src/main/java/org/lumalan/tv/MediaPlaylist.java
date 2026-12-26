package org.lumalan.tv;
import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.net.Uri;
import android.os.*;
import org.json.JSONObject;
import org.lumalan.net.*;
import java.io.IOException;
import java.net.*;
import java.util.List;
import java.util.concurrent.*;
final class MediaPlaylist {
    private static final Object LOCK=new Object();private static final Handler UI=new Handler(Looper.getMainLooper());
    private static Session active;
    static final class Item { final String mime;final Uri publishedUri;Item(String mime,Uri uri){this.mime=mime;this.publishedUri=uri;} }
    private static final class Session {final String id=Secrets.random(16);final Item[] items;final CountDownLatch firstFrame=new CountDownLatch(1);volatile boolean ready;PlaylistActivity screen;Session(Item[] items){this.items=items;}}
    static long secureGrant(Socket s,String header,String mode)throws IOException{if(!TransferPurpose.valid(mode)||!SecureTlsServer.local(s)||!SecureTlsServer.valid(s.getInetAddress(),mode,header))throw new IOException("authorization_required");return SystemClock.elapsedRealtime()+30*60_000L;}
    static boolean secureGrantStillValid(InetAddress peer,String header,String mode){return TransferPurpose.valid(mode)&&SecureTlsServer.valid(peer,mode,header);}
    static JSONObject playPublished(Context ctx,Socket socket,String header,List<FileReceive.SavedVideo> saved,List<TransferLedger.Spec> specs)throws Exception{
        secureGrant(socket,header,TransferPurpose.SHOW_SAVE);
        if(saved.size()!=specs.size()||saved.isEmpty()||saved.size()>32)throw new IOException("invalid_selection");
        Item[] items=new Item[saved.size()];long sum=0;
        for(int i=0;i<items.length;i++){TransferLedger.Spec spec=specs.get(i);FileReceive.SavedVideo file=saved.get(i);long cap=spec.mime.startsWith("image/")?24L*1024*1024:2L*1024*1024*1024;if(!TransferLedger.showMime(spec.mime)||file==null||spec.length<1||spec.length>cap||spec.length>3L*1024*1024*1024-sum)throw new IOException("invalid_verified_file");FileReceive.validatePublishedMedia(ctx.getContentResolver(),file,spec.length);if(spec.mime.startsWith("video/"))FileReceive.validateVideoMetadata(ctx,file);items[i]=new Item(spec.mime,file.uri);sum+=spec.length;}
        Session session=new Session(items);synchronized(LOCK){if(active!=null||Main.visible()==null)throw new IOException("display_not_confirmed");active=session;}
        final long deadline=SystemClock.elapsedRealtime()+8000;if(!UI.post(()->{Main screen=Main.visible();if(SystemClock.elapsedRealtime()>=deadline||screen==null||!SecureTlsServer.valid(socket.getInetAddress(),Protocol.SHOW,header)){discard(session);return;}try{screen.startActivity(new Intent(screen,PlaylistActivity.class).putExtra("id",session.id));}catch(RuntimeException e){discard(session);}})){discard(session);throw new IOException("display_not_confirmed");}
        boolean ready=session.firstFrame.await(8,TimeUnit.SECONDS);if(!ready||!session.ready){synchronized(LOCK){if(active==session&&session.screen==null)discard(session);}throw new IOException("display_not_confirmed");}return new JSONObject().put("ok",true).put("completed",items.length).put("display","started");
    }
    private static void discard(Session s){synchronized(LOCK){if(active!=s)return;active=null;s.firstFrame.countDown();}}
    static Item[] attachViewer(String id,PlaylistActivity screen){synchronized(LOCK){if(active==null||!active.id.equals(id)||active.screen!=null)return null;active.screen=screen;return active.items;}}
    static void viewerReady(PlaylistActivity screen){synchronized(LOCK){if(active!=null&&active.screen==screen){active.ready=true;active.firstFrame.countDown();}}}
    static void viewerFailed(PlaylistActivity screen){synchronized(LOCK){if(active!=null&&active.screen==screen&&!active.ready){active.firstFrame.countDown();}}}
    static void closeScreen(PlaylistActivity screen){synchronized(LOCK){if(active!=null&&active.screen==screen){active.firstFrame.countDown();active=null;}}}
    interface Permit{boolean valid();}
    static JSONObject control(Context c,String action,Permit permit)throws Exception{
        if(!permit.valid())return new JSONObject().put("ok",false);
        if("up".equals(action)||"down".equals(action)){
            AudioManager a=(AudioManager)c.getSystemService(Context.AUDIO_SERVICE);if(a==null||!permit.valid())return new JSONObject().put("ok",true).put("status","unsupported");
            a.adjustStreamVolume(AudioManager.STREAM_MUSIC,"up".equals(action)?AudioManager.ADJUST_RAISE:AudioManager.ADJUST_LOWER,0);return new JSONObject().put("ok",true).put("status","requested");
        }
        if(!"back".equals(action)&&!"forward".equals(action)&&!"toggle".equals(action))return new JSONObject().put("ok",false);
        final CountDownLatch done=new CountDownLatch(1);final java.util.concurrent.atomic.AtomicBoolean requested=new java.util.concurrent.atomic.AtomicBoolean();final long deadline=SystemClock.elapsedRealtime()+1500;
        if(!UI.post(()->{try{if(SystemClock.elapsedRealtime()>=deadline||!permit.valid())return;synchronized(LOCK){if(active!=null&&active.screen!=null&&active.ready)requested.set(active.screen.controlVideo(action));}}finally{done.countDown();}}))return new JSONObject().put("ok",true).put("status","unsupported");
        if(!done.await(1600,TimeUnit.MILLISECONDS))return new JSONObject().put("ok",true).put("status","unconfirmed");
        return new JSONObject().put("ok",true).put("status",requested.get()?"requested":"unsupported");
    }
}

