package at.freiraum.video;

import java.util.Collections;
import java.util.List;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.ListExtractor;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.localization.ContentCountry;
import org.schabi.newpipe.extractor.localization.Localization;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;

public final class LiveCheck {
    public static void main(String[] args) throws Exception {
        NewPipe.init(new ExtractorDownloader(),new Localization("de","AT"),new ContentCountry("AT"));
        SearchQueryHandler query=ServiceList.YouTube.getSearchQHFactory().fromQuery("Natur Dokumentation",Collections.singletonList("videos"),"");
        SearchInfo search=SearchInfo.getInfo(ServiceList.YouTube,query);
        long count=search.getRelatedItems().stream().filter(i->i instanceof StreamInfoItem).count();
        if(count==0) throw new AssertionError("Search returned no videos");
        System.out.println("LIVE SEARCH PASS: "+count+" video results");
        if(search.hasNextPage()) {
            ListExtractor.InfoItemsPage<InfoItem> page=SearchInfo.getMoreItems(ServiceList.YouTube,query,search.getNextPage());
            if(page.getItems().isEmpty()) throw new AssertionError("Pagination returned no results");
            System.out.println("LIVE PAGINATION PASS: "+page.getItems().size()+" more results");
        }
        StreamInfo info=StreamInfo.getInfo(ServiceList.YouTube,"https://www.youtube.com/watch?v=jNQXAC9IVRw");
        List<PlaybackOptions.Option> options=PlaybackOptions.from(info);
        if(options.isEmpty()) throw new AssertionError("No playable options");
        PlaybackOptions.Option selected=options.get(PlaybackOptions.preferred(options));
        System.out.println("LIVE EXTRACTION PASS: "+info.getName()+", "+options.size()+" options, selected "+selected.label);
        Throwable failure=null;
        for(PlaybackOptions.Option option:options) {
            try {
                System.out.println("CHECKING MEDIA: "+option.label);
                checkMedia(option.videoUrl);
                if(option.audioUrl!=null) checkMedia(option.audioUrl);
                System.out.println("LIVE PLAYABLE OPTION PASS: "+option.label);
                return;
            } catch(Exception | AssertionError error) {
                failure=error;
                System.out.println("MEDIA OPTION FAILED: "+option.label+" ("+error.getMessage()+")");
            }
        }
        throw new AssertionError("None of the extracted options could fetch media",failure);
    }
    private static void checkMedia(String url) throws Exception { checkMedia(url,0); }
    private static void checkMedia(String url,int depth) throws Exception {
        if(depth>4) throw new AssertionError("Too many nested HLS playlists");
        okhttp3.Request.Builder builder=new okhttp3.Request.Builder().url(url)
            .header("User-Agent",ExtractorDownloader.USER_AGENT);
        if(depth==0 && !url.contains("/manifest/")) builder.header("Range","bytes=0-1023");
        okhttp3.Request request=builder.build();
        try(okhttp3.Response response=MediaRequests.CLIENT.newCall(request).execute()) {
            if(!response.isSuccessful() || response.body()==null) throw new AssertionError("Media HTTP "+response.code());
            String preview=response.peekBody(512000).string();
            if(preview.startsWith("#EXTM3U")) {
                String next=null;
                for(String line:preview.split("\\r?\\n")) {
                    line=line.trim();
                    if(!line.isEmpty() && !line.startsWith("#")) { next=line; break; }
                }
                if(next==null) throw new AssertionError("HLS playlist contains no media URI");
                System.out.println("LIVE HLS PLAYLIST PASS: following "+(preview.contains("#EXT-X-STREAM-INF")?"variant":"media segment"));
                checkMedia(java.net.URI.create(url).resolve(next).toString(),depth+1);
                return;
            }
            byte[] buffer=new byte[1024]; int count=response.body().byteStream().read(buffer);
            if(count<=0) throw new AssertionError("Empty media response");
            System.out.println("LIVE MEDIA PASS: HTTP "+response.code()+", read "+count+" bytes");
        }
    }
}
