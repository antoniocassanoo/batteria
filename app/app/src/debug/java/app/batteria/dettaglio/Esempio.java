package app.batteria.dettaglio;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.BitmapDrawable;
import java.util.Random;

/** Dati inventati per le immagini pubbliche: app che non esistono, con icone disegnate qui. */
final class Esempio {
    private static final long ORA = 3600000L;
    private static final String[][] NOMI = {{"Mappe", "Maps"}, {"Messaggi", "Messages"}, {"Musica", "Music"}, {"Video", "Video"},
            {"Browser", "Browser"}, {"Foto", "Photos"}, {"Podcast", "Podcasts"}, {"Posta", "Mail"}, {"Meteo", "Weather"}};
    private static final int[] TINTE = {0xFF2E9E6B, 0xFF3B7DE0, 0xFFD8476F, 0xFFD9542B, 0xFF5561D8, 0xFFB98A12, 0xFF8A4FC4, 0xFF2A8FB8, 0xFF4C93E6};
    /** cpu, screen, mobile_radio, video, camera, bluetooth, audio, gnss: mAh a schermo acceso e spento. */
    private static final double[][][] MAH = {
            {{88, 142, 46, 0, 0, 0, 6, 31}, {24, 0, 18, 0, 0, 0, 4, 22}}, {{54, 176, 22, 0, 11, 0, 3, 0}, {19, 0, 14, 0, 0, 0, 0, 0}},
            {{12, 18, 9, 0, 0, 5, 6, 0}, {71, 0, 38, 0, 0, 34, 29, 0}}, {{31, 121, 28, 52, 0, 0, 9, 0}, {0, 0, 0, 0, 0, 0, 0, 0}},
            {{47, 96, 25, 4, 0, 0, 1, 0}, {5, 0, 3, 0, 0, 0, 0, 0}}, {{22, 41, 4, 0, 58, 0, 0, 1}, {7, 0, 2, 0, 0, 0, 0, 0}},
            {{4, 6, 3, 0, 0, 2, 2, 0}, {22, 0, 11, 0, 0, 13, 12, 0}}, {{9, 24, 6, 0, 0, 0, 0, 0}, {8, 0, 9, 0, 0, 0, 0, 0}},
            {{3, 7, 1, 0, 0, 0, 0, 2}, {2, 0, 3, 0, 0, 0, 0, 3}}, {{118, 9, 4, 0, 6, 8, 0, 0}, {96, 0, 6, 0, 0, 11, 0, 0}}};
    private static final String[] K = {"cpu", "screen", "mobile_radio", "video", "camera", "bluetooth", "audio", "gnss"};

    static void metti(Context c) {
        boolean it = c.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("it");
        Consumi x = new Consumi();
        x.capacita = 5000;
        for (int i = 0; i < MAH.length; i++) {
            Consumi.Uso u = new Consumi.Uso();
            u.uid = i == NOMI.length ? 1000 : 10900 + i;
            for (int a = 0; a < 2; a++) for (int k = 0; k < K.length; k++) {
                double v = MAH[i][a][k];
                if (v <= 0) continue;
                somma(u, a + 1, k, v); somma(u, 0, k, v); somma(x.telefono, a + 1, k, v); somma(x.telefono, 0, k, v);
                u.totale += v; x.calcolato += v;
                if (k != 1) { if (a == 0) u.statoMah[0] += v; else { u.statoMah[1] += v * 0.7; u.statoMah[2] += v * 0.3; } }
            }
            if (i < NOMI.length) {
                u.statoMs[0] = (long) (MAH[i][0][1] * 72000); u.statoMs[1] = (long) (MAH[i][1][0] * 170000);
                u.statoMs[2] = (long) ((MAH[i][1][2] + 3) * 90000);
                Nomi.Nome n = new Nomi.Nome();
                n.nome = NOMI[i][it ? 0 : 1]; n.sotto = "example." + NOMI[i][1].toLowerCase(java.util.Locale.ROOT); n.icona = icona(c, i);
                Nomi.metti(u.uid, n);
            }
            x.app.add(u);
        }
        x.app.sort((a, b) -> Double.compare(b.totale, a.totale));
        x.calcolato += 61; x.telefono.totale = x.calcolato;

        Registro g = new Registro();
        long ora = System.currentTimeMillis();
        g.inizio = ora - 23 * ORA; g.batteriaMs = 23 * ORA; g.spentoMs = 17 * ORA + ORA / 3; g.spentoSvegliaMs = 4 * ORA + ORA / 6;
        g.scaricaMah = Math.round(x.calcolato) + 42; g.scaricaSpentoMah = 655;
        Random r = new Random(7);
        double mah = 3500, t = 262;
        for (int m = -30 * 60; m <= 0; m += 6) {
            double h = ((ora / 60000 + m) % 1440) / 60.0;
            boolean carica = m < -23 * 60 && m > -24.6 * 60, notte = m > -13 * 60 && m < -6 * 60;
            boolean acceso = !notte && r.nextInt(100) < 34;
            double ma = carica ? -1500 : notte ? 22 : acceso ? 210 + r.nextInt(250) : 48;
            mah = Math.min(5000, mah - ma / 10);
            t += ((carica ? 335 : notte ? 238 : acceso ? 318 : 272) - t) * 0.12;
            Registro.Punto p = new Registro.Punto();
            p.t = ora + m * 60000L; p.mah = (int) mah; p.livello = (int) Math.round(mah / 50); p.mv = 3500 + (int) (mah * 0.17); p.temp = (int) t; p.carica = carica;
            g.punti.add(p);
            if (acceso) {
                Registro.Tratto s = new Registro.Tratto(p.t, null); s.a = p.t + 60000L * (2 + r.nextInt(4)); g.schermo.add(s);
            }
        }
        long acceso = 0;
        for (Registro.Tratto k : g.schermo) if (k.da >= g.inizio) acceso += k.a - k.da;
        g.spentoMs = g.batteriaMs - acceso; g.spentoSvegliaMs = g.spentoMs * 23 / 100;
        String[][] wl = {{"AudioMix", "Playback"}, {"RouteGuidance"}, {"SyncLoop", "Push"}, {"EpisodeDownload"}, {"IncomingMessage"}, {"DeviceIdle", "AlarmClock", "NetworkStats"}};
        int[] chi = {10902, 10900, 10907, 10906, 10901, 1000}, min = {54, 31, 12, 9, 6, 17}, sv = {4, 12, 61, 18, 27, 214};
        for (int i = 0; i < chi.length; i++) {
            Registro.Uid u = new Registro.Uid(chi[i]);
            u.svegliaMs = min[i] * 60000L; u.sveglie = sv[i];
            for (String s : wl[i]) u.wakelock.add(new Registro.Voce(s, min[i] * 41000L / (u.wakelock.size() + 1), 9 + i));
            u.allarmi.add(new Registro.Voce(i == 5 ? "TIME_TICK" : "REFRESH", 0, sv[i]));
            u.mobileRx = min[i] * 7000000L; u.mobileTx = min[i] * 600000L; u.wifiRx = min[i] * 21000000L; u.wifiTx = min[i] * 900000L; u.radioMs = min[i] * 50000L;
            g.uid.put(u.uid, u);
        }
        String[] ker = {"PowerManagerService.WakeLocks", "wlan_rx_wake", "modem_ipc", "alarmtimer", "sensor_hub"}, cau = {"rtc_alarm", "wlan_irq", "Abort: pending wakeup", "bt_host_irq"};
        int[] km = {71, 22, 14, 6, 3}, cn = {318, 142, 57, 21};
        for (int i = 0; i < ker.length; i++) g.kernel.add(new Registro.Voce(ker[i], km[i] * 60000L, km[i] * 13L));
        for (int i = 0; i < cau.length; i++) g.cause.add(new Registro.Voce(cau[i], 0, cn[i]));
        Dati.consumi = x; Dati.registro = g; Dati.completo = true; Dati.errore = null;
    }

    /** Le stesse app come le vede chi non ha i permessi di sistema: solo il totale stimato e il tempo sullo schermo. */
    static void stima() {
        Consumi v = Dati.consumi, x = new Consumi();
        x.stima = true; x.capacita = v.capacita; x.calcolato = v.calcolato;
        double resto = x.calcolato;
        for (Consumi.Uso u : v.app) {
            if (u.uid == 1000) continue;
            Consumi.Uso n = new Consumi.Uso();
            n.uid = u.uid; n.statoMs[0] = u.statoMs[0]; n.totale = u.totale * 0.8; resto -= n.totale;
            x.app.add(n);
        }
        Consumi.Uso n = new Consumi.Uso();
        n.uid = Stima.RESTO; n.totale = resto; x.app.add(n);
        x.app.sort((a, b) -> Double.compare(b.totale, a.totale));
        x.telefono.totale = x.calcolato;
        Dati.consumi = x; Dati.completo = false;
    }

    private static void somma(Consumi.Uso u, int ambito, int k, double v) {
        Consumi.Voce w = u.voci[ambito].get(K[k]);
        if (w == null) u.voci[ambito].put(K[k], w = new Consumi.Voce());
        w.mah += v; w.app += v;
        if (k == 3 || k == 6 || k == 7) w.ms += (long) (v * 95000);
    }

    private static BitmapDrawable icona(Context c, int i) {
        int l = 192;
        Bitmap b = Bitmap.createBitmap(l, l, Bitmap.Config.ARGB_8888);
        Canvas k = new Canvas(b);
        k.scale(l / 24f, l / 24f);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(TINTE[i]); k.drawRoundRect(0, 0, 24, 24, 5.6f, 5.6f, p);
        p.setColor(0xFFFFFFFF);
        Path v = new Path();
        switch (i) {
            case 0: v.addCircle(12, 10, 5, Path.Direction.CW); v.moveTo(7.6f, 12.3f); v.lineTo(16.4f, 12.3f); v.lineTo(12, 19); v.close(); k.drawPath(v, p); p.setColor(TINTE[i]); k.drawCircle(12, 10, 2, p); break;
            case 1: k.drawRoundRect(5, 6, 19, 16, 3, 3, p); v.moveTo(8, 15); v.lineTo(8, 19.5f); v.lineTo(13, 15); v.close(); k.drawPath(v, p); break;
            case 2: k.drawCircle(8.6f, 16.5f, 2.7f, p); k.drawCircle(16.3f, 14.8f, 2.7f, p); k.drawRect(9.9f, 6.5f, 11.3f, 16.5f, p); k.drawRect(17.6f, 4.8f, 19, 14.8f, p); v.moveTo(9.9f, 6.5f); v.lineTo(19, 4.5f); v.lineTo(19, 7.5f); v.lineTo(9.9f, 9.5f); v.close(); k.drawPath(v, p); break;
            case 3: v.moveTo(8.5f, 6); v.lineTo(18.5f, 12); v.lineTo(8.5f, 18); v.close(); k.drawPath(v, p); break;
            case 4: p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); k.drawCircle(12, 12, 6.6f, p); k.drawOval(9, 5.4f, 15, 18.6f, p); k.drawLine(5.4f, 12, 18.6f, 12, p); break;
            case 5: v.moveTo(4.5f, 18); v.lineTo(10, 9.5f); v.lineTo(13.5f, 14.5f); v.lineTo(15.5f, 12); v.lineTo(19.5f, 18); v.close(); k.drawPath(v, p); k.drawCircle(16.3f, 7.6f, 1.9f, p); break;
            case 6: k.drawRoundRect(9.4f, 4.8f, 14.6f, 14, 2.6f, 2.6f, p); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.6f); k.drawArc(6.6f, 6.5f, 17.4f, 16.8f, 0, 180, false, p); k.drawLine(12, 16.8f, 12, 19.6f, p); break;
            case 7: k.drawRoundRect(4.8f, 7, 19.2f, 17.5f, 1.8f, 1.8f, p); p.setColor(TINTE[i]); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f); v.moveTo(5.4f, 8.4f); v.lineTo(12, 13.2f); v.lineTo(18.6f, 8.4f); k.drawPath(v, p); break;
            default: k.drawCircle(15.5f, 9, 3.4f, p); p.setColor(0xFFDCEBFF); k.drawCircle(9, 14.2f, 3.4f, p); k.drawCircle(13, 12.8f, 4, p); k.drawRoundRect(5.8f, 13.6f, 18.4f, 17.6f, 2, 2, p);
        }
        return new BitmapDrawable(c.getResources(), b);
    }

    private Esempio() { }
}
