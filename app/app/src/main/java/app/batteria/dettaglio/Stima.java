package app.batteria.dettaglio;

import android.app.AppOpsManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Process;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * I consumi per app senza i permessi di sistema: l'app misura quanta carica se ne va e la divide tra le app
 * che erano sullo schermo in quel momento. È una stima, e nelle schermate c'è scritto.
 */
final class Stima {
    static final int RESTO = -1000;
    private static final long ORA = 3600000L;

    Consumi consumi;
    Registro registro;

    static boolean accesso(Context c) {
        int m = c.getSystemService(AppOpsManager.class).unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), c.getPackageName());
        if (m == AppOpsManager.MODE_DEFAULT) return c.checkSelfPermission("android.permission.PACKAGE_USAGE_STATS") == PackageManager.PERMISSION_GRANTED;
        return m == AppOpsManager.MODE_ALLOWED;
    }

    static Stima fai(Context c, List<Registro.Punto> punti) {
        long adesso = System.currentTimeMillis();
        Stima s = new Stima();
        Registro g = s.registro = new Registro();
        g.punti.addAll(punti);
        // Il periodo è l'ultima scarica: dall'ultima volta che il telefono è stato staccato.
        int f = punti.size() - 1;
        while (f >= 0 && punti.get(f).carica) f--;
        int i = f;
        while (i > 0 && !punti.get(i - 1).carica) i--;
        boolean misura = f > i && punti.get(f).t - punti.get(i).t >= ORA && punti.get(i).mah > 0;
        long da = misura ? punti.get(i).t : adesso - 24 * ORA, a = misura ? punti.get(f).t : adesso;
        eventi(c, g, Math.min(da, adesso - 7 * 24 * ORA), adesso);

        g.inizio = da; g.batteriaMs = a - da;
        g.spentoMs = Math.max(0, a - da - dentro(g.schermo, da, a, null));
        Map<String, Long> tempi = new HashMap<>();
        dentro(g.primoPiano, da, a, tempi);
        Map<String, Double> mah = new HashMap<>();
        double tot = misura ? Math.max(0, punti.get(i).mah - punti.get(f).mah) : 0, resto = tot;
        if (tot > 0) {
            double base = riposo(punti, i, f, g);
            for (int k = i; k < f; k++) {
                Registro.Punto p = punti.get(k), q = punti.get(k + 1);
                double calo = p.mah - q.mah;
                if (calo <= 0) continue;
                Map<String, Long> t = new HashMap<>();
                long usate = dentro(g.primoPiano, p.t, q.t, t);
                if (usate <= 0) continue;
                double attive = Math.max(0, calo - base * (q.t - p.t - Math.min(usate, q.t - p.t)) / ORA);
                for (Map.Entry<String, Long> e : t.entrySet()) mah.merge(e.getKey(), attive * e.getValue() / usate, Double::sum);
            }
        }

        Consumi x = s.consumi = new Consumi();
        x.stima = true;
        x.capacita = Istante.capacita(c);
        if (x.capacita <= 0 && f >= 0 && punti.get(f).livello > 0) x.capacita = punti.get(f).mah * 100.0 / punti.get(f).livello;
        x.calcolato = x.telefono.totale = tot;
        Map<Integer, Consumi.Uso> perUid = new HashMap<>();
        for (Map.Entry<String, Long> e : tempi.entrySet()) {
            int uid;
            try { uid = c.getPackageManager().getApplicationInfo(e.getKey(), 0).uid; } catch (PackageManager.NameNotFoundException n) { continue; }
            Consumi.Uso u = perUid.get(uid);
            if (u == null) { perUid.put(uid, u = new Consumi.Uso()); u.uid = uid; x.app.add(u); }
            u.statoMs[0] += e.getValue();
            double m = mah.getOrDefault(e.getKey(), 0.0);
            u.totale += m; resto -= m;
        }
        if (resto > 0.5) { Consumi.Uso u = new Consumi.Uso(); u.uid = RESTO; u.totale = resto; x.app.add(u); }
        x.app.sort((p, q) -> tot > 0 ? Double.compare(q.totale, p.totale) : Long.compare(q.statoMs[0], p.statoMs[0]));
        return s;
    }

    /** Quanto consuma il telefono a schermo spento, in mA: la media dei tratti senza app aperte. */
    private static double riposo(List<Registro.Punto> p, int i, int f, Registro g) {
        double mah = 0; long ms = 0;
        for (int k = i; k < f; k++) {
            long t = p.get(k + 1).t - p.get(k).t;
            if (t <= 0 || dentro(g.schermo, p.get(k).t, p.get(k + 1).t, null) > t / 20) continue;
            mah += Math.max(0, p.get(k).mah - p.get(k + 1).mah); ms += t;
        }
        return ms < ORA / 2 ? 0 : mah * ORA / ms;
    }

    /** Somma i tratti dentro all'intervallo e, se richiesto, li divide per app. */
    private static long dentro(List<Registro.Tratto> v, long da, long a, Map<String, Long> per) {
        long s = 0;
        for (Registro.Tratto t : v) {
            long l = Math.min(a, t.a) - Math.max(da, t.da);
            if (l <= 0) continue;
            s += l;
            if (per != null) per.merge(t.chi, l, Long::sum);
        }
        return s;
    }

    private static void eventi(Context c, Registro g, long da, long a) {
        UsageEvents v = c.getSystemService(UsageStatsManager.class).queryEvents(da, a);
        if (v == null) return;
        UsageEvents.Event e = new UsageEvents.Event();
        Registro.Tratto app = null, luce = null;
        String classe = null;
        while (v.getNextEvent(e)) {
            long t = e.getTimeStamp();
            switch (e.getEventType()) {
                case UsageEvents.Event.ACTIVITY_RESUMED:
                    if (app == null || !app.chi.equals(e.getPackageName())) {
                        chiudi(g.primoPiano, app, t);
                        app = new Registro.Tratto(t, e.getPackageName());
                    }
                    classe = e.getClassName();
                    break;
                case UsageEvents.Event.ACTIVITY_PAUSED:
                case UsageEvents.Event.ACTIVITY_STOPPED:
                    if (app != null && app.chi.equals(e.getPackageName()) && (classe == null || classe.equals(e.getClassName()))) { chiudi(g.primoPiano, app, t); app = null; }
                    break;
                case UsageEvents.Event.SCREEN_INTERACTIVE:
                    if (luce == null) luce = new Registro.Tratto(t, null);
                    break;
                case UsageEvents.Event.SCREEN_NON_INTERACTIVE:
                case UsageEvents.Event.DEVICE_SHUTDOWN:
                    chiudi(g.schermo, luce, t); luce = null;
                    chiudi(g.primoPiano, app, t); app = null;
                    break;
                default:
            }
        }
        chiudi(g.schermo, luce, a);
        chiudi(g.primoPiano, app, a);
    }

    private static void chiudi(List<Registro.Tratto> v, Registro.Tratto t, long a) {
        if (t == null || a <= t.da) return;
        t.a = a;
        v.add(t);
    }
}
