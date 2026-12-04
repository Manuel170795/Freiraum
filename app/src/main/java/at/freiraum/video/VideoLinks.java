package at.freiraum.video;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

public final class VideoLinks {
    private VideoLinks() {}
    public static String normalize(String text) {
        if (text == null) return null;
        String input = text.trim();
        if (input.matches("[a-zA-Z0-9_-]{11}")) return "https://www.youtube.com/watch?v=" + input;
        try {
            URI uri = URI.create(input);
            if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme())) return null;
            String host = uri.getHost();
            if (host == null) return null;
            host = host.toLowerCase(java.util.Locale.ROOT);
            String id = null;
            if (host.equals("youtu.be")) id = uri.getPath().substring(1).split("/")[0];
            else if (host.equals("youtube.com") || host.endsWith(".youtube.com")) {
                String path = uri.getPath();
                if (path.startsWith("/shorts/") || path.startsWith("/live/") || path.startsWith("/embed/")) id = path.split("/")[2];
                else if (path.equals("/watch") && uri.getRawQuery() != null) {
                    for (String pair : uri.getRawQuery().split("&")) {
                        if (pair.startsWith("v=")) id = URLDecoder.decode(pair.substring(2), StandardCharsets.UTF_8.name());
                    }
                }
            }
            return id != null && id.matches("[a-zA-Z0-9_-]{11}") ? "https://www.youtube.com/watch?v=" + id : null;
        } catch (Exception ignored) { return null; }
    }
}
