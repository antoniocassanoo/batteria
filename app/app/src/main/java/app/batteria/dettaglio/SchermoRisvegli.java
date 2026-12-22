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

final class SchermoRisvegli implements MainActivity.Schermata {
    private final String[] SPIEGA = {
            T.s(R.string.how_long_each_app_kept_the_phone_from_sl),
            T.s(R.string.how_many_times_each_app_woke_the_phone_w),
            T.s(R.string.the_parts_of_the_system_below_the_apps_t),
            T.s(R.string.the_signals_that_interrupted_the_phone_s)};
    private static int quale;
    private final Context c;
    private final LinearLayout l;
    private final Pezzi.Testata testata;
    private final TextView frase, spiega;
    private final FrameLayout corpo;
    private final View gruppo, selettore;
    private final Lista lista = new Lista();
    private final ListView vista;

    private static final class Voce { int uid = Integer.MIN_VALUE; String nome, sotto, valore, unita; long peso; }

    SchermoRisvegli(Context c) {
        this.c = c;
        l = Pezzi.colonna(c);
        l.addView(testata = new Pezzi.Testata(c, T.s(R.string.wakeups)));
        frase = Stile.testo(c, "", Stile.corpo, 16, Stile.testo);
        frase.setPadding(Stile.dp(16), Stile.dp(14), Stile.dp(16), Stile.dp(14));
        l.addView(gruppo = new Pezzi.Gruppo(c).piu(frase));
        l.addView(selettore = new Pezzi.Selettore(c, new String[]{T.s(R.string.apps), T.s(R.string.alarms), "Kernel", T.s(R.string.causes)}, quale, i -> { quale = i; mostra(); }), Pezzi.largo());
        l.addView(spiega = Pezzi.nota(c, ""), Pezzi.largo());
        vista = SchermoApp.elenco(c, lista);
        vista.setOnItemClickListener((p, v, i, id) -> { int u = lista.voci.get(i).uid; if (u != Integer.MIN_VALUE) Dettaglio.apriApp(c, u); });
        l.addView(corpo = new FrameLayout(c), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
    }

    @Override public View vista() { return l; }
    @Override public void aggiorna() { testata.stato(); mostra(); }

    private void mostra() {
        Registro g = Dati.completo ? Dati.registro : null;
        View giusta = g == null ? Pezzi.vuoto(c, false) : vista;
        if (corpo.getChildAt(0) != giusta) { corpo.removeAllViews(); corpo.addView(giusta); }
        selettore.setVisibility(g == null ? View.GONE : View.VISIBLE);
        spiega.setVisibility(selettore.getVisibility());
        spiega.setText(SPIEGA[quale]);
        gruppo.setVisibility(g == null || g.spentoMs <= 0 ? View.GONE : View.VISIBLE);
        if (g == null) return;
        frase.setText(g.spentoMs <= 0 ? "" : T.s(R.string.with_the_screen_off_the_phone_stayed_awa) + F.durata(g.spentoSvegliaMs) + T.s(R.string.out_of) + F.durata(g.spentoMs)
                + T.s(R.string.which_is) + F.num(g.spentoSvegliaMs * 100.0 / g.spentoMs, 0) + T.s(R.string.of_the_time));
        List<Voce> v = new ArrayList<>();
        if (quale < 2) for (Registro.Uid u : g.uid.values()) {
            long peso = quale == 0 ? u.svegliaMs : u.sveglie;
            if (peso < (quale == 0 ? 1000 : 1)) continue;
            Voce x = new Voce();
            x.uid = u.uid; x.nome = Nomi.di(c, u.uid).nome; x.peso = peso;
            List<Registro.Voce> k = quale == 0 ? u.wakelock : u.allarmi;
            x.sotto = k.isEmpty() ? "" : (quale == 0 ? T.s(R.string.mostly) : "") + pulito(k.get(0).nome) + F.altri(k.size() - 1);
            x.valore = quale == 0 ? F.durata(peso) : F.num(peso, 0); x.unita = quale == 0 ? "" : peso == 1 ? T.s(R.string.alarm) : T.s(R.string.alarms_2);
            v.add(x);
        }
        else for (Registro.Voce k : quale == 2 ? g.kernel : g.cause) {
            Voce x = new Voce();
            x.peso = quale == 2 ? k.ms : k.n;
            if (x.peso < (quale == 2 ? 1000 : 1)) continue;
            x.nome = quale == 3 ? causa(k.nome) : k.nome;
            x.sotto = quale == 2 ? F.volte(k.n) : k.nome;
            x.valore = quale == 2 ? F.durata(k.ms) : F.num(k.n, 0); x.unita = quale == 2 ? "" : k.n == 1 ? T.s(R.string.col_time) : T.s(R.string.col_times_2);
            v.add(x);
        }
        v.sort((a, b) -> Long.compare(b.peso, a.peso));
        lista.voci = v;
        lista.notifyDataSetChanged();
    }

    static String pulito(String s) { return s.replace("*walarm*:", "").replace("*alarm*:", "").replace("*job*r/", "").replace("*job*/", ""); }

    /** Traduce solo i nomi riconoscibili con certezza; gli altri restano come li scrive il kernel. */
    private static String causa(String s) {
        String k = s.toLowerCase(java.util.Locale.ROOT);
        if (k.startsWith("abort")) return T.s(R.string.sleep_aborted_before_it_started);
        if (k.contains("wlan")) return "Wi-Fi";
        if (k.contains("dpmaif") || k.contains("ccif") || k.contains("cldma")) return T.s(R.string.modem_mobile_network);
        if (k.contains("scp")) return T.s(R.string.sensor_processor_scp);
        if (k.contains("rtc") || k.contains("alarm")) return T.s(R.string.system_clock);
        if (k.contains("bt") && k.contains("irq")) return "Bluetooth";
        return T.s(R.string.other_signal);
    }

    private final class Lista extends BaseAdapter {
        List<Voce> voci = new ArrayList<>();
        @Override public int getCount() { return voci.size(); }
        @Override public Object getItem(int i) { return voci.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public boolean isEnabled(int i) { return voci.get(i).uid != Integer.MIN_VALUE; }
        @Override public View getView(int i, View w, ViewGroup p) {
            Riga r = w instanceof Riga ? (Riga) w : new Riga(c);
            Voce x = voci.get(i);
            boolean app = x.uid != Integer.MIN_VALUE;
            r.posto((i == 0 ? Riga.PRIMA : 0) | (i == voci.size() - 1 ? Riga.ULTIMA : 0)).freccia(app).icona(app ? Nomi.di(c, x.uid).icona : null, app);
            r.barra(new float[]{1}, new int[]{Stile.accento}, (float) x.peso / voci.get(0).peso);
            return r.metti(x.nome, x.sotto, x.valore, x.unita);
        }
    }
}
