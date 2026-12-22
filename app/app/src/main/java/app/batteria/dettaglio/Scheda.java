package app.batteria.dettaglio;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Il contenuto del dettaglio: tutto quello che il sistema sa di un'app, oppure le app che usano un componente. */
final class Scheda {
    private final Context c;
    private final LinearLayout l;

    Scheda(Context c, LinearLayout l) { this.c = c; this.l = l; }

    private void indietro(Runnable chiudi) {
        l.removeAllViews();
        TextView t = Stile.testo(c, T.s(R.string.back), Stile.corpo, 17, Stile.accento);
        t.setPadding(Stile.dp(16), 0, Stile.dp(16), 0);
        t.setMinHeight(Stile.dp(48)); t.setGravity(Gravity.CENTER_VERTICAL);
        t.setOnClickListener(v -> chiudi.run());
        l.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    /** I passi per dare i permessi dal computer, con lo stato di ognuno. */
    void attiva(Runnable chiudi) {
        indietro(chiudi);
        titolo(T.s(R.string.full_data_2), "", null);
        l.addView(Pezzi.nota(c, T.s(R.string.android_already_counts_the_mah_used_by_e)));
        l.addView(Pezzi.capo(c, T.s(R.string.n_1_on_the_phone)));
        gruppo().addView(Pezzi.paragrafo(c, T.s(R.string.in_settings_under_about_phone_tap_the_bu)));
        l.addView(Pezzi.nota(c, T.s(R.string.xiaomi_redmi_and_poco_also_turn_on_usb_d)));
        l.addView(Pezzi.capo(c, T.s(R.string.n_2_on_the_computer)));
        String comando = comando();
        Pezzi.Gruppo g = gruppo();
        g.addView(Pezzi.paragrafo(c, T.s(R.string.install_android_platform_tools_connect_t)));
        TextView t = Pezzi.paragrafo(c, comando);
        t.setTypeface(android.graphics.Typeface.MONOSPACE); t.setTextSize(13); t.setTextIsSelectable(true);
        g.addView(t);
        g.addView(Pezzi.azione(c, T.s(R.string.copy_the_command), () -> c.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("adb", comando))));
        l.addView(Pezzi.capo(c, T.s(R.string.n_3_check)));
        g = gruppo();
        for (String p : Dati.PERMESSI) g.addView(Pezzi.riga(c, false, p, p.equals("PACKAGE_USAGE_STATS") && Stima.accesso(c) || Dati.concesso(c, p) ? T.s(R.string.granted) : T.s(R.string.missing)));
        g.addView(Pezzi.azione(c, Dati.leggo ? T.s(R.string.reading) : T.s(R.string.refresh), () -> Dati.aggiorna(c, true)));
        l.addView(Pezzi.nota(c, T.s(R.string.what_the_app_reads_stays_on_the_phone)));
        l.addView(new View(c), new LinearLayout.LayoutParams(1, Stile.dp(32)));
    }

    /** La versione installata, quella nuova se c'è, e l'interruttore del controllo. */
    void aggiornamenti(Runnable chiudi) {
        indietro(chiudi);
        titolo(T.s(R.string.updates), "", null);
        String nuova = Aggiorna.nuova(c);
        Aggiorna.Stato s = Aggiorna.stato;
        if (nuova != null) {
            l.addView(Pezzi.capo(c, String.format(T.s(R.string.version_available), nuova)));
            Pezzi.Gruppo g = gruppo();
            boolean scarico = s == Aggiorna.Stato.SCARICO;
            TextView fai = Pezzi.azione(c, scarico ? String.format(T.s(R.string.downloading), Aggiorna.percento)
                    : T.s(Aggiorna.pronta() ? R.string.install : R.string.update) + ", " + F.dati(Aggiorna.peso(c)), () -> Aggiorna.aggiorna(c));
            fai.setEnabled(!scarico);
            if (scarico) fai.setTextColor(Stile.testo2);
            g.addView(fai);
            g.addView(Pezzi.azione(c, T.s(R.string.what_changed), () -> pagina(Aggiorna.PAGINA + "/tag/v" + nuova)));
            if (!Aggiorna.saltata(c)) g.addView(Pezzi.azione(c, T.s(R.string.skip_this_version), () -> Aggiorna.salta(c)));
            l.addView(Pezzi.nota(c, T.s(R.string.the_first_time_android_asks)));
        }
        View spazio = new View(c);
        l.addView(spazio, new LinearLayout.LayoutParams(1, Stile.dp(nuova == null ? 6 : 12)));
        Pezzi.Gruppo g = gruppo();
        g.addView(Pezzi.riga(c, false, T.s(R.string.installed_version), Aggiorna.installata(c)));
        g.addView(Pezzi.riga(c, false, T.s(R.string.last_check), Aggiorna.ultimo(c) == 0 ? T.s(R.string.never) : F.quando(Aggiorna.ultimo(c))));
        boolean cerco = s == Aggiorna.Stato.CERCO;
        TextView ora = Pezzi.azione(c, T.s(cerco ? R.string.checking : R.string.check_now), () -> Aggiorna.cerca(c, true));
        ora.setEnabled(!cerco);
        if (cerco) ora.setTextColor(Stile.testo2);
        g.addView(ora);
        if (Aggiorna.errore != 0) {
            l.addView(Pezzi.nota(c, T.s(Aggiorna.errore)));
            gruppo().addView(Pezzi.azione(c, T.s(R.string.open_the_download_page), () -> pagina(Aggiorna.PAGINA)));
        } else if (nuova == null && Aggiorna.ultimo(c) > 0 && !cerco) l.addView(Pezzi.nota(c, T.s(R.string.you_have_the_latest_version)));
        g = gruppo();
        g.addView(new Pezzi.Interruttore(c, T.s(R.string.check_automatically), Aggiorna.attivo(c), si -> Aggiorna.attivo(c, si)));
        l.addView(Pezzi.nota(c, T.s(R.string.once_a_day_when_you_open_it)));
        l.addView(new View(c), new LinearLayout.LayoutParams(1, Stile.dp(32)));
    }

    private void pagina(String url) {
        try { c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException e) { android.util.Log.w(Dati.T, "nessun browser", e); }
    }

    private String comando() {
        StringBuilder b = new StringBuilder("adb shell \"");
        for (String p : Dati.PERMESSI) b.append(b.charAt(b.length() - 1) == '"' ? "" : "; ").append("pm grant ").append(c.getPackageName()).append(" android.permission.").append(p);
        return b.append('"').toString();
    }

    void riempi(String k, int uid, Runnable chiudi) {
        indietro(chiudi);
        if (Dati.consumi == null) l.addView(Pezzi.vuoto(c, true));
        else if (k != null) componente(k);
        else app(uid);
        View fine = new View(c);
        l.addView(fine, new LinearLayout.LayoutParams(1, Stile.dp(32)));
    }

    private Pezzi.Gruppo gruppo() {
        Pezzi.Gruppo g = new Pezzi.Gruppo(c);
        l.addView(g);
        return g;
    }

    private void titolo(String nome, String sotto, android.graphics.drawable.Drawable icona) {
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(Stile.dp(16), 0, Stile.dp(16), Stile.dp(4));
        if (icona != null) {
            ImageView i = new ImageView(c);
            i.setImageDrawable(icona.getConstantState() == null ? icona : icona.getConstantState().newDrawable(c.getResources()));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Stile.dp(56), Stile.dp(56));
            p.rightMargin = Stile.dp(14);
            r.addView(i, p);
        }
        LinearLayout t = Pezzi.colonna(c);
        TextView n = Stile.testo(c, nome, Stile.titolo, 26, Stile.testo);
        n.setIncludeFontPadding(false); n.setAccessibilityHeading(true); 
        t.addView(n);
        if (!sotto.isEmpty()) t.addView(Stile.testo(c, sotto, Stile.corpo, 12, Stile.testo2));
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        l.addView(r);
    }

    private Pezzi.Gruppo grande(double mah, String seguito) {
        Pezzi.Gruppo g = gruppo();
        LinearLayout r = new LinearLayout(c);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBaselineAligned(false);
        r.setPadding(Stile.dp(16), Stile.dp(8), Stile.dp(16), Stile.dp(4));
        TextView a = Stile.testo(c, F.mah(mah), Stile.titolo, 52, Stile.testo);
        a.setIncludeFontPadding(false);
        r.addView(a);
        TextView b = Stile.testo(c, "mAh\n" + seguito, Stile.corpo, 13, Stile.testo2);
        b.setPadding(Stile.dp(12), 0, 0, 0);
        r.addView(b, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        r.setTag(Pezzi.SENZA_FILO);
        g.addView(r);
        return g;
    }

    private void app(int uid) {
        Nomi.Nome n = Nomi.di(c, uid);
        titolo(n.nome, n.sotto, n.icona);
        Consumi x = Dati.consumi;
        Consumi.Uso u = null;
        Pezzi.Gruppo t;
        for (Consumi.Uso k : x.app) if (k.uid == uid) u = k;
        if (u != null) {
            if (x.calcolato > 0) consumo(x, u);
            if (x.stima) { gruppo().addView(Pezzi.riga(c, false, T.s(R.string.on_screen_2), F.durata(u.statoMs[0]))); return; }

            if (u.statoMs[0] + u.statoMs[1] + u.statoMs[2] + u.statoMs[3] > 0) {
                l.addView(Pezzi.capo(c, T.s(R.string.what_state_it_was_in)));
                t = gruppo();
                t.addView(Pezzi.riga(c, true, "", T.s(R.string.col_time_2), "mAh"));
                String[] s = {T.s(R.string.in_the_foreground), T.s(R.string.service_with_a_notification), T.s(R.string.in_background_2), T.s(R.string.idle_in_memory)};
                for (int i = 0; i < 4; i++) if (u.statoMs[i] > 0 || u.statoMah[i] > 0)
                    t.addView(Pezzi.riga(c, false, s[i], F.durata(u.statoMs[i]), F.mah(u.statoMah[i])));
                l.addView(Pezzi.nota(c, T.s(R.string.screen_usage_is_not_split_among_these_st)));
            }
        }
        Registro.Uid g = Dati.registro == null ? null : Dati.registro.uid.get(uid);
        if (g == null) { if (u == null) l.addView(Pezzi.nota(c, T.s(R.string.the_system_has_no_data_for_this_app))); return; }
        if (g.mobileRx + g.mobileTx + g.wifiRx + g.wifiTx > 0) {
            l.addView(Pezzi.capo(c, T.s(R.string.network)));
            t = gruppo();
            t.addView(Pezzi.riga(c, true, "", T.s(R.string.received), T.s(R.string.sent)));
            if (g.mobileRx + g.mobileTx > 0) t.addView(Pezzi.riga(c, false, T.s(R.string.mobile_network), F.dati(g.mobileRx), F.dati(g.mobileTx)));
            if (g.wifiRx + g.wifiTx > 0) t.addView(Pezzi.riga(c, false, "Wi-Fi", F.dati(g.wifiRx), F.dati(g.wifiTx)));
            if (g.radioMs > 0) t.addView(Pezzi.riga(c, false, T.s(R.string.mobile_radio_on), F.durata(g.radioMs)));
        }
        elenco(T.s(R.string.what_keeps_it_awake), g.wakelock, true, false);
        elenco(T.s(R.string.scheduled_alarms), g.allarmi, false, false);
        elenco(T.s(R.string.background_jobs), g.lavori, true, false);
        elenco(T.s(R.string.sensors), g.sensori, true, true);
        elenco(T.s(R.string.processes_cpu_time), g.processi, true, false);
    }

    private void consumo(Consumi x, Consumi.Uso u) {
        Pezzi.Gruppo su = grande(u.totale, (x.capacita > 0 ? F.num(u.totale * 100 / x.capacita, 1) + T.s(R.string.of_a_full_battery) : "")
                + F.num(u.totale * 100 / x.calcolato, 1) + T.s(R.string.of_all_usage));
        if (x.stima) l.addView(Pezzi.nota(c, T.s(R.string.estimate_the_charge_used_split_among_the)));
        if (u.voci[0].isEmpty()) return;
        final float[] fette = Comp.fette(u, Consumi.TUTTO);
        View barra = new View(c) {
            final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas k) { Riga.disegna(k, p, 16 * Stile.dp, 0, getWidth() - 32 * Stile.dp, 14 * Stile.dp, fette, Comp.colori()); }
        };
        barra.setTag(Pezzi.SENZA_FILO);
        su.addView(barra, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Stile.dp(20)));
        su.addView(Pezzi.Legenda.componenti(c), Pezzi.largo());

        l.addView(Pezzi.capo(c, T.s(R.string.what_it_used)));
        Pezzi.Gruppo t = gruppo();
        if (x.divisa()) t.addView(Pezzi.riga(c, true, "mAh", T.s(R.string.col_on), T.s(R.string.col_off), T.s(R.string.total_2)));
        List<Map.Entry<String, Consumi.Voce>> e = new ArrayList<>(u.voci[0].entrySet());
        e.sort((a, b) -> Double.compare(b.getValue().mah, a.getValue().mah));
        for (Map.Entry<String, Consumi.Voce> k : e) {
            Consumi.Voce v = k.getValue();
            if (v.mah < 0.005) continue;
            String nome = Comp.nome(k.getKey()) + (v.ms >= 1000 ? "\n" + F.durata(v.ms) : "");
            t.addView(x.divisa() ? Pezzi.riga(c, false, nome, F.mah(u.mah(1, k.getKey())), F.mah(u.mah(2, k.getKey())), F.mah(v.mah))
                    : Pezzi.riga(c, false, nome, F.mah(v.mah) + " mAh"));
        }
        if (x.divisa()) l.addView(Pezzi.nota(c, T.s(R.string.on_and_off_refer_to_the_screen_the_total)));
    }

    private void elenco(String capo, List<Registro.Voce> v, boolean tempo, boolean sensori) {
        if (v.isEmpty()) return;
        l.addView(Pezzi.capo(c, capo));
        Pezzi.Gruppo t = gruppo();
        int n = 0;
        for (Registro.Voce k : v) {
            if (n++ == 8) { l.addView(Pezzi.nota(c, T.s(R.string.and) + (v.size() - 8) + T.s(R.string.smaller_ones))); break; }
            Riga r = new Riga(c);
            r.metti(sensori ? Comp.sensore(k.nome) : SchermoRisvegli.pulito(k.nome), tempo && k.n > 0 ? F.volte(k.n) : "",
                    tempo ? F.durata(k.ms) : F.num(k.n, 0), tempo ? "" : k.n == 1 ? T.s(R.string.col_time) : T.s(R.string.col_times_2));
            t.addView(r);
        }
    }

    private void componente(String k) {
        Consumi x = Dati.consumi;
        Consumi.Voce v = x.telefono.voci[0].get(k);
        titolo(Comp.nome(k), "", null);
        if (v == null) return;
        Pezzi.Gruppo t = grande(v.mah, F.num(v.mah * 100 / x.calcolato, 1) + T.s(R.string.of_all_usage) + (v.ms > 0 ? T.s(R.string.active_for_2) + F.durata(v.ms) : ""));
        if (x.divisa()) t.addView(Pezzi.riga(c, false, T.s(R.string.with_screen_on), F.mah(x.telefono.mah(1, k)) + " mAh"));
        if (x.divisa()) t.addView(Pezzi.riga(c, false, T.s(R.string.with_screen_off), F.mah(x.telefono.mah(2, k)) + " mAh"));
        List<Consumi.Uso> u = new ArrayList<>();
        for (Consumi.Uso a : x.app) if (a.mah(0, k) >= 0.05) u.add(a);
        if (u.isEmpty()) { l.addView(Pezzi.nota(c, T.s(R.string.the_system_does_not_attribute_it_to_any))); return; }
        u.sort((a, b) -> Double.compare(b.mah(0, k), a.mah(0, k)));
        l.addView(Pezzi.capo(c, T.s(R.string.apps_that_used_it)));
        t = gruppo();
        int col = Comp.colore(k);
        for (Consumi.Uso a : u) {
            Nomi.Nome n = Nomi.di(c, a.uid);
            double m = a.mah(0, k);
            Consumi.Voce w = a.voci[0].get(k);
            Riga r = new Riga(c).icona(n.icona, true)
                    .barra(new float[]{(float) a.mah(1, k), (float) a.mah(2, k)}, new int[]{col, SchermoComponenti.chiaro(col)}, (float) (m / u.get(0).mah(0, k)));
            r.metti(n.nome, F.num(m * 100 / v.mah, 1) + "%" + (w.ms >= 1000 ? ", " + F.durata(w.ms) : ""), F.mah(m), "mAh");
            t.addView(Pezzi.tocca(r, () -> Dettaglio.apriApp(c, a.uid)));
        }
    }
}
