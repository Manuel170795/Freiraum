package at.freiraum.video;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

final class Ui {
    static final int BG = Color.rgb(17,20,22), SURFACE = Color.rgb(29,34,37),
            TEXT = Color.rgb(245,243,235), MUTED = Color.rgb(159,170,174), ACCENT = Color.rgb(255,128,102);
    static int dp(Activity a, float n) { return Math.round(n * a.getResources().getDisplayMetrics().density); }
    static GradientDrawable background(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    static TextView text(Activity a, String value, int size, int color, boolean bold) {
        TextView t = new TextView(a); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        return t;
    }
    static Button button(Activity a, String value, boolean primary) {
        Button b = new Button(a); b.setText(value); b.setAllCaps(false); b.setTextSize(14);
        b.setTextColor(primary ? BG : TEXT); b.setBackground(background(primary ? ACCENT : SURFACE, dp(a,14)));
        b.setMinHeight(dp(a,48)); b.setMinimumHeight(dp(a,48)); b.setPadding(dp(a,16),0,dp(a,16),0);
        return b;
    }
    static void insets(View view) {
        view.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        view.requestApplyInsets();
    }
    static String error(Throwable error) {
        String name = error.getClass().getSimpleName();
        if (name.contains("ReCaptcha")) return "YouTube verlangt eine Sicherheitsprüfung. Bitte später oder in einem anderen Netzwerk versuchen.";
        if (name.contains("AgeRestricted")) return "Dieses Video erfordert eine Altersbestätigung und ist hier nicht verfügbar.";
        if (name.contains("NotAvailable") || name.contains("Geographic")) return "Dieses Video ist nicht verfügbar oder in deiner Region gesperrt.";
        if (error instanceof java.io.IOException) return "Die Verbindung ist fehlgeschlagen. Prüfe deinen Internetzugang und versuche es erneut.";
        return "YouTube konnte nicht gelesen werden. Versuche es erneut. Bei anhaltenden Fehlern benötigt die App möglicherweise ein Update.";
    }
}
