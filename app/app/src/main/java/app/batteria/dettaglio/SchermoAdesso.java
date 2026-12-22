package app.batteria.dettaglio;

import android.content.Context;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class SchermoAdesso implements MainActivity.Schermata {
    private final Context c;
    private final LinearLayout l;
    private final ScrollView scorri;
    private final Vivo vivo;
    private final TextView[] valori = new TextView[6];
    private final TextView[] nomi = new TextView[6];
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable giro = this::batti;

    SchermoAdesso(Context c) {
        this.c = c;
        l = Pezzi.colonna(c);
        scorri = new ScrollView(c);
        scorri.setFillViewport(true); scorri.setVerticalScrollBarEnabled(false);
        scorri.addView(l);
        TextView titolo = Stile.testo(c, T.s(R.string.now), Stile.titolo, 32, Stile.testo);
        titolo.setIncludeFontPadding(false);
        titolo.setAccessibilityHeading(true);
        LinearLayout su = new LinearLayout(c);
        su.setPadding(Stile.dp(16), Stile.dp(8), Stile.dp(4), 0);
        su.setGravity(Gravity.CENTER_VERTICAL);
        su.addView(titolo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        su.addView(Pezzi.comando(c, T.s(R.string.updates), () -> Dettaglio.apriAggiornamenti(c)));
        l.addView(su);
        vivo = new Vivo(c);
        vivo.setMinimumHeight(Stile.dp(280));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        p.setMargins(Stile.dp(16), Stile.dp(6), Stile.dp(16), Stile.dp(6));
        l.addView(vivo, p);
        Pezzi.Gruppo t = new Pezzi.Gruppo(c);
        for (int i = 0; i < valori.length; i++) {
            LinearLayout r = Pezzi.riga(c, false, "", "");
            nomi[i] = (TextView) r.getChildAt(0);
            valori[i] = (TextView) r.getChildAt(1);
            t.addView(r);
        }
        l.addView(t);
        View fine = new View(c);
        l.addView(fine, new LinearLayout.LayoutParams(1, Stile.dp(8)));
    }

    @Override public View vista() { return scorri; }
    @Override public void aggiorna() { }

    @Override public void inVista(boolean si) {
        h.removeCallbacks(giro);
        if (si) batti(); else Vivo.taglia();
    }

    /** Un battito al secondo, solo con questa schermata davanti: l'app non deve consumare per misurare. */
    private void batti() {
        mostra(Istante.leggi(c));
        h.postDelayed(giro, 1000);
    }

    void mostra(Istante x) {
        vivo.segna(x);
        metti(0, T.s(R.string.power), x.haCorrente ? F.num(x.ma * x.mv / 1e6, 2) + " W" : T.s(R.string.not_available));
        metti(1, T.s(R.string.voltage), F.num(x.mv / 1000.0, 3) + " V");
        metti(2, T.s(R.string.temperature), F.num(x.temp / 10.0, 1) + " °C");
        metti(3, T.s(R.string.charge_in_the_battery), (x.mah > 0 ? F.num(x.mah, 0) + " mAh, " : "") + x.livello + "%");
        double media = Vivo.media(60);
        if (x.carica) {
            metti(4, T.s(R.string.until_fully_charged), x.stato == BatteryManager.BATTERY_STATUS_FULL ? T.s(R.string.full) : x.stimaMs > 0 ? F.durata(x.stimaMs) : T.s(R.string.not_estimated_yet));
            metti(5, T.s(R.string.power_source), presa(x.presa));
        } else {
            metti(4, T.s(R.string.time_left_your_usage), x.stimaMs > 0 ? F.durata(x.stimaMs) : T.s(R.string.not_estimated_yet));
            metti(5, T.s(R.string.time_left_at_this_rate), !x.haCorrente || x.mah <= 0 ? T.s(R.string.not_available) : media > 1 && Vivo.secondi() >= 10 ? F.durata((long) (x.mah / media * 3600000)) : T.s(R.string.measuring));
        }
    }

    private void metti(int i, String nome, String v) { nomi[i].setText(nome); valori[i].setText(v); }

    private static String presa(int p) {
        switch (p) {
            case BatteryManager.BATTERY_PLUGGED_AC: return T.s(R.string.charger);
            case BatteryManager.BATTERY_PLUGGED_USB: return "USB";
            case BatteryManager.BATTERY_PLUGGED_WIRELESS: return T.s(R.string.wireless);
            case BatteryManager.BATTERY_PLUGGED_DOCK: return T.s(R.string.dock);
            default: return T.s(R.string.none);
        }
    }
}
