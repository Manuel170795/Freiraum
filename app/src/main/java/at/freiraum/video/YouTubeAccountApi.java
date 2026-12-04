package at.freiraum.video;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Uses a separate client: bearer tokens are sent only to the official account API. */
final class YouTubeAccountApi {
    static final String SCOPE="https://www.googleapis.com/auth/youtube.readonly";
    private final OkHttpClient client=new OkHttpClient.Builder()
        .connectTimeout(20,java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30,java.util.concurrent.TimeUnit.SECONDS)
        .callTimeout(40,java.util.concurrent.TimeUnit.SECONDS).followRedirects(false).build();
    static final class ApiError extends IOException {
        final int code; final String reason;
        ApiError(int code,String reason) { super("YouTube API HTTP "+code); this.code=code; this.reason=reason; }
    }
    static final class Entry {
        final String id,title,kind;
        Entry(String id,String title,String kind) { this.id=id; this.title=title; this.kind=kind; }
        @Override public String toString() { return title+"\n"+(kind.equals("channel")?"Kanal öffnen":kind.equals("playlist")?"Playlist öffnen":"Video abspielen"); }
    }
    static final class Page {
        final List<Entry> entries; final String next;
        Page(List<Entry> entries,String next) { this.entries=entries; this.next=next; }
    }
    private JSONObject get(String token,String resource,String... pairs) throws IOException,JSONException {
        if(token==null || token.isEmpty()) throw new ApiError(401,"authRequired");
        HttpUrl.Builder url=HttpUrl.get("https://www.googleapis.com/youtube/v3/"+resource).newBuilder();
        for(int i=0;i<pairs.length;i+=2) if(pairs[i+1]!=null && !pairs[i+1].isEmpty()) url.addQueryParameter(pairs[i],pairs[i+1]);
        Request request=new Request.Builder().url(url.build()).header("Authorization","Bearer "+token).build();
        try(Response response=client.newCall(request).execute()) {
            String body=response.body()==null?"{}":response.body().string();
            if(!response.isSuccessful()) {
                String reason="unknown";
                try { reason=new JSONObject(body).getJSONObject("error").getJSONArray("errors").getJSONObject(0).optString("reason","unknown"); }
                catch(JSONException ignored) { }
                throw new ApiError(response.code(),reason);
            }
            return new JSONObject(body);
        }
    }
    String channelName(String token) throws IOException,JSONException {
        JSONArray items=get(token,"channels","part","snippet","mine","true").optJSONArray("items");
        return items==null || items.length()==0?"YouTube-Konto":items.getJSONObject(0).getJSONObject("snippet").optString("title","YouTube-Konto");
    }
    Page subscriptions(String token,String page) throws IOException,JSONException {
        return parse(get(token,"subscriptions","part","snippet","mine","true","maxResults","50","pageToken",page,"order","alphabetical"),"channel");
    }
    Page playlists(String token,String page) throws IOException,JSONException {
        return parse(get(token,"playlists","part","snippet","mine","true","maxResults","50","pageToken",page),"playlist");
    }
    Page playlistVideos(String token,String id,String page) throws IOException,JSONException {
        return parse(get(token,"playlistItems","part","snippet,contentDetails","playlistId",id,"maxResults","50","pageToken",page),"video");
    }
    String uploads(String token,String channel) throws IOException,JSONException {
        JSONArray items=get(token,"channels","part","contentDetails","id",channel).optJSONArray("items");
        if(items==null || items.length()==0) throw new IOException("Kanal nicht verfügbar");
        return items.getJSONObject(0).getJSONObject("contentDetails").getJSONObject("relatedPlaylists").getString("uploads");
    }
    static Page parse(JSONObject json,String kind) throws JSONException {
        List<Entry> entries=new ArrayList<>(); JSONArray items=json.optJSONArray("items");
        if(items!=null) for(int i=0;i<items.length();i++) {
            JSONObject item=items.optJSONObject(i);
            if(item==null) continue;
            JSONObject snippet=item.optJSONObject("snippet"); if(snippet==null) continue;
            String id;
            if(kind.equals("channel")) { JSONObject resource=snippet.optJSONObject("resourceId"); id=resource==null?"":resource.optString("channelId",""); }
            else if(kind.equals("video")) { JSONObject detail=item.optJSONObject("contentDetails"); id=detail==null?"":detail.optString("videoId",""); }
            else id=item.optString("id","");
            String title=snippet.optString("title","");
            if(id.isEmpty() || title.isEmpty() || title.equals("Deleted video") || title.equals("Private video")) continue;
            entries.add(new Entry(id,title,kind));
        }
        return new Page(entries,json.optString("nextPageToken",""));
    }
    void revoke(String token) throws IOException {
        Request request=new Request.Builder().url("https://oauth2.googleapis.com/revoke")
            .post(new okhttp3.FormBody.Builder().add("token",token).build()).build();
        try(Response response=client.newCall(request).execute()) {
            if(!response.isSuccessful()) throw new IOException("Widerruf fehlgeschlagen");
        }
    }
}
