package app.batteria.dettaglio;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** I mAh per app e per componente, letti da «dumpsys batterystats --usage». Java puro: si prova anche sul PC. */
final class Consumi {
    static final int TUTTO = 0, ACCESO = 1, SPENTO = 2;
    static final String[] STATI = {"fg", "fgs", "bg", "cached"};

    static final class Voce {
        double mah;
        long ms;
        /** Solo per il telefono intero: la parte che il sistema attribuisce alle app. */
        double app;
        final double[] stato = new double[4];
    }

    static final class Uso {
        int uid;
        double totale;
        final double[] statoMah = new double[4];
        final long[] statoMs = new long[4];
        @SuppressWarnings("unchecked")
        final Map<String, Voce>[] voci = new Map[]{new LinkedHashMap<>(), new LinkedHashMap<>(), new LinkedHashMap<>()};

        double mah(int ambito) {
            if (ambito == TUTTO) return totale;
            double s = 0;
            for (Voce v : voci[ambito].values()) s += v.mah;
            return s;
        }

        double mah(int ambito, String componente) {
            Voce v = voci[ambito].get(componente);
            return v == null ? 0 : v.mah;
        }
    }

    double capacita, calcolato;
    /** true = divisi dall'app in base all'uso dello schermo, non misurati dal sistema. */
    boolean stima;
    final Uso telefono = new Uso();
    final List<Uso> app = new ArrayList<>();

    private static final Pattern CAPO = Pattern.compile("Capacity: ([\\d.,E+-]+), Computed drain: ([\\d.,E+-]+)");
    private static final Pattern GLOBALE = Pattern.compile("^([A-Za-z_][\\w ]*): ([\\d.E+-]+)(?: \\[[^\\]]*\\])?(?: apps: ([\\d.E+-]+))?(?: duration: (.+))?$");
    private static final Pattern UID = Pattern.compile("^UID ([^:]+): ([\\d.E+-]+)(.*)$");
    private static final Pattern STATO = Pattern.compile("(fgs|fg|bg|cached): ([\\d.E+-]+)(?: \\(([^)]*)\\))?");
    private static final Pattern VOCE = Pattern.compile("([A-Za-z_][\\w.]*)(?::(fgs|fg|bg|cached))?=([\\d.E+-]+)(?: \\(([^)]*)\\))?");
    private static final Pattern TEMPO = Pattern.compile("(\\d+)(ms|d|h|m|s)");

    /** C'è la divisione tra schermo acceso e spento: Android la dà solo nelle versioni recenti. */
    boolean divisa() { return !telefono.voci[ACCESO].isEmpty(); }

    /** C'è la divisione per componente dentro a ogni app. */
    boolean perComponente() {
        for (Uso u : app) if (!u.voci[TUTTO].isEmpty()) return true;
        return false;
    }

    /** Le versioni di Android senza «--usage» danno comunque i totali nel formato a virgole. */
    static Consumi daRegistro(Registro g) {
        Consumi c = new Consumi();
        c.capacita = g.capacita; c.calcolato = c.telefono.totale = g.calcolato;
        for (Map.Entry<String, Double> e : g.mahComponente.entrySet()) {
            Voce v = new Voce();
            v.mah = v.app = e.getValue();
            if (v.mah > 0) c.telefono.voci[TUTTO].put(e.getKey(), v);
        }
        for (Map.Entry<Integer, Double> e : g.mahUid.entrySet()) {
            Uso u = new Uso();
            u.uid = e.getKey(); u.totale = e.getValue();
            Map<String, Double> d = g.mahDentro.get(u.uid);
            if (d != null) for (Map.Entry<String, Double> k : d.entrySet()) {
                Voce v = new Voce();
                v.mah = k.getValue();
                u.voci[TUTTO].put(k.getKey(), v);
                if (!g.mahComponente.isEmpty()) continue;
                Voce t = c.telefono.voci[TUTTO].computeIfAbsent(k.getKey(), z -> new Voce());
                t.mah += v.mah; t.app += v.mah;
            }
            if (u.totale > 0) c.app.add(u);
        }
        c.app.sort((a, b) -> Double.compare(b.totale, a.totale));
        return c;
    }

    static Consumi leggi(BufferedReader r) throws IOException {
        Consumi c = new Consumi();
        Uso uso = null;
        int ambito = TUTTO;
        boolean globale = false;
        String l;
        while ((l = r.readLine()) != null) {
            String s = l.trim();
            if (s.isEmpty()) continue;
            if (s.startsWith("Capacity:")) {
                Matcher m = CAPO.matcher(s);
                if (m.find()) { c.capacita = num(m.group(1)); c.calcolato = num(m.group(2)); }
            } else if (s.equals("Global")) {
                globale = true; ambito = TUTTO;
            } else if (s.startsWith("UID ")) {
                globale = false; uso = null; ambito = TUTTO;
                Matcher m = UID.matcher(s);
                if (!m.find()) continue;
                Integer uid = uid(m.group(1).trim());
                if (uid == null) continue;
                uso = new Uso();
                uso.uid = uid;
                uso.totale = num(m.group(2));
                Matcher t = STATO.matcher(m.group(3));
                while (t.find()) {
                    int i = stato(t.group(1));
                    uso.statoMah[i] = num(t.group(2));
                    uso.statoMs[i] = durata(t.group(3));
                }
                voci(uso, TUTTO, m.group(3));
                c.app.add(uso);
            } else if (s.startsWith("(")) {
                int f = s.indexOf(')');
                if (f < 0) continue;
                ambito = ambito(s.substring(1, f));
                if (!globale && uso != null) voci(uso, ambito, s.substring(f + 1));
            } else if (globale) {
                Matcher m = GLOBALE.matcher(s);
                if (ambito >= 0 && m.find()) {
                    Voce v = new Voce();
                    v.mah = num(m.group(2));
                    v.app = m.group(3) == null ? 0 : num(m.group(3));
                    v.ms = durata(m.group(4));
                    c.telefono.voci[ambito].put(m.group(1), v);
                }
            } else if (uso != null) {
                voci(uso, ambito, s);
            }
        }
        c.telefono.totale = c.calcolato;
        c.app.sort((a, b) -> Double.compare(b.totale, a.totale));
        return c;
    }

    private static void voci(Uso uso, int ambito, String s) {
        if (ambito < 0) return;
        Matcher m = VOCE.matcher(s);
        while (m.find()) {
            Voce v = uso.voci[ambito].get(m.group(1));
            if (v == null) uso.voci[ambito].put(m.group(1), v = new Voce());
            if (m.group(2) == null) { v.mah = num(m.group(3)); v.ms = durata(m.group(4)); }
            else v.stato[stato(m.group(2))] = num(m.group(3));
        }
    }

    /** -1 = in carica: resta solo dentro al totale. */
    private static int ambito(String s) {
        if (s.startsWith("not on battery")) return -1;
        if (s.contains("screen on")) return ACCESO;
        if (s.contains("screen off")) return SPENTO;
        return -1;
    }

    private static int stato(String s) {
        for (int i = 0; i < STATI.length; i++) if (STATI[i].equals(s)) return i;
        return 2;
    }

    static double num(String s) {
        try { return Double.parseDouble(s.replace(",", "")); } catch (RuntimeException e) { return 0; }
    }

    static long durata(String s) {
        if (s == null) return 0;
        long t = 0;
        Matcher m = TEMPO.matcher(s);
        while (m.find()) {
            long n = Long.parseLong(m.group(1));
            switch (m.group(2)) {
                case "d": t += n * 86400000L; break;
                case "h": t += n * 3600000L; break;
                case "m": t += n * 60000L; break;
                case "s": t += n * 1000L; break;
                default: t += n;
            }
        }
        return t;
    }

    private static final Pattern UTENTE = Pattern.compile("u(\\d+)(a|i|ai|s)(\\d+)");

    /** «u0a357» → 10357, «1000» → 1000, «u0i12» → 99012. */
    static Integer uid(String s) {
        try { return Integer.parseInt(s); } catch (NumberFormatException ignored) { }
        Matcher m = UTENTE.matcher(s);
        if (!m.matches()) return null;
        int base = Integer.parseInt(m.group(1)) * 100000, n = Integer.parseInt(m.group(3));
        switch (m.group(2)) {
            case "a": return base + 10000 + n;
            case "i": return base + 99000 + n;
            case "ai": return base + 90000 + n;
            default: return base + n;
        }
    }
}
