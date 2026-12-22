package app.batteria.dettaglio;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Gli aggiornamenti: chiede a GitHub qual è l'ultima versione, la scarica quando lo si chiede e la passa ad Android, che domanda conferma.
 * È l'unica parte dell'app che usa la rete, e solo con l'app aperta: niente lavori in background.
 */
final class Aggiorna {
    static final String PAGINA = "https://github.com/antoniocassanoo/batteria/releases";
    private static final String FONTE = "https://api.github.com/repos/antoniocassanoo/batteria/releases/latest";
    private static final String APK = "batteria.apk";
    private static final long GIORNO = 24 * 3600000L, ORA = 3600000L;
    private static final long MASSIMO = 100 << 20;

    enum Stato { FERMO, CERCO, SCARICO, INSTALLO }

    static volatile Stato stato = Stato.FERMO;
    static volatile int percento;
    /** Il testo dell'ultimo errore, 0 se è andato tutto bene. */
    static volatile int errore;
    /** L'APK nuovo è già nel telefono, controllato. */
    private static volatile boolean pronta;
    /** La schermata dell'app davanti, null se non ce n'è: la conferma di Android si apre da lì, nella stessa finestra. */
    @android.annotation.SuppressLint("StaticFieldLeak") private static volatile Activity davanti; // svuotata in onPause
    /** Aperta la pagina del permesso di installare app: al ritorno si continua. */
    private static boolean attesa;
    private static long tentato;

    private static final ExecutorService fila = Executors.newSingleThreadExecutor();
    private static final Handler ui = new Handler(Looper.getMainLooper());
    private static final List<Runnable> ascolti = new ArrayList<>();

    static void ascolta(Activity a, Runnable r) {
        davanti = a;
        if (!ascolti.contains(r)) ascolti.add(r);
        if (!attesa) return;
        attesa = false;
        if (a.getPackageManager().canRequestPackageInstalls()) aggiorna(a);
        else passa(Stato.FERMO, R.string.allow_first);
    }

    static void lascia(Activity a, Runnable r) { ascolti.remove(r); if (davanti == a) davanti = null; }
    private static void avvisa() { ui.post(() -> { for (Runnable r : new ArrayList<>(ascolti)) r.run(); }); }
    private static void passa(Stato s, int e) { errore = e; stato = s; avvisa(); }

    private static SharedPreferences carte(Context c) { return c.getSharedPreferences("aggiorna", Context.MODE_PRIVATE); }

    static boolean attivo(Context c) { return carte(c).getBoolean("attivo", true); }
    static void attivo(Context c, boolean si) { carte(c).edit().putBoolean("attivo", si).apply(); }
    static long ultimo(Context c) { return carte(c).getLong("ultimo", 0); }
    static long peso(Context c) { return carte(c).getLong("peso", 0); }
    static boolean pronta() { return pronta; }

    static String installata(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (PackageManager.NameNotFoundException e) { return "0"; }
    }

    /** La versione nuova trovata nell'ultimo controllo, null se quella installata è l'ultima. */
    static String nuova(Context c) {
        String v = carte(c).getString("versione", null);
        return v != null && confronta(v, installata(c)) > 0 ? v : null;
    }

    /** Come «nuova», ma null anche se si è scelto di saltarla. */
    static String daMostrare(Context c) {
        String v = nuova(c);
        return v == null || v.equals(carte(c).getString("saltata", null)) ? null : v;
    }

    static boolean saltata(Context c) { return nuova(c) != null && daMostrare(c) == null; }

    static void salta(Context c) { carte(c).edit().putString("saltata", nuova(c)).apply(); avvisa(); }

    static void trovata(Context c, String versione, String url, String sha, long peso) {
        carte(c).edit().putString("versione", versione).putString("url", url).putString("sha", sha).putLong("peso", peso)
                .putLong("ultimo", System.currentTimeMillis()).apply();
    }

    /** 1.10 viene dopo 1.9: si confrontano i numeri, non le lettere. */
    static int confronta(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = Integer.compare(numero(x, i), numero(y, i));
            if (d != 0) return d;
        }
        return 0;
    }

    private static int numero(String[] v, int i) {
        try { return i < v.length ? Integer.parseInt(v[i].trim()) : 0; } catch (NumberFormatException e) { return 0; }
    }

    /** All'apertura al massimo una volta al giorno, e in silenzio se la rete manca; a mano sempre. */
    static void cerca(Context ctx, boolean aMano) {
        Context c = ctx.getApplicationContext();
        if (stato == Stato.CERCO || stato == Stato.SCARICO) return;
        if (!aMano) {
            long passati = System.currentTimeMillis() - ultimo(c);
            if (!attivo(c) || passati >= 0 && passati < GIORNO) return;
            if (tentato > 0 && SystemClock.elapsedRealtime() - tentato < ORA) return;
        }
        tentato = SystemClock.elapsedRealtime();
        passa(Stato.CERCO, 0);
        fila.execute(() -> {
            int e = 0;
            try { chiedi(c); }
            catch (Exception x) { Log.w(Dati.T, "aggiornamenti", x); if (aMano) e = R.string.check_failed; }
            passa(Stato.FERMO, e);
        });
    }

    private static void chiedi(Context c) throws Exception {
        HttpURLConnection h = apri(FONTE);
        JSONObject j;
        try (InputStream in = h.getInputStream()) {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[8192];
            for (int n; (n = in.read(b)) > 0; ) { o.write(b, 0, n); if (o.size() > 1 << 20) throw new IOException("answer too long"); }
            j = new JSONObject(o.toString("UTF-8"));
        } finally { h.disconnect(); }
        String v = j.getString("tag_name").replaceFirst("^v", "");
        JSONArray a = j.getJSONArray("assets");
        for (int i = 0; i < a.length(); i++) {
            JSONObject f = a.getJSONObject(i);
            String url = f.getString("browser_download_url");
            if (!APK.equals(f.getString("name")) || !url.startsWith(PAGINA + "/download/")) continue;
            String d = f.optString("digest", "");
            if (!v.equals(carte(c).getString("versione", null))) pronta = false;
            trovata(c, v, url, d.startsWith("sha256:") ? d.substring(7) : "", f.getLong("size"));
            if (nuova(c) == null && file(c).delete()) Log.i(Dati.T, "tolto l'APK dell'aggiornamento già installato");
            return;
        }
        throw new IOException("no " + APK + " in " + v);
    }

    private static HttpURLConnection apri(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(20000);
        h.setRequestProperty("User-Agent", "Batteria");
        int r = h.getResponseCode();
        if (r != 200) { h.disconnect(); throw new IOException("HTTP " + r); }
        return h;
    }

    /** Scarica la versione nuova, se non c'è già, e apre l'installazione. */
    static void aggiorna(Context ctx) {
        Context c = ctx.getApplicationContext();
        if (stato == Stato.CERCO || stato == Stato.SCARICO || nuova(c) == null) return;
        percento = 0;
        boolean gia = pronta && file(c).exists();
        passa(gia ? Stato.INSTALLO : Stato.SCARICO, 0);
        fila.execute(() -> {
            try { if (!gia) scarica(c); }
            catch (Exception x) { Log.w(Dati.T, "scaricamento", x); passa(Stato.FERMO, R.string.download_failed); return; }
            pronta = true;
            if (davanti == null) { passa(Stato.FERMO, 0); return; } // la conferma si apre al prossimo tocco
            passa(Stato.INSTALLO, 0);
            if (!c.getPackageManager().canRequestPackageInstalls()) { ui.post(() -> permesso(c)); return; }
            try { installa(c); }
            catch (Exception x) { Log.w(Dati.T, "installazione", x); passa(Stato.FERMO, R.string.install_failed); }
        });
    }

    private static void permesso(Context c) {
        Activity a = davanti;
        if (a == null) { passa(Stato.FERMO, 0); return; }
        try {
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName())));
            attesa = true;
        } catch (ActivityNotFoundException e) { passa(Stato.FERMO, R.string.install_failed); }
    }

    private static File file(Context c) { return new File(c.getCacheDir(), APK); }

    private static void scarica(Context c) throws Exception {
        SharedPreferences s = carte(c);
        long peso = s.getLong("peso", 0);
        String sha = s.getString("sha", "");
        MessageDigest m = MessageDigest.getInstance("SHA-256");
        HttpURLConnection h = apri(s.getString("url", ""));
        long tot = 0;
        try (InputStream in = h.getInputStream(); OutputStream o = new FileOutputStream(file(c))) {
            byte[] b = new byte[1 << 15];
            for (int n; (n = in.read(b)) > 0; ) {
                o.write(b, 0, n); m.update(b, 0, n);
                if ((tot += n) > MASSIMO) throw new IOException("file too large");
                int p = peso > 0 ? (int) Math.min(100, tot * 100 / peso) : 0;
                if (p >= percento + 5) { percento = p; avvisa(); }
            }
        } finally { h.disconnect(); }
        StringBuilder x = new StringBuilder();
        for (byte k : m.digest()) x.append(String.format("%02x", k));
        if (peso > 0 && tot != peso || !sha.isEmpty() && !sha.equalsIgnoreCase(x.toString())) throw new IOException("the file is not the published one");
        PackageManager pm = c.getPackageManager();
        PackageInfo i = pm.getPackageArchiveInfo(file(c).getPath(), 0);
        if (i == null || !c.getPackageName().equals(i.packageName) || i.getLongVersionCode() <= pm.getPackageInfo(c.getPackageName(), 0).getLongVersionCode())
            throw new IOException("not a newer version of this app");
    }

    /** Android controlla da sé che la firma sia la stessa della versione installata. */
    private static void installa(Context c) throws IOException {
        PackageInstaller p = c.getPackageManager().getPackageInstaller();
        for (PackageInstaller.SessionInfo v : p.getMySessions()) try { p.abandonSession(v.getSessionId()); } catch (RuntimeException ignored) { }
        PackageInstaller.SessionParams k = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        k.setAppPackageName(c.getPackageName());
        k.setSize(file(c).length());
        k.setInstallReason(PackageManager.INSTALL_REASON_USER);
        int id = p.createSession(k);
        try (PackageInstaller.Session s = p.openSession(id)) {
            try (InputStream in = new FileInputStream(file(c)); OutputStream o = s.openWrite(APK, 0, file(c).length())) {
                byte[] b = new byte[1 << 15];
                for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
                s.fsync(o);
            }
            // Modificabile perché è Android a scriverci dentro l'esito; l'intent nomina la classe, quindi arriva solo qui.
            int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            s.commit(PendingIntent.getBroadcast(c, id, new Intent(c, Esito.class), f).getIntentSender());
        }
    }

    /** Quello che Android risponde: prima chiede la conferma, poi dice com'è andata. Se riesce, l'app viene chiusa e sostituita. */
    public static class Esito extends BroadcastReceiver {
        @Override @SuppressWarnings("deprecation") public void onReceive(Context c, Intent i) {
            int s = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (s == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent k = i.getParcelableExtra(Intent.EXTRA_INTENT);
                Activity a = davanti;
                if (a == null) { passa(Stato.FERMO, 0); return; } // si riprende al prossimo tocco
                try { a.startActivity(k); }
                catch (RuntimeException e) { Log.w(Dati.T, "conferma", e); passa(Stato.FERMO, R.string.install_failed); }
            } else if (s == PackageInstaller.STATUS_SUCCESS || s == PackageInstaller.STATUS_FAILURE_ABORTED) passa(Stato.FERMO, 0);
            else {
                Log.w(Dati.T, "installazione: " + s + " " + i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE));
                passa(Stato.FERMO, R.string.install_failed);
            }
        }
    }

    private Aggiorna() { }
}
