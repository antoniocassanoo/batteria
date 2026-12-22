package app.batteria.dettaglio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.text.TextPaint;
import android.view.View;
import java.util.ArrayDeque;

/** La corrente dal vivo: il numero grande e gli ultimi due minuti, con il presente a destra. */
final class Vivo extends View {
    private static final int[] SCALE = {200, 500, 1000, 2000, 5000, 10000, 20000};
    private static final int SECONDI = 120;
    /** Dalla lettura più recente alla più vecchia; -1 segna un'interruzione. Resta finché l'app è in memoria. */
    private static final ArrayDeque<Float> traccia = new ArrayDeque<>();

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linea = new Path(), area = new Path();
    private Istante ora;

    Vivo(Context c) { super(c); }

    void segna(Istante x) {
        ora = x;
        traccia.addFirst((float) x.ma);
        while (traccia.size() > SECONDI + 1) traccia.removeLast();
        setContentDescription(T.s(R.string.current) + Math.round(x.ma) + T.s(R.string.milliamps) + (x.carica ? T.s(R.string.charging) : T.s(R.string.discharging)));
        invalidate();
    }

    /** La lettura si è fermata: la traccia vecchia non è più continua con quella nuova. */
    static void taglia() { if (!traccia.isEmpty() && traccia.peekFirst() >= 0) traccia.addFirst(-1f); }
    static void svuota() { traccia.clear(); }

    static double media(int secondi) {
        double s = 0; int n = 0;
        for (float v : traccia) { if (v < 0 || n >= secondi) break; s += v; n++; }
        return n == 0 ? 0 : s / n;
    }

    static int secondi() { int n = 0; for (float v : traccia) { if (v < 0) break; n++; } return n; }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), dp = Stile.dp, m = 16 * dp;
        p.setShader(null); p.setStyle(Paint.Style.FILL); p.setColor(Stile.carta);
        c.drawRoundRect(0, 0, w, h, 14 * dp, 14 * dp, p);
        TextPaint g = Stile.penna(Stile.corpo, 15, Stile.testo2);
        float y = 14 * dp + 14 * Stile.sp;
        c.drawText(ora == null ? T.s(R.string.current_2) : ora.carica ? T.s(R.string.charging_2) : T.s(R.string.discharging_2), m, y, g);
        TextPaint grande = Stile.penna(Stile.titolo, 60, Stile.testo);
        String n = ora == null || !ora.haCorrente ? "–" : F.num(ora.ma, 0);
        y += 58 * Stile.sp;
        c.drawText(n, m - 2 * dp, y, grande);
        c.drawText("mA", m + grande.measureText(n) + 6 * dp, y, Stile.penna(Stile.medio, 22, Stile.testo2));
        y += 24 * Stile.sp;
        if (ora != null && !ora.haCorrente) c.drawText(T.s(R.string.this_phone_does_not_report_current), m, y, g);
        else if (secondi() >= 10) c.drawText(T.s(R.string.average_over) + Math.min(60, secondi()) + T.s(R.string.seconds) + F.num(media(60), 0) + " mA", m, y, g);

        float su = y + 22 * dp, giu = h - 30 * dp, sx = m, dx = w - 52 * dp;
        if (giu - su < 40 * dp) return;
        float max = 0;
        for (float v : traccia) max = Math.max(max, v);
        int scala = SCALE[SCALE.length - 1];
        for (int s : SCALE) if (max <= s * 0.96f) { scala = s; break; }
        TextPaint t = Stile.penna(Stile.corpo, 12, Stile.testo2);
        for (int i = 0; i <= 4; i++) {
            float yy = su + (giu - su) * i / 4;
            p.setColor(Stile.filo); p.setStrokeWidth(1);
            c.drawLine(sx, yy, dx, yy, p);
            if (i % 2 == 0) c.drawText(F.num(scala * (4 - i) / 4.0, 0), dx + 8 * dp, yy + 4 * Stile.sp, t);
        }
        c.drawText(T.s(R.string.n_2_minutes_ago), sx, giu + 18 * Stile.sp, t);
        c.drawText(T.s(R.string.now_2), dx - t.measureText(T.s(R.string.now_2)), giu + 18 * Stile.sp, t);
        if (ora == null || !ora.haCorrente) return;

        int col = ora.carica ? Stile.inchiostri[2] : Stile.accento;
        linea.rewind(); area.rewind();
        float passo = (dx - sx) / SECONDI, ultimo = dx;
        int i = 0; boolean primo = true;
        for (float v : traccia) {
            float x = dx - i * passo;
            if (v < 0) {
                if (!primo) { area.lineTo(ultimo, giu); area.close(); }
                primo = true;
            } else {
                float yy = giu - (giu - su) * Math.min(1, v / scala);
                if (primo) { linea.moveTo(x, yy); area.moveTo(x, giu); area.lineTo(x, yy); } else { linea.lineTo(x, yy); area.lineTo(x, yy); }
                primo = false; ultimo = x;
            }
            i++;
        }
        if (!primo) { area.lineTo(ultimo, giu); area.close(); }
        p.setStyle(Paint.Style.FILL); p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, su, 0, giu, col & 0x00FFFFFF | 0x40000000, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.save(); c.clipRect(sx, su - 8 * dp, dx + 1, giu + 2 * dp);
        c.drawPath(area, p);
        p.setShader(null); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.2f * dp); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND); p.setColor(col);
        c.drawPath(linea, p);
        c.restore();
        float py = giu - (giu - su) * Math.min(1, (float) ora.ma / scala);
        p.setStyle(Paint.Style.FILL); p.setColor(Stile.carta); c.drawCircle(dx, py, 7 * dp, p);
        p.setColor(col); c.drawCircle(dx, py, 4.5f * dp, p);
    }
}
