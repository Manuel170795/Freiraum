package at.freiraum.video;

import org.junit.Test;
import static org.junit.Assert.*;

public class VideoLinksTest {
    private static final String EXPECTED="https://www.youtube.com/watch?v=jNQXAC9IVRw";
    @Test public void acceptsCommonSharedLinks() {
        assertEquals(EXPECTED,VideoLinks.normalize("https://youtu.be/jNQXAC9IVRw?t=10"));
        assertEquals(EXPECTED,VideoLinks.normalize("https://m.youtube.com/watch?feature=shared&v=jNQXAC9IVRw"));
        assertEquals(EXPECTED,VideoLinks.normalize("https://www.youtube.com/shorts/jNQXAC9IVRw?si=test"));
        assertEquals(EXPECTED,VideoLinks.normalize("https://youtube.com/live/jNQXAC9IVRw"));
    }
    @Test public void rejectsForeignHostsAndInvalidPaths() {
        assertNull(VideoLinks.normalize("https://youtube.com.evil.example/watch?v=jNQXAC9IVRw"));
        assertNull(VideoLinks.normalize("javascript:alert(1)"));
        assertNull(VideoLinks.normalize("https://youtube.com/shorts/"));
        assertNull(VideoLinks.normalize("https://youtu.be/too-short"));
        assertNull(VideoLinks.normalize(null));
    }
}
