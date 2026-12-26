package org.lumalan.tv;
import android.app.*;
import android.content.Context;
import android.content.Intent;
import android.os.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
/** Started only from visible TV UI, no boot receiver or privilege grants. */
public final class ReceiverService extends Service {
    private static final String CHANNEL="lumalan_receiver", GENERATION="receiver_generation";
    private static final ReceiverLifecycle LIFE=new ReceiverLifecycle();
    // Ordered start and shutdown operations, shared across Service instances.
    private static final ExecutorService SERIAL=Executors.newSingleThreadExecutor(r->new Thread(r,"receiver-lifecycle"));
    private volatile long generation;
    static ReceiverLifecycle.Phase phase(){return LIFE.phase();}
    static boolean canStart(){return LIFE.canStart();}
    static boolean canStop(){return LIFE.canStop();}
    static void requestStart(Context context){
        long id=LIFE.requestStart();if(id==0)return;
        try{context.startForegroundService(new Intent(context,ReceiverService.class).putExtra(GENERATION,id));}
        catch(RuntimeException e){LIFE.requestFailed(id);}
    }
    static void requestStop(Context context){
        long id=LIFE.requestStopGeneration();if(id==0)return;
        try{context.stopService(new Intent(context,ReceiverService.class));}
        catch(RuntimeException e){LIFE.stopFailed(id);}
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        long id=intent==null?0:intent.getLongExtra(GENERATION,0);
        if(generation!=0)return START_NOT_STICKY; // duplicate delivery cannot start another worker
        if(!LIFE.claim(id,this)){stopSelfResult(startId);return START_NOT_STICKY;}
        generation=id;
        try{
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            if(nm!=null)nm.createNotificationChannel(new NotificationChannel(CHANNEL,getString(R.string.receiver_title),NotificationManager.IMPORTANCE_LOW));
            PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification note=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_lumalan).setContentTitle(getString(R.string.receiver_title)).setContentText(getString(R.string.receiver_local)).setContentIntent(open).setOngoing(true).build();
            startForeground(1,note);
            SERIAL.execute(()->{
                if(!LIFE.mayStart(id,this))return;
                try{
                    SecureTlsServer.start(this);
                    if(!LIFE.ready(id,this))SecureTlsServer.stop(this);
                }catch(Exception e){LIFE.failed(id,this);stopSelf();}
            });
        }catch(RuntimeException e){LIFE.failed(id,this);stopSelf();}
        return START_NOT_STICKY;
    }
    void serverClosed(){LIFE.failed(generation,this);}
    @Override public void onTimeout(int startId,int fgsType){LIFE.failed(generation,this);stopSelf();}
    @Override public void onDestroy(){
        long id=generation;
        if(LIFE.beginShutdown(id,this))SERIAL.execute(()->{try{SecureTlsServer.stop(this);}finally{LIFE.finished(id,this);}});
        super.onDestroy();
    }
}
