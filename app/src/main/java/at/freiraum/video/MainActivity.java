package at.freiraum.video;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.util.LruCache;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.ServiceList;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchInfo;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final ExecutorService images = Executors.newFixedThreadPool(3);
    private final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(12 * 1024) {
        @Override protected int sizeOf(String key, Bitmap value) { return value.getByteCount() / 1024; }
    };
    private final List<StreamInfoItem> videos = new ArrayList<>();
    private final VideoAdapter adapter = new VideoAdapter();
    private EditText input;
    private TextView status, emptyTitle, emptyBody;
    private LinearLayout empty;
    private ProgressBar progress;
    private Button more;
    private RecyclerView list;
    private SearchQueryHandler queryHandler;
    private Page nextPage;
    private boolean loading;
    private int generation;
    private String currentQuery = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Ui.BG);
        setContentView(root); Ui.insets(root);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(10),dp(20),0);
        root.addView(content, new LinearLayout.LayoutParams(-1,-1));

        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo = Ui.text(this,"▶  freiraum",30,Ui.TEXT,true);
        logo.setLetterSpacing(-0.04f);
        header.addView(logo, new LinearLayout.LayoutParams(0,dp(60),1));
        Button about = Ui.button(this,"Info",false); about.setContentDescription("Informationen zur App");
        about.setOnClickListener(v -> showAbout()); header.addView(about,new LinearLayout.LayoutParams(dp(64),dp(42)));
        content.addView(header);
        TextView sub = Ui.text(this,"Mehr Video. Weniger Unterbrechung.",14,Ui.MUTED,false);
        sub.setPadding(0,0,0,dp(24)); content.addView(sub);
        Button account=Ui.button(this,"YouTube-Konto · Abos & Playlists",false);
        account.setOnClickListener(v->startActivity(new Intent(this,AccountActivity.class)));
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(48)); ap.bottomMargin=dp(14); content.addView(account,ap);

        LinearLayout search = new LinearLayout(this); search.setGravity(Gravity.CENTER_VERTICAL);
        input = new EditText(this); input.setSingleLine(true); input.setTextColor(Ui.TEXT);
        input.setHintTextColor(Ui.MUTED); input.setTextSize(15); input.setHint("Videos suchen oder Link einfügen");
        input.setInputType(InputType.TYPE_CLASS_TEXT); input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setPadding(dp(16),0,dp(12),0); input.setBackground(Ui.background(Ui.SURFACE,dp(14)));
        search.addView(input,new LinearLayout.LayoutParams(0,dp(54),1));
        Button go = Ui.button(this,"Suchen",true);
        LinearLayout.LayoutParams goParams = new LinearLayout.LayoutParams(-2,dp(54)); goParams.leftMargin=dp(8);
        search.addView(go,goParams); content.addView(search);
        go.setOnClickListener(v -> submit());
        input.setOnEditorActionListener((v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) { submit(); return true; } return false;
        });

        LinearLayout meta = new LinearLayout(this); meta.setGravity(Gravity.CENTER_VERTICAL);
        status = Ui.text(this,"ENTDECKEN",11,Ui.MUTED,true); status.setLetterSpacing(0.13f);
        meta.addView(status,new LinearLayout.LayoutParams(0,dp(50),1));
        progress = new ProgressBar(this); progress.setVisibility(View.GONE);
        meta.addView(progress,new LinearLayout.LayoutParams(dp(22),dp(22))); content.addView(meta);

        FrameLayout results = new FrameLayout(this);
        content.addView(results,new LinearLayout.LayoutParams(-1,0,1));
        list = new RecyclerView(this); list.setLayoutManager(new LinearLayoutManager(this));
        list.setAdapter(adapter); list.setClipToPadding(false); list.setPadding(0,0,0,dp(12));
        results.addView(list,new FrameLayout.LayoutParams(-1,-1));
        empty = new LinearLayout(this); empty.setOrientation(LinearLayout.VERTICAL); empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(18),dp(24),dp(18),dp(60));
        TextView mark = Ui.text(this,"▶",52,Ui.ACCENT,true); mark.setGravity(Gravity.CENTER);
        empty.addView(mark);
        emptyTitle = Ui.text(this,"Was möchtest du sehen?",23,Ui.TEXT,true);
        emptyTitle.setGravity(Gravity.CENTER); emptyTitle.setPadding(0,dp(24),0,dp(12)); empty.addView(emptyTitle);
        emptyBody = Ui.text(this,"Suche nach Musik, Wissen oder deinem\nnächsten Lieblingsvideo. Ohne Konto.",15,Ui.MUTED,false);
        emptyBody.setGravity(Gravity.CENTER); emptyBody.setLineSpacing(dp(5),1); empty.addView(emptyBody);
        results.addView(empty,new FrameLayout.LayoutParams(-1,-1));

        more = Ui.button(this,"Weitere Videos laden",false); more.setVisibility(View.GONE);
        more.setOnClickListener(v -> loadMore());
        LinearLayout.LayoutParams moreParams = new LinearLayout.LayoutParams(-1,dp(48)); moreParams.bottomMargin=dp(12);
        content.addView(more,moreParams);

        if (state != null && !state.getString("query", "").isEmpty()) {
            input.setText(state.getString("query")); submit();
        } else if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            String shared = getIntent().getStringExtra(Intent.EXTRA_TEXT);
            if (shared != null) { input.setText(shared); submit(); }
        }
    }

    private int dp(float v) { return Ui.dp(this,v); }
    private void showAbout() {
        new AlertDialog.Builder(this).setTitle("Freiraum 1.1.1")
            .setMessage("Ein unabhängiger Video-Player. Kein YouTube-Konto erforderlich.\n\nSuche und Wiedergabe basieren auf NewPipe Extractor (GPLv3+). Player: AndroidX Media3 (Apache 2.0). Netzwerk: OkHttp (Apache 2.0).\n\nSuchanfragen, Videoabrufe und Vorschaubilder werden direkt an YouTube beziehungsweise Google übermittelt. Die App enthält keine eigene Werbung und keine Analyse- oder Tracking-SDKs.\n\nPrivate, kostenpflichtige, alters- oder regional gesperrte Videos sind möglicherweise nicht verfügbar. Änderungen bei YouTube können ein App-Update erforderlich machen. In Videos enthaltene Sponsoring-Segmente werden nicht entfernt.\n\nKeine offizielle App von YouTube oder Google. Der vollständige Quellcode und die Lizenz liegen der APK bei.")
            .setPositiveButton("Verstanden",null).show();
    }

    private void submit() {
        String text = input.getText().toString().trim();
        if (text.isEmpty()) { input.setError("Gib einen Suchbegriff ein"); return; }
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(input.getWindowToken(),0);
        String link = text.startsWith("http") ? VideoLinks.normalize(text) : null;
        if (link != null) { openVideo(link); return; }
        currentQuery = text; int token = ++generation;
        int previousCount=videos.size(); videos.clear(); adapter.notifyItemRangeRemoved(0,previousCount); nextPage=null;
        empty.setVisibility(View.GONE); list.setVisibility(View.VISIBLE);
        status.setText("SUCHE LÄUFT …"); setLoading(true);
        network.execute(() -> {
            try {
                SearchQueryHandler handler = ServiceList.YouTube.getSearchQHFactory()
                    .fromQuery(text, Collections.singletonList("videos"), "");
                SearchInfo info = SearchInfo.getInfo(ServiceList.YouTube,handler);
                runOnUiThread(() -> {
                    if (isDestroyed() || token != generation) return;
                    queryHandler=handler; nextPage=info.getNextPage(); append(info.getRelatedItems());
                    setLoading(false); list.scrollToPosition(0);
                    if (videos.isEmpty()) showEmpty("Keine Videos gefunden","Versuche einen anderen Suchbegriff.");
                });
            } catch (Exception error) { fail(error,token); }
        });
    }

    private void loadMore() {
        if (loading || !Page.isValid(nextPage) || queryHandler == null) return;
        int token=generation; SearchQueryHandler handler=queryHandler; Page page=nextPage;
        setLoading(true);
        network.execute(() -> {
            try {
                org.schabi.newpipe.extractor.ListExtractor.InfoItemsPage<InfoItem> result =
                    SearchInfo.getMoreItems(ServiceList.YouTube,handler,page);
                runOnUiThread(() -> {
                    if (isDestroyed() || token != generation) return;
                    nextPage=result.getNextPage(); append(result.getItems()); setLoading(false);
                });
            } catch (Exception error) { fail(error,token); }
        });
    }

    private void append(List<InfoItem> items) {
        int start=videos.size();
        for (InfoItem item:items) if (item instanceof StreamInfoItem) videos.add((StreamInfoItem)item);
        adapter.notifyItemRangeInserted(start,videos.size()-start);
        status.setText(videos.size()+" VIDEOS · "+currentQuery);
    }
    private void setLoading(boolean value) {
        loading=value; progress.setVisibility(value?View.VISIBLE:View.GONE);
        more.setVisibility(!value && Page.isValid(nextPage)?View.VISIBLE:View.GONE);
    }
    private void showEmpty(String title,String message) {
        emptyTitle.setText(title); emptyBody.setText(message); empty.setVisibility(View.VISIBLE);
        list.setVisibility(View.GONE);
    }
    private void fail(Exception error,int token) {
        runOnUiThread(() -> {
            if (isDestroyed() || token != generation) return;
            setLoading(false); status.setText("ABRUF FEHLGESCHLAGEN");
            if (videos.isEmpty()) showEmpty("Suche gerade nicht möglich",Ui.error(error));
            else new AlertDialog.Builder(this).setTitle("Weitere Videos").setMessage(Ui.error(error))
                .setPositiveButton("Erneut versuchen",(d,w)->loadMore()).setNegativeButton("Schließen",null).show();
        });
    }
    private void openVideo(String url) { startActivity(new Intent(this,PlayerActivity.class).putExtra("url",url)); }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("query",currentQuery); super.onSaveInstanceState(out); }
    @Override protected void onDestroy() { generation++; network.shutdownNow(); images.shutdownNow(); super.onDestroy(); }

    private static String duration(long seconds) {
        if(seconds<0) return "LIVE";
        return seconds>=3600 ? String.format(java.util.Locale.ROOT,"%d:%02d:%02d",seconds/3600,(seconds%3600)/60,seconds%60)
            : String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60);
    }

    private final class VideoAdapter extends RecyclerView.Adapter<VideoHolder> {
        @Override public int getItemCount() { return videos.size(); }
        @Override public VideoHolder onCreateViewHolder(ViewGroup parent,int type) {
            LinearLayout card=new LinearLayout(MainActivity.this); card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(Ui.background(Ui.SURFACE,dp(18))); card.setClipToOutline(true);
            RecyclerView.LayoutParams params=new RecyclerView.LayoutParams(-1,-2); params.bottomMargin=dp(18); card.setLayoutParams(params);
            FrameLayout thumb=new FrameLayout(MainActivity.this);
            ImageView image=new ImageView(MainActivity.this); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            image.setBackgroundColor(android.graphics.Color.rgb(38,45,49));
            thumb.addView(image,new FrameLayout.LayoutParams(-1,-1));
            TextView time=Ui.text(MainActivity.this,"",11,Ui.TEXT,true);
            time.setPadding(dp(7),dp(3),dp(7),dp(3)); time.setBackground(Ui.background(0xdd111416,dp(5)));
            FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.END);
            tp.setMargins(0,0,dp(10),dp(10)); thumb.addView(time,tp);
            int width=getResources().getDisplayMetrics().widthPixels-dp(40);
            card.addView(thumb,new LinearLayout.LayoutParams(-1,Math.min(dp(250),width*9/16)));
            TextView title=Ui.text(MainActivity.this,"",17,Ui.TEXT,true); title.setMaxLines(2);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END); title.setPadding(dp(14),dp(13),dp(14),dp(6));
            card.addView(title);
            TextView channel=Ui.text(MainActivity.this,"",13,Ui.MUTED,false); channel.setMaxLines(1);
            channel.setEllipsize(android.text.TextUtils.TruncateAt.END); channel.setPadding(dp(14),0,dp(14),dp(16)); card.addView(channel);
            return new VideoHolder(card,image,title,channel,time);
        }
        @Override public void onBindViewHolder(VideoHolder holder,int position) {
            StreamInfoItem video=videos.get(position);
            holder.title.setText(video.getName()); holder.channel.setText(video.getUploaderName());
            holder.time.setText(duration(video.getDuration())); holder.itemView.setOnClickListener(v->openVideo(video.getUrl()));
            String url=video.getThumbnails().isEmpty()?"":video.getThumbnails().get(0).getUrl();
            holder.image.setTag(url); holder.image.setImageDrawable(null);
            if(url.isEmpty()) return;
            Bitmap cached=cache.get(url); if(cached!=null) { holder.image.setImageBitmap(cached); return; }
            images.execute(() -> {
                try(okhttp3.Response response=ExtractorDownloader.CLIENT.newCall(new okhttp3.Request.Builder().url(url).build()).execute()) {
                    if(!response.isSuccessful() || response.body()==null) return;
                    Bitmap bitmap=BitmapFactory.decodeStream(response.body().byteStream());
                    if(bitmap==null) return; cache.put(url,bitmap);
                    runOnUiThread(()-> { if(!isDestroyed() && url.equals(holder.image.getTag())) holder.image.setImageBitmap(bitmap); });
                } catch(Exception ignored) { /* A missing thumbnail must not hide a playable result. */ }
            });
        }
        @Override public void onViewRecycled(VideoHolder holder) { holder.image.setTag(null); holder.image.setImageDrawable(null); }
    }
    private static final class VideoHolder extends RecyclerView.ViewHolder {
        final ImageView image; final TextView title,channel,time;
        VideoHolder(View view,ImageView i,TextView t,TextView c,TextView d) { super(view); image=i; title=t; channel=c; time=d; }
    }
}
