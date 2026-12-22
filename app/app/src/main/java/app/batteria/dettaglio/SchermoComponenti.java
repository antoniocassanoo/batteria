package app.batteria.dettaglio;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class SchermoComponenti implements MainActivity.Schermata {
    private final Context c;
    private final LinearLayout l, voci;
    private final Pezzi.Testata testata;

    SchermoComponenti(Context c) {
        this.c = c;
        l = Pezzi.colonna(c);
        l.addView(testata = new Pezzi.Testata(c, T.s(R.string.components)));
        ScrollView s = new ScrollView(c);
        s.addView(voci = Pezzi.colonna(c));
        voci.setPadding(0, 0, 0, Stile.dp(24));
        l.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override public View vista() { return l; }

    static int chiaro(int colore) { return Color.argb(110, Color.red(colore), Color.green(colore), Color.blue(colore)); }

    @Override public void aggiorna() {
        testata.stato();
        voci.removeAllViews();
        Consumi x = Dati.consumi;
        if (x == null || x.stima) { voci.addView(Pezzi.vuoto(c, false)); return; }
        if (x.divisa()) voci.addView(new Pezzi.Legenda(c, new String[]{T.s(R.string.solid_screen_on), T.s(R.string.light_screen_off)}, new int[]{Stile.altro, chiaro(Stile.altro)}), Pezzi.largo());
        List<Map.Entry<String, Consumi.Voce>> e = new ArrayList<>(x.telefono.voci[0].entrySet());
        e.sort((a, b) -> Double.compare(b.getValue().mah, a.getValue().mah));
        Pezzi.Gruppo gr = new Pezzi.Gruppo(c);
        voci.addView(gr);
        double max = e.isEmpty() ? 1 : e.get(0).getValue().mah, somma = 0;
        for (Map.Entry<String, Consumi.Voce> k : e) {
            Consumi.Voce v = k.getValue();
            somma += v.mah;
            if (v.mah <= 0) continue;
            String n = k.getKey();
            float on = (float) x.telefono.mah(Consumi.ACCESO, n), off = (float) x.telefono.mah(Consumi.SPENTO, n);
            int col = Comp.colore(n);
            Riga r = new Riga(c);
            if (x.divisa()) r.barra(new float[]{on, off}, new int[]{col, chiaro(col)}, (float) (v.mah / max));
            else r.barra(new float[]{1}, new int[]{col}, (float) (v.mah / max));
            r.metti(Comp.nome(n), F.num(v.mah * 100 / x.calcolato, 1) + "%" + (v.ms > 0 ? T.s(R.string.active_for) + F.durata(v.ms) : "")
                    + (v.mah - v.app >= 0.5 ? ", " + F.mah(v.mah - v.app) + T.s(R.string.mah_not_tied_to_apps) : ""), F.mah(v.mah), "mAh");
            gr.addView(Pezzi.tocca(r, () -> Dettaglio.apriComponente(c, n)));
        }
        double resto = x.calcolato - somma;
        if (resto >= 1) gr.addView(new Riga(c).metti(T.s(R.string.unattributed), F.num(resto * 100 / x.calcolato, 1) + T.s(R.string.the_system_does_not_say_to_what), F.mah(resto), "mAh"));
        if (x.telefono.mah(Consumi.TUTTO, "wifi") <= 0)
            voci.addView(Pezzi.nota(c, T.s(R.string.on_this_phone_android_does_not_report_wi)));
        voci.addView(Pezzi.capo(c, T.s(R.string.total)));
        Pezzi.Gruppo tot = new Pezzi.Gruppo(c);
        voci.addView(tot);
        tot.addView(Pezzi.riga(c, false, T.s(R.string.estimated_by_the_system), F.mah(x.calcolato) + " mAh"));
        Registro g = Dati.registro;
        if (g != null && g.scaricaMah > 0) {
            tot.addView(Pezzi.riga(c, false, T.s(R.string.measured_by_the_battery), F.mah(g.scaricaMah) + " mAh"));
            tot.addView(Pezzi.riga(c, false, T.s(R.string.of_which_with_screen_off), F.mah(g.scaricaSpentoMah) + " mAh"));
        }
        tot.addView(Pezzi.riga(c, false, T.s(R.string.battery_capacity), F.mah(x.capacita) + " mAh"));
    }
}
