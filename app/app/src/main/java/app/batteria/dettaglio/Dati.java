package app.batteria.dettaglio;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.util.Log;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Legge batterystats e tiene l'ultima lettura per tutte le schermate. */
final class Dati {
    static final String T = "Batteria";
    static final String[] PERMESSI = {"DUMP", "BATTERY_STATS", "PACKAGE_USAGE_STATS", "INTERACT_ACROSS_USERS"};

    interface Ascolto { void cambiato(); }

    static volatile Consumi consumi;
    static volatile Registro registro;
    static volatile List<Registro.Punto> campioni = new ArrayList<>();
    static volatile String errore;
    static volatile long letto;
    static volatile boolean leggo, completo;

    private static final ExecutorService fila = Executors.newSingleThreadExecutor();
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static final List<Ascolto> ascolti = new ArrayList<>();

    static void ascolta(Ascolto a) { if (!ascolti.contains(a)) ascolti.add(a); }
    static void lascia(Ascolto a) { ascolti.remove(a); }
    private static void avvisa() { ui.post(() -> { for (Ascolto a : new ArrayList<>(ascolti)) a.cambiato(); }); }

    /** I dati completi: DUMP si dà solo da adb, l'accesso all'utilizzo anche dalle Impostazioni. */
    static boolean permessi(Context c) { return concesso(c, "DUMP") && Stima.accesso(c); }

    static boolean concesso(Context c, String p) { return c.checkSelfPermission("android.permission." + p) == PackageManager.PERMISSION_GRANTED; }

    /** Rilegge se la lettura ha più di un minuto, o subito se forzata. */
    static void aggiorna(Context ctx, boolean forza) {
        Context c = ctx.getApplicationContext();
        boolean nuovi = permessi(c) != completo || consumi == null && Stima.accesso(c); // un permesso appena dato
        if (leggo || !forza && !nuovi && letto > 0 && SystemClock.elapsedRealtime() - letto < 60000) return;
        leggo = true;
        avvisa();
        fila.execute(() -> {
            String e = null;
            try {
                Campiona.scrivi(c);
                campioni = Campiona.leggi(c);
                boolean fatto = false;
                if (permessi(c)) {
                    try { completi(c); fatto = true; } catch (Exception x) { Log.e(T, "dati completi", x); e = String.valueOf(x.getMessage()); }
                }
                if (!fatto && Stima.accesso(c)) {
                    Stima s = Stima.fai(c, campioni);
                    for (Consumi.Uso u : s.consumi.app) Nomi.di(c, u.uid);
                    registro = s.registro; consumi = s.consumi;
                } else if (!fatto) { registro = null; consumi = null; }
                completo = fatto;
                letto = SystemClock.elapsedRealtime();
            } catch (Throwable x) {
                Log.e(T, "lettura", x);
                e = String.valueOf(x.getMessage());
            }
            errore = e;
            leggo = false;
            avvisa();
        });
    }

    private static void completi(Context c) throws Exception {
        long t0 = SystemClock.elapsedRealtime();
        Consumi x;
        try (BufferedReader r = apri("--usage")) { x = Consumi.leggi(r); }
        if (!x.app.isEmpty()) {
            for (Consumi.Uso u : x.app) Nomi.di(c, u.uid);
            consumi = x; completo = true;
            avvisa();
        }
        long t1 = SystemClock.elapsedRealtime();
        // «-c» e non «--checkin»: quest'ultimo cancella le statistiche completate vecchie.
        Registro g;
        try (BufferedReader r = apri("-c")) { g = Registro.leggi(r); }
        // Dove il telefono non conta i mAh, la carica della storia si ricava dalla percentuale.
        double piena = g.capacita > 0 ? g.capacita : Istante.capacita(c);
        for (Registro.Punto p : g.punti) p.mah = (int) Math.round(Istante.carica(p.mah, p.livello, piena));
        if (x.app.isEmpty()) x = Consumi.daRegistro(g);
        if (x.app.isEmpty() && g.uid.isEmpty()) throw new IOException("batterystats: no data");
        for (Consumi.Uso u : x.app) Nomi.di(c, u.uid);
        for (Integer u : g.uid.keySet()) Nomi.di(c, u);
        consumi = x; registro = g;
        Log.i(T, "consumi " + (t1 - t0) + " ms, registro " + (SystemClock.elapsedRealtime() - t1) + " ms, app " + x.app.size() + ", punti " + g.punti.size());
    }

    private static BufferedReader apri(String... arg) throws Exception {
        IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "batterystats");
        if (b == null) throw new IOException("batterystats not found");
        ParcelFileDescriptor[] p = ParcelFileDescriptor.createPipe();
        new Thread(() -> {
            try { b.dump(p[1].getFileDescriptor(), arg); } catch (Exception e) { Log.e(T, "dump", e); }
            try { p[1].close(); } catch (IOException ignored) { }
        }, "dump").start();
        return new BufferedReader(new InputStreamReader(new ParcelFileDescriptor.AutoCloseInputStream(p[0]), StandardCharsets.UTF_8), 1 << 16);
    }

    private Dati() { }
}
