package at.freiraum.video;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.ClearTokenRequest;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AccountActivity extends Activity {
    private static final int AUTH=501;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final YouTubeAccountApi api=new YouTubeAccountApi();
    private ArrayAdapter<YouTubeAccountApi.Entry> adapter;
    private TextView status;
    private Button connect,subscriptions,playlists,disconnect,more;
    private ProgressBar progress;
    private SharedPreferences preferences;
    private String pending="profile",mode="subscriptions",playlistId="",nextPage="";
    private boolean busy,waitingForAuthorization;
    private int generation;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state); preferences=getSharedPreferences("youtube-account",MODE_PRIVATE);
        if(state!=null) { pending=state.getString("pending","profile"); mode=state.getString("mode","subscriptions"); playlistId=state.getString("playlistId",""); }
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Ui.BG);
        setContentView(root); Ui.insets(root);
        LinearLayout content=new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20),dp(16),dp(20),dp(16)); root.addView(content,new LinearLayout.LayoutParams(-1,-1));
        Button back=Ui.button(this,"‹  Zurück zur Suche",false); back.setOnClickListener(v->finish()); content.addView(back);
        TextView heading=Ui.text(this,"Dein YouTube-Konto",26,Ui.TEXT,true); heading.setPadding(0,dp(26),0,dp(14)); content.addView(heading);
        TextView explanation=Ui.text(this,"Abos und eigene Playlists an einem Ort. Google fragt dich nach Lesezugriff. Freiraum erhält kein Passwort und verändert dein Konto nicht.",14,Ui.MUTED,false);
        explanation.setLineSpacing(dp(4),1); content.addView(explanation);
        status=Ui.text(this,preferences.getBoolean("linked",false)?"Zuletzt verknüpft: "+preferences.getString("name","YouTube-Konto")+". Zum Laden Zugriff bestätigen.":"Noch kein Konto verknüpft.",14,Ui.TEXT,false);
        status.setPadding(0,dp(20),0,dp(12)); content.addView(status);
        connect=Ui.button(this,"Mit Google verknüpfen",true); connect.setOnClickListener(v->authorize("profile")); content.addView(connect);
        LinearLayout tabs=new LinearLayout(this); tabs.setPadding(0,dp(14),0,dp(14));
        subscriptions=Ui.button(this,"Meine Abos",false); subscriptions.setOnClickListener(v->{ mode="subscriptions"; authorize("load"); });
        playlists=Ui.button(this,"Meine Playlists",false); playlists.setOnClickListener(v->{ mode="playlists"; authorize("load"); });
        tabs.addView(subscriptions,new LinearLayout.LayoutParams(0,dp(48),1));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(0,dp(48),1); pp.leftMargin=dp(8); tabs.addView(playlists,pp); content.addView(tabs);
        progress=new ProgressBar(this); progress.setVisibility(View.GONE); content.addView(progress,new LinearLayout.LayoutParams(dp(28),dp(28)));
        ListView list=new ListView(this); list.setDividerHeight(dp(10)); list.setCacheColorHint(Ui.BG);
        adapter=new ArrayAdapter<YouTubeAccountApi.Entry>(this,android.R.layout.simple_list_item_1){
            @Override public View getView(int position,View convert,android.view.ViewGroup parent) {
                TextView view=(TextView)super.getView(position,convert,parent); view.setTextColor(Ui.TEXT); view.setTextSize(15);
                view.setPadding(dp(14),dp(16),dp(14),dp(16)); view.setBackground(Ui.background(Ui.SURFACE,dp(12))); return view;
            }
        };
        list.setAdapter(adapter); list.setOnItemClickListener((parent,view,position,id)->open(adapter.getItem(position)));
        content.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        more=Ui.button(this,"Weitere laden",false); more.setVisibility(View.GONE); more.setOnClickListener(v->authorize("more")); content.addView(more);
        disconnect=Ui.button(this,"Kontoverknüpfung trennen",false); disconnect.setOnClickListener(v->new AlertDialog.Builder(this)
            .setTitle("Verknüpfung trennen?").setMessage("Der Google-Zugriff wird widerrufen und die lokalen Kontoinformationen werden entfernt.")
            .setPositiveButton("Trennen",(d,w)->authorize("disconnect")).setNegativeButton("Abbrechen",null).show());
        LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,dp(48)); dp.topMargin=dp(12); content.addView(disconnect,dp);
        updateButtons();
        if(AccountSession.token()!=null) { status.setText("Verknüpft: "+preferences.getString("name","YouTube-Konto")); load(false); }
    }
    private int dp(float value) { return Ui.dp(this,value); }
    private void updateButtons() {
        connect.setEnabled(!busy); subscriptions.setEnabled(!busy); playlists.setEnabled(!busy);
        disconnect.setEnabled(!busy); disconnect.setVisibility(preferences.getBoolean("linked",false)?View.VISIBLE:View.GONE);
        more.setEnabled(!busy); more.setVisibility(!busy && !nextPage.isEmpty()?View.VISIBLE:View.GONE);
        progress.setVisibility(busy?View.VISIBLE:View.GONE);
    }
    private void setBusy(boolean value) { busy=value; updateButtons(); }
    private void authorize(String action) {
        if(busy) return; pending=action;
        if(AccountSession.token()!=null) { dispatch(); return; }
        if(GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this)!=ConnectionResult.SUCCESS) {
            status.setText("Für die Google-Anmeldung sind aktuelle Google Play-Dienste erforderlich. Die normale Suche funktioniert weiterhin."); return;
        }
        setBusy(true); waitingForAuthorization=true; status.setText("Google-Zugriff wird geprüft …");
        AuthorizationRequest request=AuthorizationRequest.builder()
            .setRequestedScopes(Collections.singletonList(new Scope(YouTubeAccountApi.SCOPE))).build();
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener(this,this::authorized).addOnFailureListener(this,this::authError);
    }
    private void authorized(AuthorizationResult result) {
        waitingForAuthorization=false;
        if(result.hasResolution()) {
            try {
                if(result.getPendingIntent()==null) throw new IllegalStateException();
                startIntentSenderForResult(result.getPendingIntent().getIntentSender(),AUTH,null,0,0,0);
            } catch(Exception error) { authError(error); }
            return;
        }
        if(result.getAccessToken()==null || !result.getGrantedScopes().contains(YouTubeAccountApi.SCOPE)) {
            setBusy(false); status.setText("Der YouTube-Lesezugriff wurde nicht freigegeben."); return;
        }
        AccountSession.set(result.getAccessToken()); preferences.edit().putBoolean("linked",true).apply();
        setBusy(false); dispatch();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request!=AUTH) return;
        waitingForAuthorization=false;
        if(data==null) {
            setBusy(false);
            status.setText("Google hat kein Anmeldeergebnis zurückgegeben (Android-Ergebnis "+result+"). Prüfe zuerst die Google-Cloud-Einrichtung für Freiraum. Ein Abbruch oder eine fehlgeschlagene Freigabe ist ebenfalls möglich.");
            return;
        }
        // A non-OK Activity result can still contain Google's actual error status.
        // Parse it before deciding whether the authorization was cancelled.
        try { authorized(Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(data)); }
        catch(ApiException error) { authError(error); }
    }
    private void authError(Exception error) {
        waitingForAuthorization=false;
        setBusy(false);
        int code=error instanceof ApiException?((ApiException)error).getStatusCode():-1;
        if(code==10) {
            status.setText("Google-Fehler 10: Die App-Registrierung passt nicht zu dieser APK oder fehlt. Registriere at.freiraum.video mit dem SHA-1 aus der Einrichtungsanleitung in Google Cloud.");
        } else if(code==16 || code==12501) {
            status.setText("Google hat die Kontofreigabe nicht abgeschlossen (Code "+code+"). Das kann ein Abbruch oder eine fehlgeschlagene Freigabe sein. Falls bisher nur die APK installiert wurde, fehlt noch die Google-Cloud-Einrichtung.");
        } else {
            status.setText("Google-Anmeldung fehlgeschlagen (Code "+code+"). Prüfe Internetzugang, Google-Freigabe und App-Einrichtung.");
        }
    }
    private void dispatch() {
        if(pending.equals("disconnect")) { disconnect(); return; }
        if(pending.equals("profile")) { profile(); return; }
        load(pending.equals("more"));
    }
    private void profile() {
        setBusy(true); int token=++generation; String access=AccountSession.token();
        worker.execute(()-> {
            try {
                String name=api.channelName(access);
                runOnUiThread(()-> { if(isDestroyed() || token!=generation) return;
                    preferences.edit().putString("name",name).putBoolean("linked",true).apply();
                    setBusy(false); status.setText("Verknüpft: "+name); mode="subscriptions"; load(false);
                });
            } catch(Exception error) { fail(error,token); }
        });
    }
    private void load(boolean append) {
        if(busy) return;
        setBusy(true); int token=++generation; String access=AccountSession.token(),currentMode=mode,id=playlistId,page=append?nextPage:"";
        if(!append) { adapter.clear(); nextPage=""; }
        status.setText(currentMode.equals("subscriptions")?"Abos werden geladen …":currentMode.equals("playlists")?"Playlists werden geladen …":"Videos werden geladen …");
        worker.execute(()-> {
            try {
                YouTubeAccountApi.Page result=currentMode.equals("subscriptions")?api.subscriptions(access,page):
                    currentMode.equals("playlists")?api.playlists(access,page):api.playlistVideos(access,id,page);
                runOnUiThread(()-> { if(isDestroyed() || token!=generation) return;
                    adapter.addAll(result.entries); nextPage=result.next; setBusy(false);
                    status.setText(adapter.isEmpty()?"Keine Einträge vorhanden oder abrufbar.":adapter.getCount()+" Einträge · "+preferences.getString("name","YouTube-Konto"));
                });
            } catch(Exception error) { fail(error,token); }
        });
    }
    private void open(YouTubeAccountApi.Entry entry) {
        if(entry==null || busy) return;
        if(entry.kind.equals("video")) {
            startActivity(new Intent(this,PlayerActivity.class).putExtra("url","https://www.youtube.com/watch?v="+entry.id)); return;
        }
        if(entry.kind.equals("playlist")) { playlistId=entry.id; mode="videos"; authorize("load"); return; }
        if(AccountSession.token()==null) { status.setText("Bitte den Google-Zugriff erneut bestätigen und den Kanal noch einmal wählen."); authorize("profile"); return; }
        setBusy(true); int token=++generation; String access=AccountSession.token();
        worker.execute(()-> {
            try {
                String uploads=api.uploads(access,entry.id);
                runOnUiThread(()-> { if(isDestroyed() || token!=generation) return; setBusy(false); playlistId=uploads; mode="videos"; load(false); });
            } catch(Exception error) { fail(error,token); }
        });
    }
    private void disconnect() {
        setBusy(true); int token=++generation; String access=AccountSession.token();
        worker.execute(()-> {
            try {
                api.revoke(access);
                runOnUiThread(()-> { if(isDestroyed() || token!=generation) return;
                    Identity.getAuthorizationClient(this).clearToken(ClearTokenRequest.builder().setToken(access).build());
                    AccountSession.clear(); preferences.edit().clear().apply(); adapter.clear(); nextPage="";
                    setBusy(false); status.setText("Kontoverknüpfung getrennt und Google-Zugriff widerrufen.");
                });
            } catch(Exception error) { fail(error,token); }
        });
    }
    private void fail(Exception error,int token) {
        runOnUiThread(()-> { if(isDestroyed() || token!=generation) return; setBusy(false);
            if(error instanceof YouTubeAccountApi.ApiError) {
                YouTubeAccountApi.ApiError apiError=(YouTubeAccountApi.ApiError)error;
                if(apiError.code==401) {
                    String expired=AccountSession.token();
                    if(expired!=null) Identity.getAuthorizationClient(this).clearToken(ClearTokenRequest.builder().setToken(expired).build());
                    AccountSession.clear(); status.setText("Die Google-Freigabe ist abgelaufen. Bitte erneut verknüpfen."); return;
                }
                if(apiError.reason.equals("accessNotConfigured") || apiError.reason.equals("forbidden")) { status.setText("YouTube-Kontozugriff nicht freigeschaltet. Prüfe YouTube Data API, OAuth-Einrichtung und Testnutzer in deinem Cloud-Projekt."); return; }
                if(apiError.reason.equals("quotaExceeded")) { status.setText("Das YouTube-API-Kontingent ist aufgebraucht. Bitte später erneut versuchen."); return; }
            }
            status.setText("Kontodaten konnten nicht geladen oder die Verknüpfung nicht getrennt werden. Prüfe die Verbindung und versuche es erneut.");
        });
    }
    @Override protected void onSaveInstanceState(Bundle out) { out.putString("pending",pending); out.putString("mode",mode); out.putString("playlistId",playlistId); super.onSaveInstanceState(out); }
    @Override protected void onStop() {
        if(waitingForAuthorization) {
            waitingForAuthorization=false; setBusy(false);
            status.setText("Google-Anmeldung unterbrochen. Bitte bei Bedarf erneut verknüpfen.");
        }
        super.onStop();
    }
    @Override protected void onDestroy() { generation++; worker.shutdownNow(); super.onDestroy(); }
}
