package org.lumalan.phone;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.lumalan.net.*;
/** Native packaged UI. No remote WebView or arbitrary URLs. */
public final class Main extends Activity {
    private EditText address,identity,code;private TextView status;private Button pair,files,show;private final List<Button> controls=new ArrayList<>();private AtomicBoolean pairingCancel;
    private static final int FILES=201,SHOW=202,TRANSFER_RESULT=203;
    private final TransferFlowState transferFlow=new TransferFlowState();private TextView transferNotice;private Runnable noticeHide;private long noticeUntil;
    private int dp(int n){return (int)(getResources().getDisplayMetrics().density*n+.5f);}
    @Override protected void onCreate(Bundle saved){super.onCreate(saved);ScrollView scroll=new ScrollView(this);LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPaddingRelative(dp(20),dp(20),dp(20),dp(20));scroll.addView(root);setContentView(scroll);
        TextView title=new TextView(this);title.setText(R.string.app_name);title.setTextSize(28);root.addView(title);
        status=new TextView(this);status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);root.addView(status);transferNotice=new TextView(this);transferNotice.setTextSize(16);transferNotice.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);transferNotice.setVisibility(View.GONE);root.addView(transferNotice);TextView hint=new TextView(this);hint.setText(R.string.pair_instructions);root.addView(hint);
        address=input(root,R.string.pair_address,false);identity=input(root,R.string.pair_identity,false);code=input(root,R.string.pair_code,true);
        pair=button(root,R.string.pair_button,()->confirmPair());files=button(root,R.string.share_to_files,()->pick(FILES));show=button(root,R.string.share_to_show,()->pick(SHOW));
        TextView controlTitle=new TextView(this);controlTitle.setText(R.string.control_title);root.addView(controlTitle);
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);root.addView(row);control(row,"back",R.string.control_back);control(row,"forward",R.string.control_forward);control(row,"toggle",R.string.control_toggle);
        LinearLayout second=new LinearLayout(this);second.setOrientation(LinearLayout.HORIZONTAL);root.addView(second);control(second,"up",R.string.control_up);control(second,"down",R.string.control_down);
        TextView note=new TextView(this);note.setText(R.string.control_note);root.addView(note);
        button(root,R.string.forget_tv,()->new AlertDialog.Builder(this).setTitle(R.string.forget_tv).setMessage(R.string.forget_explain).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->{cancelPair();PairedTv.forget(this);update();}).show());
        if(saved!=null)transferFlow.restorePending(saved.getBoolean("transfer_pending",false));
        update();
        if(saved!=null&&!transferFlow.pending()){
            long remaining=saved.getLong("transfer_notice_until",0)-SystemClock.elapsedRealtime();
            if(remaining>0)showTransferNotice(saved.getString("transfer_notice"),Math.min(remaining,TransferUiState.TERMINAL_MS));
        }
    }
    private EditText input(LinearLayout root,int label,boolean numeric){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(label);e.setContentDescription(getString(label));e.setInputType(numeric?android.text.InputType.TYPE_CLASS_NUMBER:android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);root.addView(e);return e;}
    private Button button(LinearLayout root,int label,Runnable action){Button b=new Button(this);b.setText(label);b.setMinHeight(dp(48));b.setOnClickListener(v->action.run());root.addView(b);return b;}
    private void control(LinearLayout row,String action,int label){Button b=new Button(this);b.setText(label);b.setContentDescription(getString(label));b.setMinHeight(dp(48));row.addView(b,new LinearLayout.LayoutParams(0,-2,1));controls.add(b);b.setOnClickListener(v->{b.setEnabled(false);new Thread(()->{String result=ControlClient.request(this,action);runOnUiThread(()->{if(!isFinishing()&&!isDestroyed()){status.setText(ControlClient.label(result));b.setEnabled(PairedTv.grant(this,WidgetLink.target(this),Protocol.CONTROL)!=null);}});},"user-control").start();});}
    private void update(){String target=WidgetLink.target(this);boolean known=PairedTv.isKnown(this,target);status.setText(known?getString(R.string.paired_status,WidgetLink.host(target),PairedTv.prefs(this).getString("pairing_id","")):getString(R.string.not_paired));if(known&&address.getText().length()==0)address.setText(WidgetLink.host(target));files.setEnabled(!transferFlow.pending()&&known&&PairedTv.grant(this,target,Protocol.FILES)!=null);show.setEnabled(!transferFlow.pending()&&known&&PairedTv.grant(this,target,Protocol.SHOW)!=null);for(Button b:controls)b.setEnabled(known&&PairedTv.grant(this,target,Protocol.CONTROL)!=null);pair.setEnabled(pairingCancel==null);}
    private void confirmPair(){if(pairingCancel!=null)return;String host=address.getText().toString().trim(),id=identity.getText().toString().trim(),approval=code.getText().toString().trim();if(LocalAddress.parse(host)==null||!id.matches("[A-Za-z0-9_-]{16}")||!approval.matches("[0-9]{8}")){status.setText(R.string.pair_invalid);return;}
        new AlertDialog.Builder(this).setTitle(R.string.pair_button).setMessage(R.string.pair_confirm).setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(d,w)->startPair(host,id,approval)).show();
    }
    private void startPair(String host,String id,String approval){if(pairingCancel!=null)return;final AtomicBoolean cancel=new AtomicBoolean();pairingCancel=cancel;pair.setEnabled(false);status.setText(R.string.pair_checking);long expected=PairedTv.generation(this);
        new Thread(()->{boolean ok=false;try{ok=SecureLink.pair(this,expected,host,id,approval,()->!cancel.get());}catch(Exception ignored){}final boolean success=ok;runOnUiThread(()->{if(pairingCancel==cancel)pairingCancel=null;if(isFinishing()||isDestroyed())return;code.setText("");update();if(!success)status.setText(R.string.pair_failed);});},"physical-pair").start();
    }
    private void cancelPair(){AtomicBoolean c=pairingCancel;if(c!=null)c.set(true);}
    private void clearTransferNotice(){
        transferFlow.clear();noticeUntil=0;if(transferNotice==null)return;
        if(noticeHide!=null){transferNotice.removeCallbacks(noticeHide);noticeHide=null;}
        transferNotice.setText("");transferNotice.setVisibility(View.GONE);
    }
    private void showTransferNotice(String text,long duration){
        clearTransferNotice();if(transferNotice==null||transferFlow.pending()||duration<=0)return;
        String message=text==null||text.trim().isEmpty()||text.length()>1024?getString(R.string.share_saved_unknown):text;
        final long generation=transferFlow.notice();noticeUntil=SystemClock.elapsedRealtime()+duration;
        transferNotice.setText(message);transferNotice.setVisibility(View.VISIBLE);
        noticeHide=()->{if(!isFinishing()&&!isDestroyed()&&transferFlow.canHide(generation)){transferNotice.setVisibility(View.GONE);transferNotice.setText("");noticeUntil=0;noticeHide=null;}};
        transferNotice.postDelayed(noticeHide,duration);
    }
    private void transferFailure(int label){transferFlow.end();update();showTransferNotice(getString(label),TransferUiState.TERMINAL_MS);}
    private void pick(int mode){
        String target=WidgetLink.target(this);
        if(transferFlow.pending())return;
        if(PairedTv.grant(this,target,mode==FILES?Protocol.FILES:Protocol.SHOW)==null){showTransferNotice(getString(R.string.control_pair),TransferUiState.TERMINAL_MS);return;}
        if(!transferFlow.begin())return;clearTransferNotice();update();
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(i,mode);}catch(ActivityNotFoundException|SecurityException e){transferFailure(R.string.share_invalid);}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==TRANSFER_RESULT){
            transferFlow.end();update();
            // RESULT_OK means the child returned a terminal message, not necessarily success.
            if(result==RESULT_OK)showTransferNotice(data==null?null:data.getStringExtra("transfer_result"),TransferUiState.TERMINAL_MS);
            return;
        }
        if(request!=FILES&&request!=SHOW)return;
        if(result!=RESULT_OK||data==null){transferFlow.end();update();return;}
        ArrayList<Uri> items=new ArrayList<>();ClipData clip=data.getClipData();
        if(clip!=null){if(clip.getItemCount()>30){transferFailure(R.string.share_invalid);return;}for(int i=0;i<clip.getItemCount();i++)items.add(clip.getItemAt(i).getUri());}
        else if(data.getData()!=null)items.add(data.getData());
        if(items.isEmpty()||new HashSet<>(items).size()!=items.size()){transferFailure(R.string.share_invalid);return;}
        for(Uri u:items)if(!LocalContent.allowed(this,u)){transferFailure(R.string.share_local_required);return;}
        Intent send=new Intent(this,InternalShareActivity.class).setAction(items.size()==1?Intent.ACTION_SEND:Intent.ACTION_SEND_MULTIPLE).setType("*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION).putExtra("internal_show",request==SHOW);
        if(items.size()==1)send.putExtra(Intent.EXTRA_STREAM,items.get(0));else send.putParcelableArrayListExtra(Intent.EXTRA_STREAM,items);
        ClipData grants=ClipData.newRawUri("local selection",items.get(0));for(int n=1;n<items.size();n++)grants.addItem(new ClipData.Item(items.get(n)));send.setClipData(grants);
        try{startActivityForResult(send,TRANSFER_RESULT);}catch(ActivityNotFoundException|SecurityException e){transferFailure(R.string.share_invalid);}
    }
    @Override protected void onSaveInstanceState(Bundle state){
        state.putBoolean("transfer_pending",transferFlow.pending());
        if(transferNotice!=null&&transferNotice.getVisibility()==View.VISIBLE&&noticeUntil>SystemClock.elapsedRealtime()){
            state.putString("transfer_notice",transferNotice.getText().toString());state.putLong("transfer_notice_until",noticeUntil);
        }
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){super.onResume();if(status!=null)update();}
    @Override protected void onPause(){cancelPair();super.onPause();}
    @Override protected void onDestroy(){clearTransferNotice();transferFlow.close();super.onDestroy();}
}
