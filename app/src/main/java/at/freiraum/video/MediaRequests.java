package at.freiraum.video;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper;

/** Supplies the client-specific transport required by the extractor's streaming URLs. */
public final class MediaRequests {
    public static final OkHttpClient CLIENT=ExtractorDownloader.CLIENT.newBuilder()
        .addInterceptor(chain->chain.proceed(adapt(chain.request()))).build();
    private MediaRequests() {}
    public static Request adapt(Request original) {
        String url=original.url().toString();
        Request.Builder request=original.newBuilder();
        if(original.url().host().endsWith(".googlevideo.com")) {
            request.header("User-Agent",YoutubeParsingHelper.isVisionOsStreamingUrl(url)
                ?YoutubeParsingHelper.getVisionOsUserAgent(null):ExtractorDownloader.USER_AGENT);
            request.header("Accept-Encoding","identity").header("TE","trailers");
            if(YoutubeParsingHelper.isWebStreamingUrl(url)) {
                request.header("Origin","https://www.youtube.com").header("Referer","https://www.youtube.com/")
                    .header("Sec-Fetch-Dest","empty").header("Sec-Fetch-Mode","cors").header("Sec-Fetch-Site","cross-site");
            }
            if(original.url().encodedPath().contains("/videoplayback")) {
                request.post(RequestBody.create(new byte[]{0x78,0},null));
            }
        }
        return request.build();
    }
}
