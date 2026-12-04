package at.freiraum.video;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException;

public final class ExtractorDownloader extends Downloader {
    public static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    public static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS).readTimeout(35, TimeUnit.SECONDS)
            .callTimeout(50, TimeUnit.SECONDS).build();

    @Override public Response execute(Request request) throws IOException, ReCaptchaException {
        okhttp3.Request.Builder builder = new okhttp3.Request.Builder().url(request.url())
                .header("User-Agent", USER_AGENT);
        for (Map.Entry<String, List<String>> header : request.headers().entrySet()) {
            builder.removeHeader(header.getKey());
            for (String value : header.getValue()) builder.addHeader(header.getKey(), value);
        }
        byte[] bytes = request.dataToSend();
        RequestBody body = bytes == null ? null : RequestBody.create(bytes, null);
        if (body == null && (request.httpMethod().equals("POST") || request.httpMethod().equals("PUT"))) {
            body = RequestBody.create(new byte[0], null);
        }
        builder.method(request.httpMethod(), body);
        try (okhttp3.Response response = CLIENT.newCall(builder.build()).execute()) {
            if (response.code() == 429) throw new ReCaptchaException("YouTube verlangt eine Sicherheitsprüfung. Bitte später oder über ein anderes Netzwerk versuchen.", request.url());
            return new Response(response.code(), response.message(), response.headers().toMultimap(),
                    response.body() == null ? "" : response.body().string(), response.request().url().toString());
        }
    }
}
