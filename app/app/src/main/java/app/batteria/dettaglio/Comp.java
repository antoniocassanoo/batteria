package app.batteria.dettaglio;

import java.util.Map;

/** Nomi e inchiostri dei componenti. L'inchiostro segue il componente in tutta l'app. */
final class Comp {
    /** I sei con un inchiostro proprio, nell'ordine delle barre; il resto è grigio. */
    static final String[] INCHIOSTRO = {"cpu", "screen", "mobile_radio", "video", "camera", "bluetooth"};

    static String nome(String k) {
        switch (k) {
            case "cpu": return "CPU";
            case "screen": return T.s(R.string.screen);
            case "mobile_radio": return T.s(R.string.mobile_network);
            case "video": return T.s(R.string.video);
            case "camera": return T.s(R.string.camera);
            case "bluetooth": return "Bluetooth";
            case "audio": return "Audio";
            case "wifi": return "Wi-Fi";
            case "sensors": return T.s(R.string.sensors);
            case "gnss": return "GPS";
            case "wakelock": return "Wakelock";
            case "phone": return T.s(R.string.phone_calls);
            case "ambient_display": return T.s(R.string.always_on_display);
            case "flashlight": return T.s(R.string.flashlight);
            case "memory": return T.s(R.string.memory);
            case "idle": return T.s(R.string.idle);
            default: return k.replace('_', ' ');
        }
    }

    static int indice(String k) {
        for (int i = 0; i < INCHIOSTRO.length; i++) if (INCHIOSTRO[i].equals(k)) return i;
        return -1;
    }

    static int colore(String k) {
        int i = indice(k);
        return i < 0 ? Stile.altro : Stile.inchiostri[i];
    }

    /** Sei componenti e, in fondo, tutto il resto. */
    static float[] fette(Consumi.Uso u, int ambito) {
        float[] f = new float[INCHIOSTRO.length + 1];
        double resto = u.mah(ambito);
        for (int i = 0; i < INCHIOSTRO.length; i++) { f[i] = (float) u.mah(ambito, INCHIOSTRO[i]); resto -= f[i]; }
        f[INCHIOSTRO.length] = (float) Math.max(0, resto);
        return f;
    }

    static int[] colori() {
        int[] c = new int[INCHIOSTRO.length + 1];
        System.arraycopy(Stile.inchiostri, 0, c, 0, INCHIOSTRO.length);
        c[INCHIOSTRO.length] = Stile.altro;
        return c;
    }

    static String sensore(String numero) {
        switch (numero) {
            case "-10000": return "GPS";
            case "1": return T.s(R.string.accelerometer);
            default: return T.s(R.string.sensor_no) + numero;
        }
    }

    private Comp() { }
}
