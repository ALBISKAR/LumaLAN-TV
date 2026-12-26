package org.lumalan.tv;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.VideoView;

/** Private TV screen for pairing and for playing one temporary playlist. */
public final class PlaylistActivity extends Activity {
    private MediaPlaylist.Item[] items;
    private ImageView photo;
    private VideoView video;
    private TextView caption;
    private Button previous, next;
    private LinearLayout controls;
    private FrameLayout viewerRoot;
    private HandlerThread decoder;
    private Handler decode;
    private int position, render;
    private boolean preparedVideo;
    private Bitmap bitmap;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        String id = getIntent().getStringExtra("id");
        items = MediaPlaylist.attachViewer(id, this);
        if (items == null) { finish(); return; }
        FrameLayout root = new FrameLayout(this);viewerRoot=root;
        root.setBackgroundColor(Color.BLACK);
        photo = new ImageView(this) {
            @Override protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);
                if (bitmap != null && !isFinishing()) MediaPlaylist.viewerReady(PlaylistActivity.this);
            }
        };
        photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(photo, new FrameLayout.LayoutParams(-1, -1));
        video = new VideoView(this);
        video.setFocusable(false);
        root.addView(video, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        controls = new LinearLayout(this);
        controls.setGravity(Gravity.CENTER);
        controls.setBackgroundColor(0xA0000000);
        previous = new Button(this);
        previous.setText(R.string.viewer_previous);
        previous.setOnClickListener(v -> move(-1));
        controls.addView(previous);
        caption = new TextView(this);
        caption.setTextColor(Color.WHITE);
        caption.setGravity(Gravity.CENTER);
        controls.addView(caption, new LinearLayout.LayoutParams(0, -2, 1));
        next = new Button(this);
        next.setText(R.string.viewer_next);
        next.setOnClickListener(v -> move(1));
        controls.addView(next);
        root.addView(controls, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(root);

        decoder = new HandlerThread("playlist-photo");
        decoder.start();
        decode = new Handler(decoder.getLooper());
        display();
    }

    @Override public boolean onKeyDown(int key, KeyEvent event) {
        if (items != null && event.getRepeatCount() == 0) {
            if (key == KeyEvent.KEYCODE_MEDIA_PREVIOUS) { move(-1); return true; }
            if (key == KeyEvent.KEYCODE_MEDIA_NEXT) { move(1); return true; }
            if(items[position].mime.startsWith("video/")){
                if(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT){int step=PlaylistUiPolicy.videoDirection(key==KeyEvent.KEYCODE_DPAD_LEFT,position,items.length);if(step!=0){move(step);return true;}}
            }
        }
        return super.onKeyDown(key, event);
    }

    private void move(int step) {
        int target = position + step;
        if (target < 0 || target >= items.length || isFinishing()) return;
        position = target;
        display();
    }

    private void display() {
        int generation = ++render;
        preparedVideo = false;
        decode.removeCallbacksAndMessages(null);
        video.stopPlayback();
        photo.setImageDrawable(null);
        if (bitmap != null) { bitmap.recycle(); bitmap = null; }
        previous.setEnabled(position > 0);
        next.setEnabled(position + 1 < items.length);
        boolean isVideo=items[position].mime.startsWith("video/");
        controls.setVisibility(PlaylistUiPolicy.controlsVisible(items[position].mime)?View.VISIBLE:View.GONE);
        if(isVideo){viewerRoot.setFocusableInTouchMode(true);viewerRoot.requestFocus();}
        if (!isVideo && !previous.hasFocus() && !next.hasFocus()) {
            if (next.isEnabled()) next.requestFocus();
            else if (previous.isEnabled()) previous.requestFocus();
        }
        caption.setText((position + 1) + " / " + items.length);
        MediaPlaylist.Item item = items[position];
        if (item.mime.startsWith("video/")) {
            photo.setVisibility(View.GONE);
            video.setVisibility(View.VISIBLE);
            video.setOnPreparedListener(player -> {
                if (generation == render && !isFinishing()) {
                    preparedVideo = true;
                }
            });
            video.setOnInfoListener((player,what,extra)->{
                if(PlaylistUiPolicy.renderingStarted(what,android.media.MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START,generation,render,isFinishing()))MediaPlaylist.viewerReady(this);
                return false;
            });
            video.setOnErrorListener((player, what, extra) -> { showFailure(generation); return true; });
            video.setOnCompletionListener(player -> { if (generation == render) move(1); });
            video.setVideoURI(item.publishedUri);

            video.start();
        } else {
            video.setVisibility(View.GONE);
            photo.setVisibility(View.VISIBLE);
            decode.post(() -> decodePhoto(item, generation));
        }
    }

    boolean controlVideo(String action) {
        if (!preparedVideo || isFinishing() || !video.isShown()) return false;
        if ("toggle".equals(action)) {
            if (video.isPlaying()) video.pause();
            else video.start();
            return true;
        }
        boolean forward = "forward".equals(action);
        if (forward ? !video.canSeekForward() : !video.canSeekBackward()) return false;
        int duration = video.getDuration();
        int positionMs = video.getCurrentPosition();
        if (duration <= 0 || positionMs < 0) return false;
        long target = (long) positionMs + (forward ? 10_000 : -10_000);
        video.seekTo((int) Math.max(0, Math.min(duration, target)));
        return true;
    }

    private Bitmap loadPhoto(MediaPlaylist.Item item,BitmapFactory.Options options)throws java.io.IOException{

        try(java.io.InputStream in=getContentResolver().openInputStream(item.publishedUri)){
            if(in==null)throw new java.io.IOException("published_media_unavailable");return BitmapFactory.decodeStream(in,null,options);
        }
    }
    private void decodePhoto(MediaPlaylist.Item item, int generation) {
        Bitmap result = null;
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            loadPhoto(item, options);
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.inSampleSize = 1;
                int maxDimension = Math.max(options.outWidth, options.outHeight);
                while (maxDimension / options.inSampleSize > 1920) options.inSampleSize *= 2;
                options.inJustDecodeBounds = false;
                result = loadPhoto(item, options);
            }
        } catch (java.io.IOException | RuntimeException | OutOfMemoryError ignored) { }
        Bitmap decoded = result;
        runOnUiThread(() -> {
            if (generation != render || isFinishing()) {
                if (decoded != null) decoded.recycle();
            } else if (decoded == null) {
                showFailure(generation);
            } else {
                bitmap = decoded;
                photo.setImageBitmap(decoded);
            }
        });
    }

    private void showFailure(int generation) {
        if (generation == render && !isFinishing()) {
            preparedVideo = false;
            caption.setText(R.string.viewer_failure);android.widget.Toast.makeText(this,R.string.viewer_failure,android.widget.Toast.LENGTH_LONG).show();
            MediaPlaylist.viewerFailed(this);
        }
    }

    @Override protected void onStop() {
        ++render;
        preparedVideo = false;
        if (video != null) video.stopPlayback();
        MediaPlaylist.closeScreen(this);
        finish();
        super.onStop();
    }

    @Override protected void onDestroy() {
        ++render;
        if (decoder != null) {
            decode.removeCallbacksAndMessages(null);
            decoder.quitSafely();
        }
        if (photo != null) photo.setImageDrawable(null);
        if (bitmap != null) bitmap.recycle();
        super.onDestroy();
    }
}
