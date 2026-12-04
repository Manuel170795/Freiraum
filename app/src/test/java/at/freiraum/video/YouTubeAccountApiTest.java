package at.freiraum.video;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class YouTubeAccountApiTest {
    @Test public void subscriptionsUseChannelIdRatherThanSubscriptionId() throws Exception {
        YouTubeAccountApi.Page page=YouTubeAccountApi.parse(new JSONObject("{\"nextPageToken\":\"next\",\"items\":[{\"id\":\"subscription-id\",\"snippet\":{\"title\":\"Kanal\",\"resourceId\":{\"channelId\":\"channel-id\"}}}]}"),"channel");
        assertEquals("channel-id",page.entries.get(0).id);
        assertEquals("next",page.next);
    }
    @Test public void playlistSkipsUnavailableVideosAndKeepsPlayableIds() throws Exception {
        YouTubeAccountApi.Page page=YouTubeAccountApi.parse(new JSONObject("{\"items\":[{\"snippet\":{\"title\":\"Private video\"},\"contentDetails\":{\"videoId\":\"private\"}},{\"snippet\":{\"title\":\"Hallo\"},\"contentDetails\":{\"videoId\":\"jNQXAC9IVRw\"}},{\"id\":\"broken\"}]}"),"video");
        assertEquals(1,page.entries.size());
        assertEquals("jNQXAC9IVRw",page.entries.get(0).id);
        assertEquals("video",page.entries.get(0).kind);
        assertEquals("",page.next);
    }
    @Test public void emptyAccountIsAnEmptyPage() throws Exception {
        assertTrue(YouTubeAccountApi.parse(new JSONObject("{}"),"playlist").entries.isEmpty());
    }
}
