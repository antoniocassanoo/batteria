package app.batteria.dettaglio;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

final class SchermoApp implements MainActivity.Schermata {
    private static int ambito;
    private final Context c;
    private final LinearLayout l;
    private final Pezzi.Testata testata;
    private final FrameLayout corpo;
    private final Lista lista;
    private final ListView vista;
    private final View selettore, legenda;
    private final Pezzi.Gruppo avviso;
    private final TextView spiega;

    SchermoApp(Context c) {
        this.c = c;
        l = Pezzi.colonna(c);
        l.addView(testata = new Pezzi.Testata(c, T.s(R.string.apps)));
        l.addView(selettore = new Pezzi.Selettore(c, new String[]{T.s(R.string.all), T.s(R.string.screen_on), T.s(R.string.screen_off)}, ambito, i -> { ambito = i; mostra(); }), Pezzi.largo());
        l.addView(legenda = Pezzi.Legenda.componenti(c), Pezzi.largo());
        l.addView(avviso = new Pezzi.Gruppo(c));
        avviso.addView(spiega = Stile.testo(c, "", Stile.corpo, 14, Stile.testo));
        spiega.setPadding(Stile.dp(16), Stile.dp(12), Stile.dp(16), Stile.dp(12));
        avviso.addView(Pezzi.azione(c, T.s(R.string.switch_to_full_data), () -> Dettaglio.apriAttiva(c)));
        lista = new Lista(c);
        vista = elenco(c, lista);
        vista.setOnItemClickListener((p, v, i, id) -> Dettaglio.apriApp(c, lista.voci.get(i).uid));
        l.addView(corpo = new FrameLayout(c), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    static ListView elenco(Context c, BaseAdapter a) {
        ListView v = new ListView(c);
        v.setDivider(null); v.setAdapter(a);
        v.setDrawSelectorOnTop(true); v.setSelector(Pezzi.premuto()); v.setVerticalScrollBarEnabled(false);
        v.setPadding(Stile.dp(16), Stile.dp(6), Stile.dp(16), Stile.dp(16)); v.setClipToPadding(false);
        return v;
    }

    @Override public View vista() { return l; }

    @Override public void aggiorna() { testata.stato(); mostra(); }

    private void mostra() {
        Consumi x = Dati.consumi;
        if (x == null || !x.divisa()) ambito = Consumi.TUTTO;
        selettore.setVisibility(x != null && x.divisa() ? View.VISIBLE : View.GONE);
        legenda.setVisibility(x != null && x.perComponente() ? View.VISIBLE : View.GONE);
        avviso.setVisibility(x != null && x.stima ? View.VISIBLE : View.GONE);
        if (x != null && x.stima) spiega.setText(x.calcolato > 0
                ? T.s(R.string.estimate_the_charge_used_split_among_the)
                : T.s(R.string.for_now_screen_time_over_the_last_24_hou));
        View giusta = x == null ? Pezzi.vuoto(c, true) : vista;
        if (corpo.getChildAt(0) != giusta) { corpo.removeAllViews(); corpo.addView(giusta); }
        if (x != null) lista.metti(x, ambito);
    }

    /** Elenco delle app in ordine di consumo, usato anche dal dettaglio di un componente. */
    static final class Lista extends BaseAdapter {
        final List<Consumi.Uso> voci = new ArrayList<>();
        private final Context c;
        private int ambito;
        private double max, tot;
        private boolean stima, tempi, barre;
        Lista(Context c) { this.c = c; }

        void metti(Consumi x, int ambito) {
            this.ambito = ambito;
            voci.clear(); max = 0; tot = 0;
            stima = x.stima; barre = x.perComponente();
            tempi = x.stima && x.calcolato <= 0; // ancora nessun mAh: si mostra il tempo
            if (tempi) {
                for (Consumi.Uso u : x.app) if (u.statoMs[0] >= 1000) { voci.add(u); max = Math.max(max, u.statoMs[0]); }
                notifyDataSetChanged();
                return;
            }
            for (Consumi.Uso u : x.app) {
                double m = u.mah(ambito);
                if (m < 0.05) continue;
                voci.add(u); max = Math.max(max, m); tot += m;
            }
            if (ambito == Consumi.TUTTO) tot = x.calcolato; // la stessa base del dettaglio e dei componenti
            voci.sort((a, b) -> Double.compare(b.mah(ambito), a.mah(ambito)));
            notifyDataSetChanged();
        }

        @Override public int getCount() { return voci.size(); }
        @Override public Object getItem(int i) { return voci.get(i); }
        @Override public long getItemId(int i) { return voci.get(i).uid; }

        @Override public View getView(int i, View v, ViewGroup p) {
            Riga r = v instanceof Riga ? (Riga) v : new Riga(c);
            Consumi.Uso u = voci.get(i);
            Nomi.Nome n = Nomi.di(c, u.uid);
            double m = u.mah(ambito);
            r.posto((i == 0 ? Riga.PRIMA : 0) | (i == voci.size() - 1 ? Riga.ULTIMA : 0)).freccia(true).icona(n.icona, true);
            if (tempi) return r.barra(new float[]{1}, new int[]{Stile.accento}, (float) (u.statoMs[0] / max)).metti(n.nome, n.sotto, F.durata(u.statoMs[0]), "");
            if (barre) r.barra(Comp.fette(u, ambito), Comp.colori(), (float) (m / max));
            else r.barra(new float[]{1}, new int[]{u.uid == Stima.RESTO ? Stile.altro : Stile.accento}, (float) (m / max));
            String s = sotto(u, m);
            r.metti(n.nome, s, F.mah(m), "mAh");
            int taglio = s.lastIndexOf(", ");
            return taglio > 0 ? r.breve(s.substring(0, taglio)) : r;
        }

        private String sotto(Consumi.Uso u, double m) {
            String q = F.num(m * 100 / tot, 1) + "%";
            if (ambito != Consumi.TUTTO) return q + T.s(R.string.of_this_list_2);
            long vista = u.statoMs[0], dietro = u.statoMs[1] + u.statoMs[2];
            if (vista + dietro == 0) return q;
            if (stima) return q + ", " + F.durata(vista) + T.s(R.string.on_screen);
            return q + ", " + F.durata(vista) + T.s(R.string.in_use) + F.durata(dietro) + T.s(R.string.in_background);
        }
    }
}
