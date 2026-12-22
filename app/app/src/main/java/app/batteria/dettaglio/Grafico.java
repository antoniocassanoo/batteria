package app.batteria.dettaglio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.text.TextPaint;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/** Tre tracciati sullo stesso tempo: carica, corrente media, temperatura; in fondo schermo acceso e carica. */
final class Grafico extends View {
    interface Lettura { void letto(String quando, String valori); }

    private List<Registro.Punto> punti = new ArrayList<>();
    private List<Registro.Tratto> schermo = new ArrayList<>(), app = new ArrayList<>();
    private long da, a;
    private float tocco = -1;
    private Lettura lettura;
    /** Corrente media per intervallo: mA, positiva in scarica, negativa in carica, NaN se manca. */
    private float[] medie = new float[0];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path via = new Path();
    /** I tratti verticali in cui passa la linea sotto il dito: solo dentro ai tracciati. */
    private final List<float[]> mirini = new ArrayList<>();

    Grafico(Context c, Lettura l) { super(c); lettura = l; }

    void dati(List<Registro.Punto> punti, List<Registro.Tratto> schermo, List<Registro.Tratto> app, long da, long a) {
        this.punti = punti; this.schermo = schermo; this.app = app; this.da = da; this.a = a;
        int n = 48;
        medie = new float[n];
        for (int i = 0; i < n; i++) {
            long t0 = da + (a - da) * i / n, t1 = da + (a - da) * (i + 1) / n;
            medie[i] = media(t0, t1);
        }
        tocco = -1;
        invalidate();
        racconta();
    }

    private float media(long t0, long t1) {
        Registro.Punto x = primaDi(t0), y = primaDi(t1);
        if (x == null) x = dopo(t0);
        if (x == null || y == null || y.t <= x.t) return Float.NaN;
        double m0 = mah(t0), m1 = mah(t1);
        if (Double.isNaN(m0) || Double.isNaN(m1)) return Float.NaN;
        long ini = Math.max(t0, punti.get(0).t), fine = Math.min(t1, punti.get(punti.size() - 1).t);
        if (fine - ini < 60000) return Float.NaN;
        return (float) ((m0 - m1) * 3600000.0 / (fine - ini));
    }

    private int indice(long t) {
        int lo = 0, hi = punti.size() - 1, r = -1;
        while (lo <= hi) { int m = (lo + hi) >>> 1; if (punti.get(m).t <= t) { r = m; lo = m + 1; } else hi = m - 1; }
        return r;
    }

    private Registro.Punto primaDi(long t) { int i = indice(t); return i < 0 ? null : punti.get(i); }
    private Registro.Punto dopo(long t) { int i = indice(t) + 1; return i < punti.size() ? punti.get(i) : null; }

    private double mah(long t) {
        if (punti.isEmpty()) return Double.NaN;
        Registro.Punto x = primaDi(t), y = dopo(t);
        if (x == null) return y == null ? Double.NaN : y.mah;
        if (y == null || y.t == x.t) return x.mah;
        return x.mah + (y.mah - x.mah) * (double) (t - x.t) / (y.t - x.t);
    }

    private float x(long t) { return sx() + (dx() - sx()) * (t - da) / (float) Math.max(1, a - da); }
    private float sx() { return 32 * Stile.dp; }
    private float dx() { return getWidth() - 74 * Stile.dp; }

    @Override protected void onDraw(Canvas c) {
        if (punti.isEmpty() || a <= da) return;
        float dp = Stile.dp, testa = 34 * Stile.sp, piede = 14 * dp, aria = 10 * dp, fasce = 40 * dp, ore = 26 * Stile.sp;
        float utile = getHeight() - 8 * dp - 3 * testa - 2 * piede - 2 * aria - fasce - ore;
        mirini.clear();
        float h1 = utile * 0.42f, h2 = utile * 0.36f, h3 = utile * 0.22f, y = 0;

        carta(c, y, y + testa + h1 + piede);
        y += testa; pannello(c, y, h1, T.s(R.string.charge), new String[]{"100%", "50%", "0%"});
        curva(c, y, h1, 0, 100, 0);
        y += h1 + piede + aria;

        // La ricarica vale molte volte la scarica e la schiaccerebbe: è una fascia, e il suo valore si legge toccando.
        float max = 0;
        for (float v : medie) if (!Float.isNaN(v)) max = Math.max(max, v);
        float su = tondo(max), passo = (dx() - sx()) / medie.length;
        carta(c, y, y + testa + h2 + piede);
        y += testa;
        p.setStyle(Paint.Style.FILL);
        for (int i = 0; i < medie.length; i++) {
            if (Float.isNaN(medie[i]) || medie[i] >= 0) continue;
            p.setColor(Stile.inchiostri[2] & 0x00FFFFFF | 0x38000000);
            c.drawRect(sx() + i * passo, y, sx() + (i + 1) * passo, y + h2, p);
        }
        pannello(c, y, h2, T.s(R.string.average_current_while_discharging), new String[]{F.num(su, 0), F.num(su / 2, 0), "0"});
        p.setStyle(Paint.Style.FILL); p.setColor(Stile.inchiostri[1]);
        for (int i = 0; i < medie.length; i++) {
            if (Float.isNaN(medie[i]) || medie[i] <= 0) continue;
            c.drawRoundRect(sx() + i * passo + 0.75f * dp, y + h2 - h2 * medie[i] / su, sx() + (i + 1) * passo - 0.75f * dp, y + h2, 1.5f * dp, 1.5f * dp, p);
        }
        y += h2 + piede + aria;

        int tmin = 1000, tmax = -1000;
        for (Registro.Punto q : punti) if (q.t >= da) { tmin = Math.min(tmin, q.temp); tmax = Math.max(tmax, q.temp); }
        if (tmin > tmax) tmin = tmax = punti.get(punti.size() - 1).temp;
        float b0 = (float) Math.floor(tmin / 50.0) * 5, b1 = (float) Math.ceil((tmax + 1) / 50.0) * 5;
        carta(c, y, y + testa + h3 + fasce + ore);
        y += testa; pannello(c, y, h3, T.s(R.string.temperature), new String[]{F.num(b1, 0) + " °C", F.num(b0, 0)});
        curva(c, y, h3, b0 * 10, b1 * 10, 1);
        y += h3;

        fascia(c, y + 12 * dp, T.s(R.string.screen), schermo, Stile.accento);
        List<Registro.Tratto> car = new ArrayList<>();
        Registro.Tratto k = null;
        for (Registro.Punto q : punti) {
            if (q.carica && k == null) k = new Registro.Tratto(q.t, null);
            else if (!q.carica && k != null) { k.a = q.t; car.add(k); k = null; }
        }
        if (k != null) { k.a = a; car.add(k); }
        fascia(c, y + 28 * dp, T.s(R.string.charging_2), car, Stile.inchiostri[2]);
        tempo(c, 0, 0, y + fasce + 15 * Stile.sp);

        if (tocco >= 0) { p.setColor(Stile.testo); p.setStrokeWidth(1.5f * dp); for (float[] r : mirini) c.drawLine(tocco, r[0], tocco, r[1], p); }
    }

    private void carta(Canvas c, float su, float giu) {
        p.setStyle(Paint.Style.FILL); p.setColor(Stile.carta);
        c.drawRoundRect(16 * Stile.dp, su, getWidth() - 16 * Stile.dp, giu, 14 * Stile.dp, 14 * Stile.dp, p);
    }

    private void pannello(Canvas c, float y, float h, String nome, String[] tacche) {
        c.drawText(nome, sx(), y - 12 * Stile.sp, Stile.penna(Stile.forte, 14, Stile.testo));
        TextPaint t = Stile.penna(Stile.corpo, 11, Stile.testo2);
        p.setStyle(Paint.Style.STROKE);
        tempo(c, y, y + h, 0);
        mirini.add(new float[]{y, y + h});
        int n = tacche.length - 1;
        for (int i = 0; i <= n; i++) {
            float yy = y + h * i / n;
            p.setColor(Stile.filo); p.setStrokeWidth(1);
            c.drawLine(sx(), yy, dx(), yy, p);
            c.drawText(tacche[i], dx() + 7 * Stile.dp, yy + 4 * Stile.sp, t);
        }
    }

    private void curva(Canvas c, float y, float h, float min, float max, int quale) {
        via.rewind();
        boolean primo = true;
        float ultimaY = 0;
        c.save(); c.clipRect(sx(), y - 3 * Stile.dp, dx(), y + h + 3 * Stile.dp);
        int i0 = Math.max(0, indice(da));
        for (int i = i0; i < punti.size(); i++) {
            Registro.Punto q = punti.get(i);
            float v = quale == 0 ? q.livello : q.temp, xx = x(q.t), yy = y + h - h * (v - min) / (max - min);
            if (primo) via.moveTo(xx, yy); else { via.lineTo(xx, ultimaY); via.lineTo(xx, yy); }
            primo = false; ultimaY = yy;
        }
        if (!primo) via.lineTo(x(Math.min(a, System.currentTimeMillis())), ultimaY);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * Stile.dp); p.setStrokeJoin(Paint.Join.ROUND);
        p.setColor(quale == 0 ? Stile.inchiostri[0] : Stile.inchiostri[4]);
        c.drawPath(via, p);
        c.restore();
    }

    private void fascia(Canvas c, float y, String nome, List<Registro.Tratto> v, int colore) {
        TextPaint t = Stile.penna(Stile.corpo, 11, Stile.testo2);
        float x0 = sx(), h = 8 * Stile.dp, max = getWidth() - 20 * Stile.dp - dx() - 7 * Stile.dp, w = t.measureText(nome);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Stile.traccia); c.drawRoundRect(x0, y, dx(), y + h, 2 * Stile.dp, 2 * Stile.dp, p);
        p.setColor(colore);
        for (Registro.Tratto k : v) if (k.a > da && k.da < a) c.drawRect(Math.max(x0, x(k.da)), y, Math.min(dx(), Math.max(x(k.a), x(k.da) + 1)), y + h, p);
        if (w > max) t.setTextScaleX(max / w);
        c.drawText(nome, dx() + 7 * Stile.dp, y + 8 * Stile.dp, t);
    }

    /** Le ore: solo filetti se scritte = 0, solo etichette all'altezza «scritte» altrimenti. */
    private void tempo(Canvas c, float su, float giu, float scritte) {
        long arco = a - da, h = 3600000L, passo = arco <= 7 * h ? h : arco <= 25 * h ? 4 * h : arco <= 80 * h ? 12 * h : 24 * h;
        Calendar k = Calendar.getInstance();
        k.setTimeInMillis(da); k.set(Calendar.MINUTE, 0); k.set(Calendar.SECOND, 0); k.set(Calendar.MILLISECOND, 0); k.set(Calendar.HOUR_OF_DAY, 0);
        TextPaint t = Stile.penna(Stile.corpo, 11, Stile.testo2);
        t.setTextAlign(Paint.Align.CENTER);
        for (; k.getTimeInMillis() < a; k.add(Calendar.HOUR_OF_DAY, (int) (passo / h))) {
            if (k.getTimeInMillis() < da) continue;
            float xx = x(k.getTimeInMillis());
            boolean mezzanotte = k.get(Calendar.HOUR_OF_DAY) == 0;
            if (scritte == 0) { p.setColor(Stile.filo); p.setStrokeWidth(mezzanotte ? 1.5f * Stile.dp : 1); c.drawLine(xx, su, xx, giu, p); continue; }
            String s = mezzanotte ? F.giorno(k.getTimeInMillis()) : F.ora(k.getTimeInMillis());
            float w = t.measureText(s) / 2;
            if (xx - w > 20 * Stile.dp && xx + w < getWidth() - 20 * Stile.dp) c.drawText(s, xx, scritte, t);
        }
    }

    private static float tondo(float v) {
        float[] s = {100, 200, 300, 500, 800, 1000, 1500, 2000, 3000, 5000, 8000, 10000, 15000, 20000};
        for (float x : s) if (v <= x) return x;
        return 30000;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (punti.isEmpty()) return false;
        if (e.getAction() == MotionEvent.ACTION_DOWN) getParent().requestDisallowInterceptTouchEvent(true);
        if (e.getAction() == MotionEvent.ACTION_DOWN || e.getAction() == MotionEvent.ACTION_MOVE) {
            tocco = Math.max(sx(), Math.min(dx(), e.getX()));
            racconta(); invalidate();
        } else if (e.getAction() == MotionEvent.ACTION_UP) performClick();
        return true;
    }

    @Override public boolean performClick() { return super.performClick(); }

    private void racconta() {
        if (punti.isEmpty()) { lettura.letto("", ""); return; }
        if (tocco < 0) { lettura.letto(T.s(R.string.touch_the_chart), T.s(R.string.to_read_the_values_at_a_given_moment)); return; }
        long t = da + (long) ((a - da) * (tocco - sx()) / (dx() - sx()));
        Registro.Punto q = primaDi(t);
        if (q == null) { lettura.letto(F.quando(t), T.s(R.string.no_data)); return; }
        int i = Math.min(medie.length - 1, (int) ((t - da) * medie.length / (a - da)));
        StringBuilder b = new StringBuilder();
        b.append(q.livello).append("%, ").append(F.num(mah(t), 0)).append(" mAh, ");
        if (!Float.isNaN(medie[i])) b.append(F.num(Math.abs(medie[i]), 0)).append(medie[i] < 0 ? T.s(R.string.ma_charging) : " mA, ");
        b.append(F.num(q.temp / 10.0, 1)).append(" °C, ").append(F.num(q.mv / 1000.0, 2)).append(" V\n");
        if (dentro(schermo, t) != null) {
            Registro.Tratto x = dentro(app, t);
            b.append(T.s(R.string.screen_on)).append(x == null ? "" : T.s(R.string.on_app) + Nomi.pacchetto(getContext(), x.chi));
        } else b.append(schermo.isEmpty() ? "" : T.s(R.string.screen_off));
        lettura.letto(F.quando(t), b.toString());
    }

    private static Registro.Tratto dentro(List<Registro.Tratto> v, long t) {
        for (Registro.Tratto x : v) if (x.da <= t && x.a >= t) return x;
        return null;
    }
}
