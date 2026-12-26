package org.lumalan.phone;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
import org.lumalan.net.Protocol;
public final class QuickWidget extends AppWidgetProvider{
    private static final String ACTION="org.lumalan.phone.WIDGET_ACTION";
    private static final String[] ACTIONS={"back","forward","toggle","up","down"};
    private static final int[] BUTTONS={R.id.widget_back,R.id.widget_forward,R.id.widget_toggle,R.id.widget_up,R.id.widget_down};
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){for(int id:ids)render(c,manager,id,R.string.widget_ready);}
    private static void render(Context c,AppWidgetManager manager,int id,int state){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.quick_widget);
        v.setTextViewText(R.id.widget_status,c.getString(state));
        for(int i=0;i<ACTIONS.length;i++){Intent intent=new Intent(c,QuickWidget.class).setAction(ACTION).setData(android.net.Uri.parse("lumalan-widget://"+id+"/"+ACTIONS[i])).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).putExtra("control",ACTIONS[i]);v.setOnClickPendingIntent(BUTTONS[i],PendingIntent.getBroadcast(c,id*8+i,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));}
        manager.updateAppWidget(id,v);
    }
    @Override public void onReceive(Context context,Intent intent){super.onReceive(context,intent);if(!ACTION.equals(intent.getAction()))return;int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);String action=intent.getStringExtra("control");if(id<0||!Protocol.control("/secure/control/"+action))return;AppWidgetManager manager=AppWidgetManager.getInstance(context);AppWidgetProviderInfo info=manager.getAppWidgetInfo(id);if(info==null||!new ComponentName(context,QuickWidget.class).equals(info.provider))return;
        PendingResult pending=goAsync();Context app=context.getApplicationContext();new Thread(()->{try{render(app,manager,id,ControlClient.label(ControlClient.request(app,action)));}finally{pending.finish();}},"widget-confirmed-action").start();
    }
}
