package app.batteria.dettaglio;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import java.time.Duration;

/**
 * Una lettura della batteria in questo istante. Non chiede permessi.
 * I telefoni non seguono tutti la stessa regola: c'è chi dà la corrente in µA e chi in mA, chi la dà negativa in scarica
 * e chi positiva, chi non dà la carica in mAh. Qui diventa tutto uguale.
 */
final class Istante {
    int livello, mv, temp, stato, presa;
    /** mah = 0 e haCorrente = false quando il telefono non lo dice. */
    double mah, ma;
    boolean carica, haCorrente;
    /** Tempo stimato dal sistema: alla fine della carica, o alla batteria scarica. 0 = non lo sa. */
    long stimaMs;

    private static final int IGNOTA = 0, MICRO = 1, MILLI = 2;
    private static int unita = -1;
    private static double capacita = -1;
    private static boolean vista;

    static Istante leggi(Context c) {
        Istante x = new Istante();
        BatteryManager b = c.getSystemService(BatteryManager.class);
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i != null) {
            x.livello = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / Math.max(1, i.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            x.mv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            if (x.mv > 0 && x.mv < 100) x.mv *= 1000; // qualcuno scrive i volt
            x.temp = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
            x.stato = i.getIntExtra(BatteryManager.EXTRA_STATUS, 0);
            x.presa = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        }
        x.carica = x.stato == BatteryManager.BATTERY_STATUS_CHARGING || x.stato == BatteryManager.BATTERY_STATUS_FULL;
        x.mah = carica(b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER), x.livello, capacita(c));
        long i0 = b.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        boolean valida = i0 != Long.MIN_VALUE && i0 != Integer.MIN_VALUE;
        if (valida && i0 != 0) vista = true;
        x.haCorrente = valida && vista;
        x.ma = valida ? corrente(c, Math.abs(i0), x.carica || x.presa != 0) : 0;
        try {
            if (x.carica) x.stimaMs = Math.max(0, b.computeChargeTimeRemaining());
            else if (Build.VERSION.SDK_INT >= 31) {
                Duration d = c.getSystemService(PowerManager.class).getBatteryDischargePrediction();
                x.stimaMs = d == null ? 0 : d.toMillis();
            }
        } catch (RuntimeException ignored) { }
        return x;
    }

    /**
     * Android chiede i µA, ma alcuni telefoni danno i mA. A schermo acceso e in scarica nessun telefono scende sotto i 10 mA:
     * un numero più piccolo di 10 000 in quel momento può essere solo in mA. La risposta si ricorda, ma un valore oltre 20 000
     * la corregge: 20 A non li dà nessun telefono.
     */
    private static double corrente(Context c, long v, boolean attaccato) {
        SharedPreferences p = c.getSharedPreferences("telefono", Context.MODE_PRIVATE);
        if (unita < 0) unita = p.getInt("unita", IGNOTA);
        if (unita != MICRO && v >= 20000) {
            unita = MICRO;
            p.edit().putInt("unita", unita).apply();
        } else if (unita == IGNOTA && v > 0 && !attaccato && c.getSystemService(PowerManager.class).isInteractive()) {
            unita = v < 10000 ? MILLI : MICRO;
            p.edit().putInt("unita", unita).apply();
        }
        return unita == MILLI ? v : v / 1000.0;
    }

    /** La carica in mAh: dal contatore se è credibile, altrimenti da livello e capacità. */
    static double carica(int contatore, int livello, double capacita) {
        double mah = contatore <= 0 ? 0 : contatore < 20000 ? contatore : contatore / 1000.0;
        if (mah > 0 && livello >= 5) {
            double piena = mah * 100 / livello;
            if (piena < 800 || piena > 40000) mah = 0;
        }
        return mah > 0 ? mah : capacita > 0 ? capacita * livello / 100 : 0;
    }

    /** Capacità di fabbrica in mAh, dal profilo energetico del telefono; 0 se non si può leggere. */
    @SuppressLint("PrivateApi")
    static double capacita(Context c) {
        if (capacita >= 0) return capacita;
        try {
            Class<?> k = Class.forName("com.android.internal.os.PowerProfile");
            Object p = k.getConstructor(Context.class).newInstance(c.getApplicationContext());
            capacita = (double) k.getMethod("getBatteryCapacity").invoke(p);
            if (capacita < 500) capacita = 0; // i profili lasciati vuoti dal produttore
        } catch (ReflectiveOperationException | RuntimeException e) { capacita = 0; }
        return capacita;
    }
}
