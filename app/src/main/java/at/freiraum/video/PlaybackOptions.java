package at.freiraum.video;

import org.schabi.newpipe.extractor.MediaFormat;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.VideoStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class PlaybackOptions {
    public static final class Option {
        public final String label, videoUrl, audioUrl, mime;
        public final int height;
        Option(String label, String videoUrl, String audioUrl, String mime, int height) {
            this.label=label; this.videoUrl=videoUrl; this.audioUrl=audioUrl; this.mime=mime; this.height=height;
        }
    }
    private PlaybackOptions() {}
    public static List<Option> from(StreamInfo info) {
        List<Option> options=new ArrayList<>();
        AudioStream audio=info.getAudioStreams().stream()
            .filter(a->a.isUrl() && a.getDeliveryMethod()==DeliveryMethod.PROGRESSIVE_HTTP)
            .max(Comparator.comparingInt(a->(a.getFormat()==MediaFormat.M4A?1000000:0)+a.getAverageBitrate())).orElse(null);
        for(VideoStream video:info.getVideoStreams()) add(options,video,null);
        if(audio!=null) for(VideoStream video:info.getVideoOnlyStreams()) add(options,video,audio);
        options.sort(Comparator.comparingInt((Option option)->option.height).reversed());
        if(info.getHlsUrl()!=null && !info.getHlsUrl().isEmpty()) {
            options.add(0,new Option("Automatisch (HLS)",info.getHlsUrl(),null,"application/x-mpegURL",0));
        }
        if(options.isEmpty() && info.getDashMpdUrl()!=null && !info.getDashMpdUrl().isEmpty()) {
            options.add(new Option("Automatisch (DASH)",info.getDashMpdUrl(),null,"application/dash+xml",0));
        }
        return options;
    }
    private static void add(List<Option> options,VideoStream video,AudioStream audio) {
        if(!video.isUrl() || video.getDeliveryMethod()!=DeliveryMethod.PROGRESSIVE_HTTP) return;
        String mime=video.getFormat()==null?"video/mp4":video.getFormat().getMimeType();
        String label=video.getResolution()+" · "+(video.getFormat()==MediaFormat.MPEG_4?"MP4":"WebM")
            +(audio==null?"":" + Audio");
        options.add(new Option(label,video.getContent(),audio==null?null:audio.getContent(),mime,video.getHeight()));
    }
    public static int preferred(List<Option> options) {
        for(int i=0;i<options.size();i++) if(options.get(i).height==0) return i;
        for(int i=0;i<options.size();i++) if(options.get(i).height<=1080 && "video/mp4".equals(options.get(i).mime)) return i;
        return 0;
    }
}
