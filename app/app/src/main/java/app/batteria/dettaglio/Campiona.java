package app.batteria.dettaglio;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Storico dell'app: una riga ogni quarto d'ora circa, quando il telefono è già sveglio. Resta anche dopo una carica completa. */
public class Campiona extends JobService {
    private static final int LAVORO = 1;

    static void programma(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (s.getPendingJob(LAVORO) != null) return;
        s.schedule(new JobInfo.Builder(LAVORO, new ComponentName(c, Campiona.class))
                .setPeriodic(15 * 60000L).setPersisted(true).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        scrivi(this);
        return false;
    }

    @Override public boolean onStopJob(JobParameters p) { return false; }

    private static File file(Context c) { return new File(c.getFilesDir(), "campioni.csv"); }

    private static final int MASSIMO = 20000; // circa sette mesi
    private static long ultimo;

    static synchronized void scrivi(Context c) {
        if (System.currentTimeMillis() - ultimo < 60000) return;
        ultimo = System.currentTimeMillis();
        Istante x = Istante.leggi(c);
        try (FileWriter w = new FileWriter(file(c), true)) {
            w.write(System.currentTimeMillis() + "," + x.livello + "," + x.mv + "," + x.temp + "," + Math.round(x.mah) + "," + (x.carica ? 1 : 0) + "\n");
        } catch (IOException e) { Log.e(Dati.T, "campione", e); }
    }

    /** Tiene la metà più recente, passando da un file nuovo: un'interruzione non rovina quello vecchio. */
    private static void accorcia(Context c, List<Registro.Punto> v) {
        v.subList(0, v.size() - MASSIMO / 2).clear();
        File n = new File(c.getFilesDir(), "campioni.nuovo");
        try (FileWriter w = new FileWriter(n)) {
            for (Registro.Punto p : v) w.write(p.t + "," + p.livello + "," + p.mv + "," + p.temp + "," + p.mah + "," + (p.carica ? 1 : 0) + "\n");
        } catch (IOException e) { Log.e(Dati.T, "campioni", e); return; }
        if (!n.renameTo(file(c))) Log.e(Dati.T, "campioni: file non sostituito");
    }

    static synchronized List<Registro.Punto> leggi(Context c) {
        List<Registro.Punto> out = new ArrayList<>();
        if (!file(c).exists()) return out;
        try (BufferedReader r = new BufferedReader(new FileReader(file(c)))) {
            String l;
            while ((l = r.readLine()) != null) {
                String[] v = l.split(",");
                if (v.length < 6) continue;
                try {
                    Registro.Punto p = new Registro.Punto();
                    p.t = Long.parseLong(v[0]); p.livello = Integer.parseInt(v[1]); p.mv = Integer.parseInt(v[2]);
                    p.temp = Integer.parseInt(v[3]); p.mah = Integer.parseInt(v[4]); p.carica = v[5].equals("1");
                    if (out.isEmpty() || p.t > out.get(out.size() - 1).t) out.add(p);
                } catch (NumberFormatException ignored) { }
            }
        } catch (IOException e) { Log.e(Dati.T, "campioni", e); }
        if (out.size() > MASSIMO) accorcia(c, out);
        return out;
    }
}
