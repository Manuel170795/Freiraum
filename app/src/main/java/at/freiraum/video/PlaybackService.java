package at.freiraum.video;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Bundle;
import androidx.media3.common.AudioAttributes;
import androidx.media3.common.C;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.Player;
import androidx.media3.datasource.okhttp.OkHttpDataSource;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory;
import androidx.media3.exoplayer.source.MediaSource;
import androidx.media3.exoplayer.source.MergingMediaSource;
import androidx.media3.session.MediaSession;
import androidx.media3.session.MediaSessionService;
import androidx.media3.session.SessionCommand;
import androidx.media3.session.SessionError;
import androidx.media3.session.SessionResult;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

/** Owns playback independently of any Activity, including when the display is locked. */
@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class PlaybackService extends MediaSessionService {
    public static final SessionCommand LOAD=new SessionCommand("at.freiraum.video.LOAD",Bundle.EMPTY);
    private ExoPlayer player;
    private MediaSession session;
    private DefaultMediaSourceFactory sources;

    @Override public void onCreate() {
        super.onCreate();
        sources=new DefaultMediaSourceFactory(new OkHttpDataSource.Factory(MediaRequests.CLIENT)
            .setUserAgent(ExtractorDownloader.USER_AGENT));
        player=new ExoPlayer.Builder(this).setMediaSourceFactory(sources).build();
        player.setAudioAttributes(new AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true);
        player.setHandleAudioBecomingNoisy(true);
        player.setWakeMode(C.WAKE_MODE_NETWORK);
        session=new MediaSession.Builder(this,player).setCallback(new MediaSession.Callback() {
            @Override public MediaSession.ConnectionResult onConnect(MediaSession current,MediaSession.ControllerInfo controller) {
                MediaSession.ConnectionResult defaults=MediaSession.Callback.super.onConnect(current,controller);
                if(!getPackageName().equals(controller.getPackageName())) {
                    return new MediaSession.ConnectionResult.AcceptedResultBuilder(current)
                        .setAvailablePlayerCommands(defaults.availablePlayerCommands.buildUpon()
                            .remove(Player.COMMAND_SET_MEDIA_ITEM).remove(Player.COMMAND_CHANGE_MEDIA_ITEMS).build()).build();
                }
                return new MediaSession.ConnectionResult.AcceptedResultBuilder(current)
                    .setAvailableSessionCommands(defaults.availableSessionCommands.buildUpon().add(LOAD).build()).build();
            }
            @Override public ListenableFuture<SessionResult> onCustomCommand(MediaSession current,
                    MediaSession.ControllerInfo controller,SessionCommand command,Bundle args) {
                if(!LOAD.equals(command) || !getPackageName().equals(controller.getPackageName())) {
                    return Futures.immediateFuture(new SessionResult(SessionError.ERROR_NOT_SUPPORTED));
                }
                try {
                    load(args);
                    return Futures.immediateFuture(new SessionResult(SessionResult.RESULT_SUCCESS));
                } catch(IllegalArgumentException error) {
                    return Futures.immediateFuture(new SessionResult(SessionError.ERROR_BAD_VALUE));
                }
            }
        }).build();
    }

    private void load(Bundle args) {
        String canonical=VideoLinks.normalize(args.getString("url"));
        String video=args.getString("video");
        String audio=args.getString("audio");
        if(canonical==null || !https(video) || (audio!=null && !https(audio))) throw new IllegalArgumentException();
        Bundle extras=new Bundle(); extras.putString("quality",args.getString("quality","Automatisch"));
        MediaMetadata.Builder metadata=new MediaMetadata.Builder().setTitle(args.getString("title","Video"))
            .setArtist(args.getString("artist","")).setExtras(extras);
        String artwork=args.getString("artwork");
        if(https(artwork)) metadata.setArtworkUri(android.net.Uri.parse(artwork));
        MediaItem item=new MediaItem.Builder().setMediaId(canonical).setUri(video)
            .setMimeType(args.getString("mime","video/mp4")).setMediaMetadata(metadata.build()).build();
        MediaSource source=sources.createMediaSource(item);
        if(audio!=null) source=new MergingMediaSource(true,source,sources.createMediaSource(MediaItem.fromUri(audio)));
        Intent intent=new Intent(this,PlayerActivity.class).putExtra("url",canonical)
            .setData(android.net.Uri.parse(canonical)).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        session.setSessionActivity(PendingIntent.getActivity(this,0,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        player.setMediaSource(source);
        player.seekTo(Math.max(0,args.getLong("position",0)));
        // The Activity sends play through MediaController after LOAD. This lets
        // MediaSessionService perform its foreground-start checks on Android 12.
        player.setPlayWhenReady(false);
        player.prepare();
    }
    private static boolean https(String value) {
        if(value==null) return false;
        try { java.net.URI uri=java.net.URI.create(value); return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost()!=null; }
        catch(IllegalArgumentException error) { return false; }
    }
    @Override public MediaSession onGetSession(MediaSession.ControllerInfo controller) { return session; }
    @Override public void onTaskRemoved(Intent rootIntent) {
        if(!isPlaybackOngoing()) { player.stop(); stopSelf(); }
    }
    @Override public void onDestroy() {
        if(session!=null) { session.release(); session=null; }
        if(player!=null) { player.release(); player=null; }
        super.onDestroy();
    }
}
