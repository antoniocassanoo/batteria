package app.batteria.dettaglio;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Wakelock, sveglie, rete e storia della batteria, da «dumpsys batterystats -c». Java puro. */
final class Registro {
    static final class Voce {
        final String nome; final long ms; final long n;
        Voce(String nome, long ms, long n) { this.nome = nome; this.ms = ms; this.n = n; }
    }

    static final class Uid {
        final int uid;
        long svegliaMs, svegliaSfondoMs, sveglie;
        long mobileRx, mobileTx, wifiRx, wifiTx, radioMs;
        final List<Voce> wakelock = new ArrayList<>(), allarmi = new ArrayList<>(), lavori = new ArrayList<>(),
                sensori = new ArrayList<>(), processi = new ArrayList<>();
        Uid(int uid) { this.uid = uid; }
    }

    static final class Punto {
        long t; int livello, mv, temp, mah; boolean carica;
    }

    static final class Tratto {
        final long da; long a; final String chi;
        Tratto(long da, String chi) { this.da = da; this.chi = chi; }
    }

    long inizio, batteriaMs, batteriaSvegliaMs, spentoMs, spentoSvegliaMs;
    long scaricaMah, scaricaSpentoMah;
    double capacita, calcolato;
    final Map<Integer, Double> mahUid = new HashMap<>();
    final Map<String, Double> mahComponente = new HashMap<>();
    /** Solo nelle versioni vecchie di Android: i componenti dentro a ogni app. */
    final Map<Integer, Map<String, Double>> mahDentro = new HashMap<>();
    final Map<Integer, Uid> uid = new HashMap<>();
    final List<Voce> kernel = new ArrayList<>(), cause = new ArrayList<>();
    final List<Punto> punti = new ArrayList<>();
    final List<Tratto> schermo = new ArrayList<>(), primoPiano = new ArrayList<>();

    static Registro leggi(BufferedReader r) throws IOException {
        Registro g = new Registro();
        Storia st = g.new Storia();
        String l;
        while ((l = r.readLine()) != null) {
            if (l.startsWith("9,h,")) st.riga(l);
            else if (l.startsWith("9,hsp,")) st.nome(l);
            else g.statistica(l);
        }
        st.chiudi();
        for (Uid u : g.uid.values()) {
            perTempo(u.wakelock); perTempo(u.lavori); perTempo(u.sensori); perTempo(u.processi);
            u.allarmi.sort((a, b) -> Long.compare(b.n, a.n));
        }
        perTempo(g.kernel);
        g.cause.sort((a, b) -> Long.compare(b.n, a.n));
        return g;
    }

    private static void perTempo(List<Voce> v) { v.sort((a, b) -> Long.compare(b.ms, a.ms)); }

    private Uid di(int n) {
        Uid u = uid.get(n);
        if (u == null) uid.put(n, u = new Uid(n));
        return u;
    }

    private void statistica(String l) {
        List<String> c = campi(l);
        if (c.size() < 5 || !"l".equals(c.get(2))) return;
        int n;
        try { n = Integer.parseInt(c.get(1)); } catch (NumberFormatException e) { return; }
        switch (c.get(3)) {
            case "bt":
                batteriaMs = num(c, 5); batteriaSvegliaMs = num(c, 6); inizio = num(c, 9);
                spentoMs = num(c, 10); spentoSvegliaMs = num(c, 11);
                break;
            case "dc": scaricaMah = num(c, 8); scaricaSpentoMah = num(c, 9); break;
            case "pws": capacita = Consumi.num(c.get(4)); calcolato = Consumi.num(campo(c, 5)); break;
            case "pwi": {
                double mah = Consumi.num(campo(c, 5));
                if (c.get(4).equals("uid")) mahUid.put(n, mah);
                else if (c.get(4).equals("???") || mah <= 0) break;
                // Le righe del telefono intero vengono prima di quelle delle app e hanno lo stesso numero del kernel, 0.
                else if (n == 0 && mahUid.isEmpty()) mahComponente.merge(componente(c.get(4)), mah, Double::sum);
                else mahDentro.computeIfAbsent(n, z -> new HashMap<>()).merge(componente(c.get(4)), mah, Double::sum);
                break;
            }
            case "kwl": kernel.add(new Voce(c.get(4), num(c, 5), num(c, 6))); break;
            case "wr": cause.add(new Voce(c.get(4), num(c, 5), num(c, 6))); break;
            case "awl": { Uid u = di(n); u.svegliaMs = num(c, 4); u.svegliaSfondoMs = num(c, 5); break; }
            case "wua": { Uid u = di(n); u.allarmi.add(new Voce(c.get(4), 0, num(c, 5))); u.sveglie += num(c, 5); break; }
            case "wl": {
                int p = c.indexOf("p");
                if (p > 4 && num(c, p - 1) > 0) di(n).wakelock.add(new Voce(c.get(4), num(c, p - 1), num(c, p + 1)));
                break;
            }
            case "jb": di(n).lavori.add(new Voce(c.get(4), num(c, 5), num(c, 6))); break;
            case "sr": di(n).sensori.add(new Voce(c.get(4), num(c, 5), num(c, 6))); break;
            case "pr": {
                long ms = num(c, 5) + num(c, 6);
                if (ms > 0) di(n).processi.add(new Voce(c.get(4), ms, num(c, 8)));
                break;
            }
            case "nt": {
                Uid u = di(n);
                u.mobileRx = num(c, 4); u.mobileTx = num(c, 5); u.wifiRx = num(c, 6); u.wifiTx = num(c, 7);
                u.radioMs = num(c, 12) / 1000; // il sistema lo scrive in microsecondi
                break;
            }
            default:
        }
    }

    private static String campo(List<String> c, int i) { return i < c.size() ? c.get(i) : ""; }

    private static String componente(String k) {
        switch (k) {
            case "scrn": return "screen";
            case "cell": return "mobile_radio";
            case "blue": return "bluetooth";
            case "ambi": return "ambient_display";
            default: return k;
        }
    }

    static long num(List<String> c, int i) {
        if (i >= c.size()) return 0;
        try { return Long.parseLong(c.get(i)); } catch (NumberFormatException e) { return (long) Consumi.num(c.get(i)); }
    }

    /** Divide sulle virgole, rispettando le virgolette. */
    static List<String> campi(String l) {
        List<String> out = new ArrayList<>();
        StringBuilder b = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < l.length(); i++) {
            char ch = l.charAt(i);
            if (ch == '\\' && q && i + 1 < l.length()) b.append(l.charAt(++i));
            else if (ch == '"') q = !q;
            else if (ch == ',' && !q) { out.add(b.toString()); b.setLength(0); }
            else b.append(ch);
        }
        out.add(b.toString());
        return out;
    }

    /** La storia: ogni riga porta i millisecondi passati dalla precedente e solo quello che è cambiato. */
    private final class Storia {
        final Map<String, String> nomi = new HashMap<>();
        long t;
        boolean ancorata;
        int livello = -1, mv, temp, mah;
        boolean carica;
        Tratto acceso, top;

        void nome(String l) {
            List<String> c = campi(l);
            if (c.size() >= 5) nomi.put(c.get(2), c.get(4));
        }

        void riga(String l) {
            int i = 4, n = l.length();
            long d = 0;
            while (i < n && l.charAt(i) >= '0' && l.charAt(i) <= '9') d = d * 10 + l.charAt(i++) - '0';
            t += d;
            if (i < n && l.charAt(i) == ':') {
                int k = l.indexOf("TIME:", i);
                if (k > 0) ancora(l, k + 5);
                if (l.startsWith("SHUTDOWN", i + 1) || l.startsWith("START", i + 1)) spegni();
                return;
            }
            boolean nuovo = false;
            while (i < n) {
                i++; // virgola
                int f = i;
                boolean q = false;
                while (f < n && (q || l.charAt(f) != ',')) { if (l.charAt(f) == '"') q = !q; f++; }
                int len = f - i;
                if (len >= 2) {
                    char a = l.charAt(i), b = l.charAt(i + 1);
                    if (a == 'B' && len > 3) nuovo |= batteria(l, i, f);
                    else if (b == 'S' && len == 2) schermo(a == '+');
                    else if (b == 'E' && len > 5 && l.startsWith("Etp=", i + 1)) primoPiano(a == '+', l.substring(i + 5, f));
                }
                i = f;
            }
            if (nuovo && livello >= 0) {
                Punto p = new Punto();
                p.t = t; p.livello = livello; p.mv = mv; p.temp = temp; p.mah = mah; p.carica = carica;
                punti.add(p);
            }
        }

        private boolean batteria(String l, int i, int f) {
            int u = l.indexOf('=', i);
            if (u < 0 || u >= f) return false;
            String k = l.substring(i, u), v = l.substring(u + 1, f);
            try {
                switch (k) {
                    case "Bl": livello = Integer.parseInt(v); return true;
                    case "Bv": mv = Integer.parseInt(v); return true;
                    case "Bt": temp = Integer.parseInt(v); return true;
                    case "Bcc": mah = Integer.parseInt(v); return true;
                    case "Bs": carica = v.equals("c") || v.equals("f"); return true;
                    default: return false;
                }
            } catch (NumberFormatException e) { return false; }
        }

        private void ancora(String l, int da) {
            int f = da;
            while (f < l.length() && Character.isDigit(l.charAt(f))) f++;
            if (f == da) return;
            long ora = Long.parseLong(l.substring(da, f));
            if (!ancorata) {
                long s = ora - t;
                for (Punto p : punti) p.t += s;
                sposta(schermo, s); sposta(primoPiano, s);
                acceso = sposta(acceso, s); top = sposta(top, s);
                ancorata = true;
            }
            t = ora;
        }

        private Tratto sposta(Tratto x, long s) { return x == null ? null : new Tratto(x.da + s, x.chi); }

        private void sposta(List<Tratto> v, long s) {
            for (int i = 0; i < v.size(); i++) { Tratto x = v.get(i), y = sposta(x, s); y.a = x.a + s; v.set(i, y); }
        }

        private void schermo(boolean on) {
            if (on && acceso == null) acceso = new Tratto(t, null);
            else if (!on && acceso != null) { acceso.a = t; if (t > acceso.da) schermo.add(acceso); acceso = null; }
        }

        private void primoPiano(boolean on, String k) {
            String chi = nomi.get(k);
            if (on) {
                if (top != null && t > top.da) { top.a = t; primoPiano.add(top); }
                top = chi == null ? null : new Tratto(t, chi);
            } else if (top != null && top.chi.equals(chi)) {
                top.a = t; if (t > top.da) primoPiano.add(top); top = null;
            }
        }

        private void spegni() { schermo(false); if (top != null) primoPiano(false, chiave(top.chi)); }

        private String chiave(String chi) {
            for (Map.Entry<String, String> e : nomi.entrySet()) if (e.getValue().equals(chi)) return e.getKey();
            return "";
        }

        void chiudi() { spegni(); }
    }
}
