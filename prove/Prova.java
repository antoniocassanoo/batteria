package app.batteria.dettaglio;
import java.io.*; import java.util.*;
/** Prova dei parser sul PC con i campioni veri: java prove/… (vedi CLAUDE.md). */
public class Prova {
    public static void main(String[] a) throws Exception {
        Consumi c = Consumi.leggi(new BufferedReader(new FileReader(a[0])));
        System.out.printf("capacita %.0f calcolato %.0f app %d%n", c.capacita, c.calcolato, c.app.size());
        double s = 0, peggio = 0; for (Consumi.Uso u : c.app) { s += u.totale; double v = 0; for (Consumi.Voce x : u.voci[0].values()) v += x.mah; peggio = Math.max(peggio, Math.abs(v - u.totale) / Math.max(1, u.totale)); }
        System.out.printf("somma app %.1f, scarto max voci/totale %.3f%n", s, peggio);
        for (int k = 0; k < 3; k++) { double t = 0; for (Consumi.Voce v : c.telefono.voci[k].values()) t += v.mah; System.out.printf("telefono ambito %d: %.1f %s%n", k, t, c.telefono.voci[k].keySet()); }
        for (Consumi.Uso u : c.app.subList(0, 5)) System.out.printf("%d tot %.1f acceso %.1f spento %.1f stati %s %s%n", u.uid, u.totale, u.mah(1), u.mah(2), Arrays.toString(u.statoMah), Arrays.toString(u.statoMs));
        long t0 = System.nanoTime(); Registro g = Registro.leggi(new BufferedReader(new FileReader(a[1])));
        System.out.println("registro ms " + (System.nanoTime() - t0) / 1000000 + " inizio " + new Date(g.inizio));
        System.out.printf("batteria %.2f h, spento %.2f h di cui sveglio %.2f h, scarica %d/%d%n", g.batteriaMs / 36e5, g.spentoMs / 36e5, g.spentoSvegliaMs / 36e5, g.scaricaMah, g.scaricaSpentoMah);
        System.out.println("punti " + g.punti.size() + " " + new Date(g.punti.get(0).t) + " -> " + new Date(g.punti.get(g.punti.size() - 1).t));
        long back = 0; for (int i = 1; i < g.punti.size(); i++) if (g.punti.get(i).t < g.punti.get(i - 1).t) back++;
        Registro.Punto u = g.punti.get(g.punti.size() - 1); System.out.println("indietro " + back + " ultimo " + u.livello + "% " + u.mv + " mV " + u.temp + " " + u.mah + " mAh carica " + u.carica);
        long on = 0; for (Registro.Tratto x : g.schermo) if (x.da >= g.inizio) on += x.a - x.da; System.out.printf("schermo dal reset %.2f h (sistema %.2f) tratti %d, primo piano %d%n", on / 36e5, (g.batteriaMs - g.spentoMs) / 36e5, g.schermo.size(), g.primoPiano.size());
        Map<String, Long> tp = new HashMap<>(); for (Registro.Tratto x : g.primoPiano) tp.merge(x.chi, x.a - x.da, Long::sum);
        tp.entrySet().stream().sorted((x, y) -> Long.compare(y.getValue(), x.getValue())).limit(5).forEach(e -> System.out.println("  " + e.getKey() + " " + e.getValue() / 60000 + " min"));
        List<Registro.Uid> l = new ArrayList<>(g.uid.values()); l.sort((x, y) -> Long.compare(y.svegliaMs, x.svegliaMs));
        for (Registro.Uid x : l.subList(0, 5)) System.out.printf("%d sveglia %d min, sveglie %d, radio %d s, primo wl %s%n", x.uid, x.svegliaMs / 60000, x.sveglie, x.radioMs / 1000, x.wakelock.isEmpty() ? "-" : x.wakelock.get(0).nome + " " + x.wakelock.get(0).ms / 1000 + "s");
        for (int i = 0; i < 5; i++) System.out.println("kernel " + g.kernel.get(i).nome + " " + g.kernel.get(i).ms / 60000 + " min  |  causa " + g.cause.get(i).nome + " x" + g.cause.get(i).n);
    }
}
