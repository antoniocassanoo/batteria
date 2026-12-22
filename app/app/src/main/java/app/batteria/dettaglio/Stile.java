package app.batteria.dettaglio;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Paint;
import android.os.Build;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;

/** Colori, caratteri e misure: fondi neutri, gruppi chiari sopra, un solo accento. */
final class Stile {
    static int fondo, carta, traccia, filo, testo, testo2, barra, altro, accento;
    static int[] inchiostri;
    static Typeface titolo, corpo, medio, forte;
    static float dp, sp;
    static boolean notte;

    private static java.util.Locale lingua;

    static void prepara(Context c) {
        T.r = c.getResources();
        java.util.Locale l = T.r.getConfiguration().getLocales().get(0);
        if (lingua != null && !l.equals(lingua)) Nomi.dimentica();
        lingua = l;
        dp = c.getResources().getDisplayMetrics().density;
        sp = dp * c.getResources().getConfiguration().fontScale;
        notte = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (notte) {
            fondo = 0xFF000000; carta = 0xFF1C1C1E; traccia = 0xFF2C2C2E; filo = 0xFF38383A; testo = 0xFFFFFFFF; testo2 = 0xFFA1A1A8;
            barra = 0xFF161618; altro = 0xFF7C7C82; accento = 0xFF409CFF;
            inchiostri = new int[]{0xFF338CED, 0xFFE76624, 0xFF00A888, 0xFFD28E05, 0xFFE24D8B, 0xFF9887EF};
        } else {
            fondo = 0xFFF2F2F7; carta = 0xFFFFFFFF; traccia = 0xFFE4E4EA; filo = 0xFFDADADF; testo = 0xFF000000; testo2 = 0xFF66666C;
            barra = 0xFFF9F9FB; altro = 0xFF9A9AA0; accento = 0xFF0064D6;
            inchiostri = new int[]{0xFF257DE0, 0xFFF47230, 0xFF00B894, 0xFFF2A600, 0xFFEE7FAC, 0xFF6A4CE2};
        }
        titolo = Typeface.create(Typeface.DEFAULT, 700, false);
        corpo = Typeface.create(Typeface.DEFAULT, 400, false);
        medio = Typeface.create(Typeface.DEFAULT, 500, false);
        forte = Typeface.create(Typeface.DEFAULT, 600, false);
    }

    /** Pagina a tutto schermo: ogni vista riceve i margini di sistema giusti. */
    static void finestra(Activity a, View radice, View sotto) {
        a.getWindow().getDecorView().setBackgroundColor(fondo);
        a.getWindow().setStatusBarColor(0);
        a.getWindow().setNavigationBarColor(0);
        a.getWindow().setNavigationBarContrastEnforced(false);
        if (Build.VERSION.SDK_INT < 30) { vecchia(a, radice, sotto); return; }
        a.getWindow().setDecorFitsSystemWindows(false);
        WindowInsetsController k = a.getWindow().getInsetsController();
        int chiare = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
        if (k != null) k.setSystemBarsAppearance(notte ? 0 : chiare, chiare);
        radice.setOnApplyWindowInsetsListener((v, in) -> {
            android.graphics.Insets b = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(b.left, b.top, b.right, 0);
            sotto.setPadding(sotto.getPaddingLeft(), sotto.getPaddingTop(), sotto.getPaddingRight(), b.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    /** Android 10: la stessa cosa con i comandi di allora. */
    @SuppressWarnings("deprecation")
    private static void vecchia(Activity a, View radice, View sotto) {
        int f = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (!notte) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        a.getWindow().getDecorView().setSystemUiVisibility(f);
        radice.setOnApplyWindowInsetsListener((v, in) -> {
            v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), 0);
            sotto.setPadding(sotto.getPaddingLeft(), sotto.getPaddingTop(), sotto.getPaddingRight(), in.getSystemWindowInsetBottom());
            return in.consumeSystemWindowInsets();
        });
    }

    static int dp(float v) { return Math.round(v * dp); }

    static TextPaint penna(Typeface f, float dim, int colore) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        p.setTypeface(f); p.setTextSize(dim * sp); p.setColor(colore);
        p.setFontFeatureSettings("tnum"); // cifre della stessa larghezza: i numeri non ballano
        return p;
    }

    static TextView testo(Context c, CharSequence s, Typeface f, float dim, int colore) {
        TextView t = new TextView(c);
        t.setText(s); t.setTypeface(f); t.setTextSize(dim); t.setTextColor(colore);
        t.setFontFeatureSettings("tnum");
        t.setLineSpacing(0, 1.08f);
        return t;
    }

    private Stile() { }
}
