package org.lumalan.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;

import java.net.URI;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Receives temporary URI grants from Android and keeps the chosen TV visible before sending. */
public class ShareActivity extends Activity {
    private static final int MAX_FILES = 30;
    private final List<Item> items = new ArrayList<>();
    private LinearLayout body, rows;
    private TextView headline, status, showHint;
    private Button files, show, cancel, retry;
    private volatile String base;
    private volatile boolean closed, cancelled;
    private boolean sending, checking, selectionReady, hasFiles, hasShow, mediaSelection, safeRetry;
    private volatile SecureFile transfer;
    private volatile SecureLink secureLink;
    private volatile android.os.CancellationSignal selectionSignal;
    private volatile HttpURLConnection control;
    private volatile long statusEpoch;
    private Runnable statusHide;
    private boolean internalStarted,confirmingResend;
    private final TransferUiState uiState=new TransferUiState();
    int internalMode(){return 0;} // exported entry never honors auto-send extras

    private static final class Item {
        final Uri uri;
        String name; final String mime; boolean nameReview; SharedFileName.Source nameSource;
        TextView state, nameHint; Button nameButton;
        Item(Uri uri, SharedFileName.Result result, String mime) {
            this.uri=uri;this.name=result.name;this.nameReview=result.needsReview;this.nameSource=result.source;this.mime=mime;
        }
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        base = savedTv();
        ScrollView screen = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPaddingRelative(dp(20), dp(20), dp(20), dp(20));
        screen.addView(body);
        setContentView(screen);
        headline = text(getString(R.string.share_title), 25);
        body.addView(headline);
        status = text(getString(R.string.share_preparing), 16);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        body.addView(status);
        if (base == null) {
            status.setText(R.string.share_no_tv);
            button(R.string.share_connect, v -> {
                startActivity(new Intent(this, Main.class));
                finish();
            });
            return;
        }
        List<Uri> uris;
        try { uris = readSelection(getIntent()); }
        catch (RuntimeException e) { uris = null; }
        if (uris == null) {
            status.setText(R.string.share_local_required);
            return;
        }
        showDestination();
        files = button(R.string.share_to_files, v -> begin(false));
        body.addView(text(getString(R.string.share_files_hint), 14));
        show = button(R.string.share_to_show, v -> begin(true));
        showHint = text(getString(R.string.share_show_hint), 14);
        body.addView(showHint);
        files.setEnabled(false);
        show.setEnabled(false);
        retry = button(R.string.share_retry, v -> probe());
        retry.setVisibility(View.GONE);
        cancel = button(android.R.string.cancel, v -> {
            if (sending || checking) stop();
            else finish();
        });
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        body.addView(rows);
        final List<Uri> selection = uris;
        new Thread(() -> loadSelection(selection), "share-selection").start();
        probe();
    }

    private String savedTv() { return WidgetLink.target(this); }

    private void showDestination() {
        headline.setText(getString(R.string.share_destination, "\u2066" + URI.create(base).getAuthority() + "\u2069"));
    }

    private void refreshChoices() {
        int mode=internalMode();files.setEnabled(mode!=2&&uiState.choices(selectionReady,hasFiles,checking)&&!sending);
        show.setEnabled(mode!=1&&uiState.choices(selectionReady,hasShow&&mediaSelection,checking)&&!sending);
        if(mode!=0&&!internalStarted&&selectionReady&&!checking&&!sending&&(mode==1?hasFiles:hasShow&&mediaSelection)){
            internalStarted=true;
            // Opaque or title-derived names remain editable before the first upload, never guessed silently.
            for(Item item:items)if(item.nameReview){status.setText(R.string.share_name_review);status.setVisibility(View.VISIBLE);return;}
            begin(mode==2);
        }
    }

    private void probe() {
        if (sending || checking) return;
        statusEpoch++;
        if(statusHide!=null)status.removeCallbacks(statusHide);
        checking = true;
        cancelled = false;
        hasFiles = hasShow = false;
        retry.setVisibility(View.GONE);
        cancel.setEnabled(true);
        cancel.setText(android.R.string.cancel);
        status.setVisibility(View.VISIBLE);
        status.setText(R.string.share_checking_tv);
        refreshChoices();
        new Thread(() -> {
            int message = 0;
            boolean downloads = false, display = false;
            try {
                String saved = savedTv();
                if (saved == null) throw new IOException();
                if (!base.equals(saved)) {
                    update(() -> {
                        checking = false;
                        status.setText(R.string.share_changed);
                        cancel.setEnabled(true);
                    });
                    return;
                }
                String resolved = PairedTv.resolve(this, saved);
                if (resolved == null) message = R.string.share_identity_unavailable;
                else if (!cancelled) {
                    base = resolved;
                    secureLink = SecureLink.discover(this,base);
                    JSONObject result;
                    try { result = secureRequest("GET","/secure/capabilities",null,null,null,null,null,null,false); }
                    catch (org.json.JSONException | IllegalArgumentException e) { result = null; }
                    if (result == null || result.optInt("version") < 3 || !result.optBoolean("unifiedLanTransfers") || !result.optBoolean("directPendingDownloads")) message = R.string.share_tv_update;
                    else {
                        downloads = result.optBoolean("files")&&PairedTv.grant(this,base,"tls_files")!=null;
                        display = result.optBoolean("showSaveDownloads")&&PairedTv.grant(this,base,"tls_show_save")!=null;
                        if (!downloads && !display) message = R.string.share_pair_required;
                    }
                }
            } catch (java.io.FileNotFoundException e) { message = R.string.share_tv_update; }
            catch (javax.net.ssl.SSLException e) { message = R.string.share_identity_unavailable; }
            catch (Exception e) { message = R.string.share_tv_unreachable; }
            final boolean fileSupport = downloads, showSupport = display;
            final int outcome = message;
            update(() -> {
                checking = false;
                hasFiles = !cancelled && fileSupport;
                hasShow = !cancelled && showSupport;
                showDestination();
                cancel.setEnabled(true);
                int reason = cancelled ? R.string.share_not_sent : outcome;
                status.setVisibility(reason == 0 ? View.GONE : View.VISIBLE);
                if (reason != 0) status.setText(reason);
                retry.setVisibility(reason == 0 ? View.GONE : View.VISIBLE);
                refreshChoices();
            });
        }, "share-preflight").start();
    }

    static boolean isPrivateIpv4(String host) {
        if (host == null || !host.matches("[0-9]{1,3}(\\.[0-9]{1,3}){3}")) return false;
        String[] parts = host.split("\\.");
        int first = Integer.parseInt(parts[0]), second = Integer.parseInt(parts[1]);
        for (String part : parts) if (Integer.parseInt(part) > 255 || (part.length() > 1 && part.charAt(0) == '0')) return false;
        return first == 10 || (first == 172 && second >= 16 && second <= 31) || (first == 192 && second == 168);
    }

    private List<Uri> readSelection(Intent intent) {
        boolean multiple = Intent.ACTION_SEND_MULTIPLE.equals(intent.getAction());
        if (!multiple && !Intent.ACTION_SEND.equals(intent.getAction())) return null;
        List<Parcelable> supplied = new ArrayList<>();
        if (multiple) {
            ArrayList<Parcelable> streams = intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (streams != null) supplied.addAll(streams);
        } else {
            Parcelable stream = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream != null) supplied.add(stream);
        }
        if (supplied.isEmpty()) {
            ClipData clip = intent.getClipData();
            if (clip != null && clip.getItemCount() <= MAX_FILES) {
                for (int i = 0; i < clip.getItemCount(); i++) supplied.add(clip.getItemAt(i).getUri());
            } else if (clip == null && intent.getData() != null) supplied.add(intent.getData());
        }
        if (supplied.isEmpty() || supplied.size() > MAX_FILES || (!multiple && supplied.size() != 1)) return null;
        List<Uri> uris = new ArrayList<>(supplied.size());
        for (Parcelable value : supplied) {
            if (!(value instanceof Uri) || !LocalContent.allowed(this,(Uri)value)) return null;
            if(uris.contains((Uri)value))return null;uris.add((Uri) value);
        }
        return uris;
    }

    private void loadSelection(List<Uri> selection) {
        List<Item> result = new ArrayList<>();
        for (int i = 0; i < selection.size() && !closed; i++) {
            Uri uri = selection.get(i);
            String displayName=null,mime=null,docId=null,title=null;
            // Read precisely the URI already granted by the user, not any library or filesystem path.
            try(Cursor cursor=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
                if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))displayName=cursor.getString(0);
            }catch(RuntimeException ignored){}
            try{mime=getContentResolver().getType(uri);}catch(RuntimeException ignored){}
            if(SharedFileName.opaque(displayName)){
                try{
                    String authority=uri.getAuthority();
                    if(("com.android.externalstorage.documents".equals(authority)||"com.android.providers.downloads.documents".equals(authority))
                       &&android.provider.DocumentsContract.isDocumentUri(this,uri))docId=android.provider.DocumentsContract.getDocumentId(uri);
                }catch(RuntimeException ignored){}
                // The exact selected URI may expose its title; never query MediaStore collections or DATA.
                try(Cursor cursor=getContentResolver().query(uri,new String[]{"title"},null,null,null)){
                    if(cursor!=null&&cursor.moveToFirst()&&!cursor.isNull(0))title=cursor.getString(0);
                }catch(RuntimeException ignored){}
            }
            String ext=null;
            try{ext=mime==null?null:android.webkit.MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);}catch(RuntimeException ignored){}
            SharedFileName.Result resolved=SharedFileName.resolve(displayName,docId,title,ext,getString(R.string.share_file_number,i+1));
            String name=resolved.name;
            if(VideoMime.needsProbe(name,mime,getIntent().getType())){
                boolean hasVideo=false;String probed=null;android.media.MediaMetadataRetriever retriever=null;
                try{retriever=new android.media.MediaMetadataRetriever();retriever.setDataSource(this,uri);hasVideo="yes".equalsIgnoreCase(retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO));probed=retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_MIMETYPE);}catch(RuntimeException ignored){}finally{if(retriever!=null)try{retriever.release();}catch(Exception ignored){}}
                mime=VideoMime.normalize(name,mime,hasVideo,probed);
            }
            result.add(new Item(uri,resolved,mime));
        }
        update(() -> {
            items.addAll(result);
            boolean canShow = !items.isEmpty();
            for (Item item : items) {
                if(item.nameReview){
                    item.nameButton=new Button(this);item.nameButton.setText(item.name);
                    item.nameButton.setContentDescription(getString(R.string.share_rename_file,item.name));
                    item.nameButton.setOnClickListener(v->renameSelected(item));rows.addView(item.nameButton);
                    item.nameHint=text(getString(item.nameSource==SharedFileName.Source.TITLE?R.string.share_name_title:R.string.share_name_review),13);
                    rows.addView(item.nameHint);
                }else rows.addView(text(item.name,16));
                item.state = text(getString(R.string.share_waiting), 14);
                rows.addView(item.state);
                canShow &= supportedMedia(item.mime);
            }
            selectionReady = true;
            mediaSelection = canShow;
            if(!canShow){showHint.setText(R.string.share_unsupported);if(internalMode()==2){status.setText(R.string.share_unsupported_save);status.setVisibility(View.VISIBLE);}}
            refreshChoices();
        });
    }

    private void renameSelected(Item item){
        if(sending||checking||closed||item.nameButton==null)return;
        EditText input=new EditText(this);input.setSingleLine(true);input.setText(item.name);input.setSelection(input.length());
        input.setContentDescription(getString(R.string.share_rename_file,item.name));
        new AlertDialog.Builder(this).setTitle(R.string.share_rename_title).setView(input)
            .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(dialog,which)->{
                if(sending||closed)return;
                String name=SharedFileName.rename(input.getText().toString(),item.name);
                if(name==null){item.nameHint.setText(R.string.share_name_invalid);return;}
                item.name=name;item.nameSource=SharedFileName.Source.MANUAL;item.nameReview=false;
                item.nameButton.setText(name);item.nameButton.setContentDescription(getString(R.string.share_rename_file,name));
                item.nameHint.setText(R.string.share_name_manual);
            }).show();
    }

    private static boolean supportedMedia(String mime){return VideoMime.supportedShow(mime);}

    private void begin(boolean display){
        if(sending||checking||items.isEmpty()||(display?!hasShow||!mediaSelection:!hasFiles))return;
        if(uiState.confirmationRequired()){
            if(confirmingResend)return;confirmingResend=true;
            AlertDialog dialog=new AlertDialog.Builder(this).setTitle(R.string.share_resend_title)
                .setMessage(R.string.share_resend_message)
                .setNegativeButton(android.R.string.cancel,(d,w)->{}).setPositiveButton(android.R.string.ok,(d,w)->{uiState.confirmNewSend();beginConfirmed(display);}).create();
            dialog.setOnDismissListener(d->confirmingResend=false);dialog.show();return;
        }
        beginConfirmed(display);
    }
    private void beginConfirmed(boolean display){
        if(sending||checking||items.isEmpty()||(display?!hasShow||!mediaSelection:!hasFiles))return;
        if (!base.equals(savedTv())) {
            status.setVisibility(View.VISIBLE);
            status.setText(R.string.share_changed);
            return;
        }
        statusEpoch++;
        if(statusHide!=null)status.removeCallbacks(statusHide);
        if(!uiState.begin())return;
        sending = true;
        cancelled = false;
        safeRetry = true;
        cancel.setEnabled(true);cancel.setText(android.R.string.cancel);retry.setVisibility(View.GONE);
        for(Item selected:items){selected.state.setText(getString(R.string.share_waiting));if(selected.nameButton!=null)selected.nameButton.setEnabled(false);}
        files.setEnabled(false);
        show.setEnabled(false);
        status.setVisibility(View.VISIBLE);
        // SHOW_SAVE (including dedicated video) saves verified Downloads files,
        // then opens the ordered playlist only after all commits.
        // FILES remains a separate save-only operation; never downgrade SHOW.
        new Thread(() -> acquireGrant(display), "sharesheet-pairing").start();
    }

    private void acquireGrant(boolean display) {
        String purpose = display ? "show_save" : "files";
        String cached = PairedTv.grant(this, base, "tls_"+purpose);
        if(cached!=null){
            try{
                if(!PairedTv.verifyCurrent(this,base))throw new IOException("TV identity changed");
                if(checkGrant(cached,purpose)){sendSelection(display,cached);return;}
                PairedTv.forgetGrant(this,"tls_"+purpose); // only explicit pinned TV reject
            }catch(Exception e){finishTransfer(getString(R.string.share_tv_unreachable),false);return;}
        }
        finishTransfer(getString(R.string.share_pair_required),false);
    }

    private boolean checkGrant(String token,String purpose)throws Exception{
        if(cancelled||secureLink==null||!base.equals(savedTv()))throw new IOException();
        HttpURLConnection c=secureLink.open(this,"/secure/session");control=c;
        try{c.setRequestMethod("POST");c.setRequestProperty("Authorization","Bearer "+token);c.setRequestProperty("X-Purpose",purpose);c.setDoOutput(true);c.setFixedLengthStreamingMode(0);try(java.io.OutputStream out=c.getOutputStream()){}
            int code=c.getResponseCode();if(code==401)return false;if(code!=200)throw new IOException();SecureLink.read(c);return true;
        }finally{if(control==c)control=null;c.disconnect();}
    }
    private void sendSelection(boolean display, String granted) {
        String capability=granted, session=null, purpose=display?"show_save":"files";
        List<SecureFile> prepared=new ArrayList<>();boolean done=false;int confirmed=0;long overallStart=System.nanoTime(),confirmedBytes=0;
        android.os.CancellationSignal signal=new android.os.CancellationSignal();selectionSignal=signal;
        try{
            if(cancelled)throw new IOException("cancelled");
            if(capability==null)throw new IOException("local pairing required");
            safeRetry=false;
            JSONArray metadata=new JSONArray();long size=0;
            for(Item item:items){
                if(cancelled)throw new IOException("cancelled");
                SecureFile f=SecureFile.inspect(this,item.uri,item.name,item.mime,signal);
                if(f.size>3L*1024*1024*1024-size){f.cleanup();throw new IOException("selection too large");}
                size+=f.size;prepared.add(f);metadata.put(f.metadata());
            }
            final String selectedGrant=capability;JSONObject ready=SecureUploadClient.prepare((route,data)->secureRequest("POST",route,selectedGrant,purpose,null,null,null,data,false),metadata);
            session=token(ready,"session");JSONObject tokens=ready.getJSONObject("tokens");
            final String chosenSession=session,grant=capability;
            SecureUploadClient.Control engine=(route,item,fileToken,data)->secureRequest("POST",route,grant,purpose,chosenSession,item,fileToken,data,"/secure/status".equals(route));
            String lastOrdinal=null,lastToken=null;
            for(int i=0;i<prepared.size();i++){
                if(cancelled)throw new IOException("cancelled");
                String ordinal=Integer.toString(i),fileToken=token(tokens,ordinal);SecureFile f=prepared.get(i);Item row=items.get(i);int index=i+1;
                TransferRate rate=new TransferRate();transfer=f;update(()->status.setText(getString(R.string.share_transferring,index,prepared.size())));
                try{
                    SecureUploadClient.Receipt receipt=SecureUploadClient.upload(f,secureLink,capability,purpose,session,ordinal,fileToken,engine,(sent,total)->{
                        double fraction=total==0?1.0:(double)sent/total;long tick=System.nanoTime();rate.update(sent,tick);String speed=TransferRate.label(rate.speed(tick));
                        update(()->{row.state.setText(java.text.NumberFormat.getPercentInstance().format(fraction)+" — "+speed);if(sent==total)status.setText(R.string.share_verifying_100);});
                    },phase->update(()->{if(!"verifying".equals(phase)||status.getVisibility()==View.VISIBLE)status.setText("saving".equals(phase)?R.string.share_verifying_save:R.string.share_verifying_receipt);}));
                    String saved=receipt.name;confirmed++;confirmedBytes+=receipt.length;lastOrdinal=ordinal;lastToken=fileToken;
                    String receiver=receipt.uploadMillis>0?" — TV "+TransferRate.label(TransferRate.mbps(receipt.length,receipt.uploadMillis*1000000L)):"";
                    update(()->row.state.setText(getString(R.string.share_done_file,saved)+receiver));
                }catch(SecureUploadClient.Unknown e){update(()->row.state.setText(R.string.share_saved_unknown));throw e;}
                catch(Exception e){update(()->row.state.setText(cancelled?R.string.share_not_sent:R.string.share_failed_file));throw e;}
                finally{transfer=null;}
            }
            boolean completed=SecureUploadClient.complete(engine,lastOrdinal,lastToken,items.size(),display);
            // When every downloaded item has its verified receipt, a lost session-complete ACK cannot undo saved files.
            if(display&&!completed)throw new SecureUploadClient.Unknown();
            done=completed;
            String overall=TransferRate.label(TransferRate.mbps(confirmedBytes,System.nanoTime()-overallStart));
            finishTransfer((display?getString(R.string.share_saved_and_shown,confirmed,items.size()):getString(R.string.share_complete,confirmed,items.size()))+" — "+getString(R.string.share_overall,overall),true);
        }catch(Exception e){
            // No retry after any body/commit started: a lost acknowledgment cannot safely be replayed.
            String error=e instanceof SecureUploadClient.Unknown?getString(display?R.string.share_play_unknown:R.string.share_saved_unknown_retry):getString(cancelled?R.string.share_cancelled:capability==null?R.string.share_pair_error:R.string.share_media_error);
            if(e instanceof SecureUploadClient.DisplayFailure){String reason=((SecureUploadClient.DisplayFailure)e).reason;
                error=getString("unsupported_or_corrupt_video".equals(reason)?R.string.share_bad_video:R.string.share_play_unconfirmed);}
            if(capability!=null&&confirmed>0)error=getString(R.string.share_saved_count,confirmed,items.size())+" — "+error;
            finishTransfer(error,false);
        }finally{
            if(!done&&session!=null&&capability!=null){
                try{secureRequest("POST","/secure/cancel",capability,purpose,session,null,null,null,true);}catch(Exception ignored){}
            }
            for(SecureFile f:prepared)f.cleanup();selectionSignal=null;
        }
    }

    private JSONObject secureRequest(String method,String route,String capability,String purpose,String session,String item,String fileToken,JSONObject data,boolean cleanup)throws Exception{
        if((cancelled&&!cleanup)||secureLink==null||!base.equals(savedTv()))throw new IOException("TV changed");
        HttpURLConnection c=secureLink.open(this,route);
        if(!cleanup)control=c;
        try{
            c.setRequestMethod(method);if("/secure/commit".equals(route))c.setReadTimeout(60000);else if("/secure/status".equals(route)||"/secure/prepare-status".equals(route))c.setReadTimeout(5000);
            if(capability!=null)c.setRequestProperty("Authorization","Bearer "+capability);
            if(purpose!=null)c.setRequestProperty("X-Purpose",purpose);
            if(session!=null)c.setRequestProperty("X-Session",session);
            if(item!=null)c.setRequestProperty("X-File",item);
            if(fileToken!=null)c.setRequestProperty("X-File-Token",fileToken);
            if("POST".equals(method)){
                byte[] bytes=data==null?new byte[0]:data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
                c.setDoOutput(true);c.setFixedLengthStreamingMode(bytes.length);c.setRequestProperty("Content-Type","application/json");
                try(java.io.OutputStream o=c.getOutputStream()){o.write(bytes);}
            }
            return SecureLink.read(c);
        }finally{if(control==c)control=null;c.disconnect();}
    }
    private static String token(JSONObject value, String key) throws Exception {
        String result = value.getString(key);
        if (!result.matches("[A-Za-z0-9_-]{16,128}")) throw new IOException("Invalid identifier");
        return result;
    }

    private void finishTransfer(String result, boolean success) {
        final long generation=statusEpoch;
        update(() -> {
            if(generation!=statusEpoch||!sending)return;
            sending=false;uiState.terminal(!safeRetry);for(Item selected:items)if(selected.nameButton!=null)selected.nameButton.setEnabled(true);
            if(internalMode()!=0){setResult(RESULT_OK,new Intent().putExtra("transfer_result",result));finish();return;}
            status.setText(result);status.setVisibility(View.VISIBLE);
            cancel.setEnabled(true);cancel.setText(android.R.string.ok);
            if(!success&&safeRetry)retry.setVisibility(View.VISIBLE);
            refreshChoices();
            if(statusHide!=null)status.removeCallbacks(statusHide);
            statusHide=()->{if(!closed&&!sending&&!checking&&generation==statusEpoch)status.setVisibility(View.GONE);};
            status.postDelayed(statusHide,TransferUiState.TERMINAL_MS);
        });
    }

    private void stop() {
        cancelled = true;
        if (cancel != null) cancel.setEnabled(false);
        SecureFile current = transfer;
        android.os.CancellationSignal signal=selectionSignal; if(signal!=null)new Thread(signal::cancel,"cancel-secure-selection").start();
        if (current != null) new Thread(current::cancel,"cancel-secure-file").start();
        HttpURLConnection request = control;
        if (request != null) new Thread(request::disconnect, "cancel-share-request").start();
    }

    @Override public void onBackPressed() {
        if (sending || checking) stop();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        closed = true;
        statusEpoch++;
        if(statusHide!=null&&status!=null)status.removeCallbacks(statusHide);
        stop();
        super.onDestroy();
    }

    private void update(Runnable action) {
        runOnUiThread(() -> { if (!closed && !isFinishing()) action.run(); });
    }

    private Button button(int label, View.OnClickListener action) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setOnClickListener(action);
        body.addView(button, new LinearLayout.LayoutParams(-1, -2));
        return button;
    }

    private TextView text(String value, int size) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setPaddingRelative(0, dp(6), 0, dp(6));
        return view;
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
