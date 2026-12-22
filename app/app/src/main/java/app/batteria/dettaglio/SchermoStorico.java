package app.batteria.dettaglio;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

final class SchermoStorico implements MainActivity.Schermata {
    private static final long H = 3600000L;
    private static final long[] ARCHI = {6 * H, 24 * H, 72 * H, 0};
    private static int arco = 1;
    private final Context c;
    private final LinearLayout l;
    private final Pezzi.Testata testata;
    private final Grafico grafico;
    private final TextView quando, valori;
    private Object mostrati;

    SchermoStorico(Context c) {
        this.c = c;
        l = Pezzi.colonna(c);
        l.addView(testata = new Pezzi.Testata(c, T.s(R.string.history)));
        l.addView(new Pezzi.Selettore(c, new String[]{T.s(R.string.n_6_hours), T.s(R.string.n_24_hours), T.s(R.string.n_3_days), T.s(R.string.all)}, arco, i -> { arco = i; mostra(); }), Pezzi.largo());
        LinearLayout t = Pezzi.colonna(c);
        t.setPadding(Stile.dp(20), Stile.dp(4), Stile.dp(16), Stile.dp(4));
        t.setMinimumHeight(Math.round(66 * Stile.sp));
        t.addView(quando = Stile.testo(c, "", Stile.forte, 13, Stile.testo));
        t.addView(valori = Stile.testo(c, "", Stile.corpo, 13, Stile.testo2));
        l.addView(t, Pezzi.largo());
        grafico = new Grafico(c, (q, v) -> { quando.setText(q); valori.setText(v); });
        l.addView(grafico, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override public View vista() { return l; }

    @Override public void aggiorna() {
        testata.stato();
        Object ora = Dati.registro == null ? Dati.campioni : Dati.registro;
        if (ora == mostrati) return;
        mostrati = ora;
        mostra();
    }

    private void mostra() {
        Registro g = Dati.registro;
        List<Registro.Punto> p = new ArrayList<>();
        long inizio = g == null || g.punti.isEmpty() ? Long.MAX_VALUE : g.punti.get(0).t;
        // I campioni dell'app servono per i giorni che il sistema ha già dimenticato.
        for (Registro.Punto x : Dati.campioni) if (x.t < inizio) p.add(x);
        if (g != null) p.addAll(g.punti);
        if (p.size() < 2) {
            quando.setText(T.s(R.string.history_starts_now));
            valori.setText(T.s(R.string.the_app_records_a_point_about_every_15_m));
            grafico.dati(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), 0, 0);
            quando.setText(T.s(R.string.history_starts_now)); valori.setText(T.s(R.string.the_app_records_a_point_about_every_15_m));
            return;
        }
        long a = System.currentTimeMillis(), da = ARCHI[arco] == 0 ? p.get(0).t : Math.max(p.get(0).t, a - ARCHI[arco]);
        grafico.dati(p, g == null ? new ArrayList<>() : g.schermo, g == null ? new ArrayList<>() : g.primoPiano, da, a);
    }
}
