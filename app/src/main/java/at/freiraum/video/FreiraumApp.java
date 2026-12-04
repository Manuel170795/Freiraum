package at.freiraum.video;

import android.app.Application;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.localization.ContentCountry;
import org.schabi.newpipe.extractor.localization.Localization;

public final class FreiraumApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        NewPipe.init(new ExtractorDownloader(), new Localization("de", "AT"), new ContentCountry("AT"));
    }
}
