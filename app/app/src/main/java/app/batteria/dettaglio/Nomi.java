package app.batteria.dettaglio;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Da numero UID a nome e icona. */
final class Nomi {
    static final class Nome { String nome, sotto = ""; Drawable icona; }

    private static final Map<Integer, Nome> cache = new ConcurrentHashMap<>();

    /** Dopo un cambio di lingua i nomi vanno riletti. */
    static void dimentica() { cache.clear(); }

    static Nome di(Context c, int uid) {
        Nome n = cache.get(uid);
        if (n == null) cache.put(uid, n = cerca(c, uid));
        return n;
    }

    /** Solo per le immagini di esempio. */
    static void metti(int uid, Nome n) { cache.put(uid, n); }

    private static Nome cerca(Context c, int uid) {
        Nome n = new Nome();
        String s = sistema(uid);
        if (s != null) { n.nome = s; n.sotto = uid == Stima.RESTO ? "" : T.s(R.string.system_uid) + uid; return n; }
        PackageManager pm = c.getPackageManager();
        String[] p = null;
        try { p = pm.getPackagesForUid(uid); } catch (RuntimeException ignored) { }
        if (p == null || p.length == 0) {
            n.nome = uid < 0 ? T.s(R.string.unattributed_traffic) : uid % 100000 >= 90000 ? T.s(R.string.isolated_process) : uid % 100000 < 10000 ? T.s(R.string.system_service) : T.s(R.string.removed_app);
            n.sotto = "UID " + uid;
            return n;
        }
        String scelto = p[0];
        for (String x : p) {
            Intent i = pm.getLaunchIntentForPackage(x);
            if (i != null) { scelto = x; break; }
        }
        n.sotto = scelto + F.altri(p.length - 1);
        try {
            ApplicationInfo a = pm.getApplicationInfo(scelto, PackageManager.MATCH_UNINSTALLED_PACKAGES);
            n.nome = String.valueOf(pm.getApplicationLabel(a));
            n.icona = pm.getApplicationIcon(a);
        } catch (PackageManager.NameNotFoundException e) { n.nome = scelto; }
        if (uid >= 100000) n.nome += T.s(R.string.dual);
        return n;
    }

    static String pacchetto(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return String.valueOf(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)));
        } catch (PackageManager.NameNotFoundException e) { return pkg; }
    }

    private static String sistema(int uid) {
        switch (uid) {
            case Stima.RESTO: return T.s(R.string.screen_off_and_system);
            case 0: return T.s(R.string.linux_kernel);
            case 1000: return T.s(R.string.android_system);
            case 1001: return T.s(R.string.phone_and_mobile_network);
            case 1002: return "Bluetooth";
            case 1003: return T.s(R.string.graphics);
            case 1010: return "Wi-Fi";
            case 1013: return T.s(R.string.media_server);
            case 1017: return T.s(R.string.key_store);
            case 1021: return "GPS";
            case 1027: return "NFC";
            case 1036: return T.s(R.string.system_log_logd);
            case 1040: return T.s(R.string.media_extractor);
            case 1041: return T.s(R.string.audio_server);
            case 1046: return T.s(R.string.video_and_audio_codecs);
            case 1047: return T.s(R.string.camera_server);
            case 1051: return "DNS";
            case 1053: return "WebView";
            case 1066: return T.s(R.string.system_statistics);
            case 1068: return T.s(R.string.secure_element);
            case 1069: return T.s(R.string.memory_lmkd);
            case 1073: return T.s(R.string.network_modules);
            case 2000: return "Shell (adb)";
            default: return null;
        }
    }

    private Nomi() { }
}
