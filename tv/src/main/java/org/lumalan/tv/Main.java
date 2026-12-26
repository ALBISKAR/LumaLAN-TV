package org.lumalan.tv;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.View;
import android.widget.*;
import org.lumalan.net.*;
import java.util.*;
/** Physical TV consent screen; a remote socket cannot open or authorize pairing. */
public final class Main extends Activity {
    private static volatile Main shown;
    static Main visible(){Main a=shown;return a!=null&&!a.isFinishing()&&!a.isDestroyed()?a:null;}
    private TextView status,approval;private Button startButton,stopButton,pairButton;private boolean codeVisible;private CheckBox files,show,control;private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable refresh=new Runnable(){public void run(){if(shown!=Main.this)return;update();handler.postDelayed(this,1000);}};
    private int dp(int n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    @Override protected void onCreate(Bundle state){super.onCreate(state);ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(32),dp(24),dp(32),dp(24));scroll.addView(root);setContentView(scroll);
        TextView heading=new TextView(this);heading.setText(R.string.app_name);heading.setTextSize(30);root.addView(heading);status=new TextView(this);status.setTextSize(20);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);
        startButton=button(root,R.string.receiver_start,()->{ReceiverService.requestStart(this);update();});
        stopButton=button(root,R.string.receiver_stop,()->{ReceiverService.requestStop(this);codeVisible=false;approval.setText("");update();});
        files=check(root,R.string.scope_files,true);show=check(root,R.string.scope_show,true);control=check(root,R.string.scope_control,false);
        pairButton=button(root,R.string.pair_open,()->{SecureTlsServer r=SecureTlsServer.current();if(r==null){approval.setText(R.string.receiver_unavailable);return;}Set<String> scopes=new LinkedHashSet<>();if(files.isChecked())scopes.add(Protocol.FILES);if(show.isChecked())scopes.add(Protocol.SHOW);if(control.isChecked())scopes.add(Protocol.CONTROL);if(scopes.isEmpty()){approval.setText(R.string.scope_select);return;}codeVisible=true;approval.setText(getString(R.string.pair_code,r.pairing.open(scopes)));});
        button(root,R.string.pair_cancel,()->{SecureTlsServer r=SecureTlsServer.current();if(r!=null)r.pairing.close();codeVisible=false;approval.setText("");});
        approval=new TextView(this);approval.setTextSize(26);approval.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(approval);
        button(root,R.string.revoke_one,()->{SecureTlsServer r=SecureTlsServer.current();if(r==null){approval.setText(R.string.receiver_unavailable);return;}String[] ids=r.grants.pairings();if(ids.length==0){approval.setText(R.string.no_pairings);return;}new AlertDialog.Builder(this).setTitle(R.string.revoke_one).setItems(ids,(d,which)->new AlertDialog.Builder(this).setTitle(R.string.revoke_one).setMessage(getString(R.string.revoke_one_explain,ids[which])).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(yes,w)->{SecureTlsServer active=SecureTlsServer.current();codeVisible=false;approval.setText(active==r&&r.grants.revoke(ids[which])?R.string.revoked_one:R.string.receiver_unavailable);}).show()).show();});
        button(root,R.string.revoke_all,()->new AlertDialog.Builder(this).setTitle(R.string.revoke_all).setMessage(R.string.revoke_explain).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{SecureTlsServer r=SecureTlsServer.current();if(r!=null){r.pairing.close();codeVisible=false;approval.setText(r.grants.revokeAll()?R.string.revoked:R.string.receiver_unavailable);}}).show());
        TextView note=new TextView(this);note.setText(R.string.show_note);root.addView(note);
    }
    private CheckBox check(LinearLayout root,int label,boolean initial){CheckBox box=new CheckBox(this);box.setText(label);box.setChecked(initial);root.addView(box);return box;}
    private Button button(LinearLayout root,int label,Runnable action){Button b=new Button(this);b.setText(label);b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());root.addView(b);return b;}
    private void update(){
        SecureTlsServer r=SecureTlsServer.current();ReceiverLifecycle.Phase phase=ReceiverService.phase();
        boolean ready=phase==ReceiverLifecycle.Phase.READY&&r!=null;
        String text;
        if(ready)text=getString(R.string.receiver_ready,r.lan.host,r.identity.id);
        else if(phase==ReceiverLifecycle.Phase.STARTING)text=getString(R.string.receiver_starting);
        else if(phase==ReceiverLifecycle.Phase.STOPPING)text=getString(R.string.receiver_stopping);
        else if(phase==ReceiverLifecycle.Phase.FAILED&&ReceiverService.canStop())text=getString(R.string.receiver_stop_failed);
        else if(phase==ReceiverLifecycle.Phase.FAILED||phase==ReceiverLifecycle.Phase.READY)text=getString(R.string.receiver_failed);
        else text=getString(R.string.receiver_stopped);
        if(!text.contentEquals(status.getText()))status.setText(text);
        startButton.setEnabled(ReceiverService.canStart());stopButton.setEnabled(ReceiverService.canStop());pairButton.setEnabled(ready);
        if(codeVisible&&(!ready||!r.pairing.active())){codeVisible=false;approval.setText("");}
    }
    @Override protected void onResume(){super.onResume();shown=this;handler.removeCallbacks(refresh);refresh.run();}
    @Override protected void onPause(){if(shown==this)shown=null;handler.removeCallbacks(refresh);SecureTlsServer r=SecureTlsServer.current();if(r!=null)r.pairing.close();if(approval!=null)approval.setText("");super.onPause();}
}
