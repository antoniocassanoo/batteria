package app.batteria.dettaglio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import java.io.File;
import java.io.FileOutputStream;

/** Fotografa le schermate con i dati veri, in memoria: chi usa il telefono non vede niente. */
public class Foto extends BroadcastReceiver {
    private static int W = 1280, H = 2772;

    @Override public void onReceive(Context c, Intent i) {
        PendingResult r = goAsync();
        Handler h = new Handler(Looper.getMainLooper());
        boolean esempio = i.getBooleanExtra("esempio", false);
        String lingua = i.getStringExtra("lingua");
        boolean piccolo = i.getBooleanExtra("piccolo", false);
        W = piccolo ? 720 : 1280; H = piccolo ? 1280 : 2772;
        Stile.prepara(c);
        if (!esempio) Dati.aggiorna(c, true);
        int[] giri = {0};
        h.postDelayed(new Runnable() {
            @Override public void run() {
                if (Dati.leggo && giri[0]++ < 40) { h.postDelayed(this, 200); return; }
                try { tutte(c, esempio, lingua); Log.i(Dati.T, "foto pronte"); } catch (Exception e) { Log.e(Dati.T, "foto", e); }
                r.finish();
            }
        }, 200);
    }

    private void tutte(Context base, boolean esempio, String lingua) throws Exception {
        for (boolean notte : new boolean[]{true, false}) {
            Configuration k = new Configuration(base.getResources().getConfiguration());
            k.uiMode = k.uiMode & ~Configuration.UI_MODE_NIGHT_MASK | (notte ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO);
            if (lingua != null) k.setLocale(java.util.Locale.forLanguageTag(lingua));
            if (esempio) { k.densityDpi = W == 720 ? 320 : 520; k.fontScale = 1; }
            Context c = new android.view.ContextThemeWrapper(base.createConfigurationContext(k), R.style.Tema);
            Stile.prepara(c);
            if (esempio) Esempio.metti(c);
            String s = notte ? "n" : "g";
            Vivo st = new Vivo(c);
            Istante x = Istante.leggi(c);
            if (esempio) { Registro.Punto u = Dati.registro.punti.get(Dati.registro.punti.size() - 1); x.mah = u.mah; x.livello = u.livello; x.mv = u.mv; x.temp = u.temp; x.ma = 318; x.carica = false; x.haCorrente = true; x.stimaMs = 40500000; }
            double vero = x.ma;
            for (int j = 0; j < 121; j++) { x.ma = vero * (1 + 0.16 * Math.sin(j / 9.0) + 0.09 * Math.sin(j * 1.7) + (j > 38 && j < 52 ? 1.1 : j % 29 == 0 ? 0.7 : 0)); st.segna(x); }
            MainActivity.Schermata[] v = {new SchermoAdesso(c), new SchermoApp(c), new SchermoComponenti(c), new SchermoStorico(c), new SchermoRisvegli(c)};
            for (int j = 0; j < v.length; j++) {
                if (!(esempio && j == 0)) { v[j].inVista(true); v[j].inVista(false); }
                else ((SchermoAdesso) v[j]).mostra(x);
                v[j].aggiorna();
                LinearLayout l = foglio(c, j, v[j].vista());
                scatta(c, l, H, s + j);
                if (j == 3) {
                    View g = ((ViewGroup) v[j].vista()).getChildAt(3);
                    MotionEvent e = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, W * 0.72f, 200, 0);
                    g.onTouchEvent(e); e.recycle();
                    scatta(c, l, H, s + "3tocco");
                }
            }
            LinearLayout d = Pezzi.colonna(c);
            d.setBackgroundColor(Stile.fondo);
            new Scheda(c, d).riempi(null, Dati.consumi.app.get(0).uid, () -> { });
            scatta(c, d, 0, s + "app");
            LinearLayout e = Pezzi.colonna(c);
            e.setBackgroundColor(Stile.fondo);
            new Scheda(c, e).riempi("mobile_radio", 0, () -> { });
            scatta(c, e, H, s + "comp");
            LinearLayout a = Pezzi.colonna(c);
            a.setBackgroundColor(Stile.fondo);
            new Scheda(c, a).attiva(() -> { });
            scatta(c, a, 0, s + "attiva");
            for (int j = 0; j < (esempio ? 2 : 1); j++) { // la pagina degli aggiornamenti; con una versione nuova solo nell'esempio
                if (j == 1) Aggiorna.trovata(c, "9.9", "", "", 167000);
                LinearLayout q = Pezzi.colonna(c);
                q.setBackgroundColor(Stile.fondo);
                new Scheda(c, q).aggiornamenti(() -> { });
                scatta(c, q, 0, s + "versioni" + j);
            }
            if (esempio) {
                MainActivity.Schermata p = new SchermoAdesso(c);
                ((SchermoAdesso) p).mostra(x);
                LinearLayout q = foglio(c, 0, p.vista());
                q.addView(new Pezzi.Avviso(c), 1);
                scatta(c, q, H, s + "avviso");
                Aggiorna.trovata(c, "0", "", "", 0);
            }
            boolean pieno = Dati.completo;
            Consumi tieni = Dati.consumi;
            Dati.consumi = null; Dati.completo = false;
            LinearLayout f = Pezzi.colonna(c);
            f.setBackgroundColor(Stile.fondo);
            f.addView(new Pezzi.Testata(c, T.s(R.string.apps)));
            f.addView(Pezzi.vuoto(c, true));
            scatta(c, f, H, s + "vuoto");
            Dati.consumi = tieni; Dati.completo = pieno;
            if (esempio) {
                Esempio.stima();
                MainActivity.Schermata p = new SchermoApp(c);
                p.aggiorna();
                scatta(c, foglio(c, 1, p.vista()), H, s + "stima");
                LinearLayout q = Pezzi.colonna(c);
                q.setBackgroundColor(Stile.fondo);
                new Scheda(c, q).riempi(null, 10901, () -> { });
                scatta(c, q, 0, s + "stimaapp");
            }
        }
        android.widget.ImageView icona = new android.widget.ImageView(base);
        icona.setImageDrawable(base.getPackageManager().getApplicationIcon(base.getPackageName()));
        scatta(base, icona, W, "icona");
        Vivo.svuota();
        Stile.prepara(base);
    }

    private LinearLayout foglio(Context c, int j, View v) {
        LinearLayout l = Pezzi.colonna(c);
        l.setBackgroundColor(Stile.fondo);
        l.setPadding(0, Stile.dp(40), 0, 0);
        l.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        Pezzi.Barra b = new Pezzi.Barra(c, MainActivity.nomi(), i -> { });
        b.segna(j); b.setPadding(0, 0, 0, Stile.dp(20));
        l.addView(b, Pezzi.largo());
        return l;
    }

    @android.annotation.SuppressLint("WrongThread")
    private void scatta(Context c, View v, int h, String nome) throws Exception {
        for (int g = 0; g < 2; g++) {
            v.measure(View.MeasureSpec.makeMeasureSpec(W, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, h == 0 ? View.MeasureSpec.UNSPECIFIED : View.MeasureSpec.EXACTLY));
            v.layout(0, 0, W, v.getMeasuredHeight());
        }
        Bitmap b = Bitmap.createBitmap(W, v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        Bitmap m = Bitmap.createScaledBitmap(b, W == 720 ? W : W * 5 / 8, W == 720 ? v.getHeight() : v.getHeight() * 5 / 8, true);
        File f = new File(c.getFilesDir(), "foto"); f.mkdirs();
        try (FileOutputStream o = new FileOutputStream(new File(f, nome + ".png"))) { m.compress(Bitmap.CompressFormat.PNG, 90, o); }
        b.recycle(); m.recycle();
    }
}
