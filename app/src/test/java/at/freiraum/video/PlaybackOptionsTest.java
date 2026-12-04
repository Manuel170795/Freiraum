package at.freiraum.video;

import java.util.Arrays;
import org.junit.Test;
import static org.junit.Assert.*;

public class PlaybackOptionsTest {
    @Test public void defaultsToFullHdMp4RatherThanVeryLargeStream() {
        assertEquals(2,PlaybackOptions.preferred(Arrays.asList(
            new PlaybackOptions.Option("4K","https://example.com/4k",null,"video/mp4",2160),
            new PlaybackOptions.Option("1080 WebM","https://example.com/webm",null,"video/webm",1080),
            new PlaybackOptions.Option("1080 MP4","https://example.com/mp4",null,"video/mp4",1080))));
    }
    @Test public void prefersAdaptiveHlsWhenAvailable() {
        assertEquals(1,PlaybackOptions.preferred(Arrays.asList(
            new PlaybackOptions.Option("1080","https://example.com/video",null,"video/mp4",1080),
            new PlaybackOptions.Option("HLS","https://example.com/live.m3u8",null,"application/x-mpegURL",0))));
    }
}
