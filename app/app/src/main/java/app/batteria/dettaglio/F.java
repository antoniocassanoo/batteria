package app.batteria.dettaglio;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Numeri, tempi e date scritti come li scrive la lingua del telefono. */
final class F {
    private static Locale lingua() { return T.r.getConfiguration().getLocales().get(0); }

    static String mah(double v) {
        if (v <= 0) return "0";
        if (v < 0.1) return "<" + num(0.1, 1);
        return String.format(lingua(), v < 100 ? "%.1f" : "%,.0f", v);
    }

    static String num(double v, int dec) { return String.format(lingua(), "%,." + dec + "f", v); }

    /** Con spazi che non si spezzano a fine riga. */
    static String durata(long ms) { return intera(ms).replace(' ', '\u00a0'); }

    private static String intera(long ms) {
        long s = ms / 1000;
        if (s < 1) return ms > 0 ? "<1 s" : "0 s";
        if (s < 60) return s + " s";
        long m = s / 60;
        if (m < 60) return m < 10 && s % 60 > 0 ? m + T.s(R.string.min) + s % 60 + " s" : m + T.s(R.string.min_2);
        long h = m / 60;
        if (h < 48) return h + " h" + (m % 60 > 0 ? " " + m % 60 + T.s(R.string.min_2) : "");
        return h / 24 + T.s(R.string.days) + (h % 24 > 0 ? " " + h % 24 + " h" : "");
    }

    static String dati(long b) {
        if (b < 1024) return b + " B";
        if (b < 1 << 20) return num(b / 1024.0, 0) + " kB";
        if (b < 1 << 30) return num(b / 1048576.0, b < 10 << 20 ? 1 : 0) + " MB";
        return num(b / 1073741824.0, 2) + " GB";
    }

    /** « e un altro», « e altri 5»; niente se non ce ne sono. */
    static String altri(int n) { return n <= 0 ? "" : n == 1 ? T.s(R.string.and_one_more) : String.format(T.s(R.string.and_others), n); }

    static String volte(long n) { return n == 1 ? T.s(R.string.once) : num(n, 0) + T.s(R.string.col_times); }

    static String quando(long t) { return new SimpleDateFormat("EEE d MMM, HH:mm", lingua()).format(new Date(t)); }

    static String ora(long t) { return new SimpleDateFormat("HH:mm", lingua()).format(new Date(t)); }

    static String giorno(long t) { return new SimpleDateFormat("EEE d", lingua()).format(new Date(t)); }

    private F() { }
}
