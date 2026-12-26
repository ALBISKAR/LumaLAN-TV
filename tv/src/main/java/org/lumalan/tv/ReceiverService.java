package org.lumalan.tv;
import android.app.*;
import android.content.Intent;
import android.os.*;
/** Started only from visible TV UI, no boot receiver or privilege grants. */
public final class ReceiverService extends Service {
    private static final String CHANNEL="lumalan_receiver";
    private volatile boolean stopping;
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(nm!=null)nm.createNotificationChannel(new NotificationChannel(CHANNEL,getString(R.string.receiver_title),NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification note=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_lumalan).setContentTitle(getString(R.string.receiver_title)).setContentText(getString(R.string.receiver_local)).setContentIntent(open).setOngoing(true).build();
        startForeground(1,note);new Thread(()->{try{if(!stopping){SecureTlsServer.start(this);if(stopping)SecureTlsServer.stop(this);}}catch(Exception e){stopSelf();}},"receiver-start").start();return START_NOT_STICKY;
    }
    @Override public void onTimeout(int startId,int fgsType){stopSelf();}
    @Override public void onDestroy(){stopping=true;new Thread(()->SecureTlsServer.stop(this),"receiver-stop").start();super.onDestroy();}
}
