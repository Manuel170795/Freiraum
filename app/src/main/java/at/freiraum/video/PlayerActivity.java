package at.freiraum.video;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.res.Configuration;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.ui.PlayerView;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class PlayerActivity extends Activity {
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private LinearLayout root,header,details,body;
    private FrameLayout stage;
    private PlayerView playerView;
    private ExoPlayer player;
    private TextView title,channel,message;
    private ProgressBar progress;
    private Button quality,retry;
    private List<PlaybackOptions.Option> options=Collections.emptyList();
    private String url;
    private int selected;
    private long position;
    private boolean started,playWhenReady=true,fullscreen,extracting;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        url=VideoLinks.normalize(getIntent().getStringExtra("url"));
        if(url==null) { finish(); return; }
        if(state!=null) { position=state.getLong("position"); playWhenReady=state.getBoolean("playing",true); selected=state.getInt("selected"); }
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Ui.BG);
        setContentView(root); Ui.insets(root);
        header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(16),dp(8),dp(16),dp(8));
        Button back=Ui.button(this,"‹  Zurück",false); back.setOnClickListener(v->finish());
        header.addView(back,new LinearLayout.LayoutParams(-2,dp(44)));
        TextView brand=Ui.text(this,"freiraum",21,Ui.TEXT,true); brand.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
        header.addView(brand,new LinearLayout.LayoutParams(0,dp(44),1)); root.addView(header);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        stage=new FrameLayout(this); stage.setBackgroundColor(android.graphics.Color.BLACK);
        body.addView(stage,new LinearLayout.LayoutParams(-1,dp(230)));
        playerView=new PlayerView(this); playerView.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING);
        playerView.setKeepContentOnPlayerReset(true); playerView.setFullscreenButtonClickListener(value->setFullscreen(value,true));
        stage.addView(playerView,new FrameLayout.LayoutParams(-1,-1));
        progress=new ProgressBar(this); stage.addView(progress,new FrameLayout.LayoutParams(dp(42),dp(42),Gravity.CENTER));
        ScrollView scroll=new ScrollView(this); body.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        details=new LinearLayout(this); details.setOrientation(LinearLayout.VERTICAL); details.setPadding(dp(22),dp(24),dp(22),dp(24)); scroll.addView(details);
        TextView label=Ui.text(this,"JETZT ANSEHEN",11,Ui.ACCENT,true); label.setLetterSpacing(0.13f); details.addView(label);
        title=Ui.text(this,"Video wird geladen …",24,Ui.TEXT,true); title.setPadding(0,dp(12),0,dp(10)); details.addView(title);
        channel=Ui.text(this,"",15,Ui.MUTED,false); details.addView(channel);
        LinearLayout actions=new LinearLayout(this); actions.setPadding(0,dp(24),0,dp(24));
        quality=Ui.button(this,"Qualität",false); quality.setEnabled(false); quality.setOnClickListener(v->chooseQuality());
        actions.addView(quality,new LinearLayout.LayoutParams(0,dp(50),1));
        Button full=Ui.button(this,"Vollbild",true); full.setOnClickListener(v->setFullscreen(true,true));
        LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(0,dp(50),1); fp.leftMargin=dp(10); actions.addView(full,fp); details.addView(actions);
        message=Ui.text(this,"Video und Ton werden direkt geladen.",14,Ui.MUTED,false); message.setLineSpacing(dp(4),1); details.addView(message);
        retry=Ui.button(this,"Erneut versuchen",true); retry.setVisibility(View.GONE); retry.setOnClickListener(v->{ savePosition(); extract(); });
        LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(48)); rp.topMargin=dp(20); details.addView(retry,rp);
        TextView note=Ui.text(this,"Ohne Konto · Keine eigene Werbung\nSponsoring innerhalb von Videos bleibt erhalten.",12,Ui.MUTED,false);
        note.setPadding(0,dp(32),0,0); note.setLineSpacing(dp(4),1); details.addView(note);
        if(getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE) setFullscreen(true,false);
    }

    private int dp(float v) { return Ui.dp(this,v); }
    private void extract() {
        if(extracting) return;
        extracting=true; progress.setVisibility(View.VISIBLE); retry.setVisibility(View.GONE);
        message.setText("Video wird vorbereitet …");
        worker.execute(()-> {
            try {
                StreamInfo info=StreamInfo.getInfo(ServiceList.YouTube,url);
                List<PlaybackOptions.Option> extracted=PlaybackOptions.from(info);
                if(extracted.isEmpty()) throw new IllegalStateException("No playable streams");
                runOnUiThread(()-> {
                    if(isDestroyed()) return;
                    extracting=false; options=extracted; selected=PlaybackOptions.preferred(options);
                    title.setText(info.getName()); channel.setText(info.getUploaderName());
                    quality.setEnabled(true); progress.setVisibility(View.GONE);
                    if(started) prepare();
                });
            } catch(Exception error) {
                runOnUiThread(()-> {
                    if(isDestroyed()) return;
                    extracting=false; progress.setVisibility(View.GONE);
                    title.setText("Video kann gerade nicht geladen werden");
                    message.setText(Ui.error(error)); retry.setVisibility(View.VISIBLE);
                    if(fullscreen) setFullscreen(false,true);
                });
            }
        });
    }

    private void prepare() {
        if(!started || options.isEmpty()) return;
        releasePlayer();
        if(selected>=options.size()) selected=0;
        PlaybackOptions.Option option=options.get(selected);
        OkHttpDataSource.Factory http=new OkHttpDataSource.Factory(MediaRequests.CLIENT)
            .setUserAgent(ExtractorDownloader.USER_AGENT);
        DefaultMediaSourceFactory sources=new DefaultMediaSourceFactory(http);
        player=new ExoPlayer.Builder(this).setMediaSourceFactory(sources).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);
        player.setHandleAudioBecomingNoisy(true);
        playerView.setPlayer(player);
        MediaSource video=sources.createMediaSource(new MediaItem.Builder().setUri(option.videoUrl).setMimeType(option.mime).build());
        MediaSource source=option.audioUrl==null?video:new MergingMediaSource(true,video,
            sources.createMediaSource(MediaItem.fromUri(option.audioUrl)));
        player.addListener(new Player.Listener() {
            @Override public void onIsPlayingChanged(boolean playing) {
                if(playing) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            @Override public void onPlayerError(PlaybackException error) {
                message.setText("Wiedergabe fehlgeschlagen ("+error.getErrorCodeName()+"). Versuche eine andere Qualität oder lade das Video erneut.");
                retry.setVisibility(View.VISIBLE);
                if(fullscreen) setFullscreen(false,true);
            }
            @Override public void onPlaybackStateChanged(int state) {
                if(state==Player.STATE_READY) { message.setText("Du schaust: "+option.label); retry.setVisibility(View.GONE); }
            }
        });
        quality.setText(option.label); message.setText("Wiedergabe wird gestartet …");
        player.setMediaSource(source); player.seekTo(position); player.setPlayWhenReady(playWhenReady); player.prepare();
    }

    private void chooseQuality() {
        String[] labels=new String[options.size()]; for(int i=0;i<labels.length;i++) labels[i]=options.get(i).label;
        new AlertDialog.Builder(this).setTitle("Videoqualität").setSingleChoiceItems(labels,selected,(dialog,index)-> {
            savePosition(); selected=index; dialog.dismiss(); prepare();
        }).setNegativeButton("Schließen",null).show();
    }
    private void savePosition() {
        if(player!=null) { position=player.getCurrentPosition(); playWhenReady=player.getPlayWhenReady(); }
    }
    private void releasePlayer() {
        if(player!=null) { playerView.setPlayer(null); player.release(); player=null; }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }
    private void setFullscreen(boolean value,boolean rotate) {
        fullscreen=value; header.setVisibility(value?View.GONE:View.VISIBLE);
        body.getChildAt(1).setVisibility(value?View.GONE:View.VISIBLE);
        stage.setLayoutParams(value?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(-1,dp(230)));
        getWindow().getDecorView().setSystemUiVisibility(value?
            View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY:View.SYSTEM_UI_FLAG_VISIBLE);
        if(rotate) setRequestedOrientation(value?ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE:ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config); setFullscreen(config.orientation==Configuration.ORIENTATION_LANDSCAPE,false);
    }
    @Override public void onBackPressed() { if(fullscreen) setFullscreen(false,true); else super.onBackPressed(); }
    @Override protected void onStart() {
        super.onStart(); started=true;
        if(options.isEmpty()) extract(); else prepare();
    }
    @Override protected void onStop() { started=false; savePosition(); releasePlayer(); super.onStop(); }
    @Override protected void onSaveInstanceState(Bundle out) {
        savePosition(); out.putLong("position",position); out.putBoolean("playing",playWhenReady); out.putInt("selected",selected);
        super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy() { worker.shutdownNow(); releasePlayer(); super.onDestroy(); }
}
