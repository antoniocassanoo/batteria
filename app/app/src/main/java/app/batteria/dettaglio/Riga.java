package app.batteria.dettaglio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;

/** Una voce: nome a sinistra, quantità a destra, sotto una barra divisa per componenti. */
final class Riga extends View {
    static final int SOLA = 3, PRIMA = 1, ULTIMA = 2, MEZZO = 0;
    private String nome = "", sotto = "", breve = "", valore = "", unita = "";
    private Drawable icona;
    private boolean conIcona, freccia;
    private float[] fette;
    private int[] colori;
    private float quota;
    /** Negli elenchi lunghi la riga disegna da sé il suo pezzo di scheda; dentro a un gruppo no. */
    private int posto = -1;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path via = new Path();

    Riga(Context c) { super(c); }

    Riga metti(String nome, String sotto, String valore, String unita) {
        this.nome = nome; this.sotto = this.breve = sotto; this.valore = valore; this.unita = unita;
        setContentDescription(nome + ", " + valore + " " + unita + (sotto.isEmpty() ? "" : ". " + sotto));
        requestLayout(); invalidate();
        return this;
    }

    /** Il testo da usare quando quello intero non ci sta. */
    Riga breve(String s) { breve = s; return this; }

    Riga icona(Drawable d, boolean spazio) { icona = d; conIcona = spazio; return this; }
    Riga posto(int posto) { this.posto = posto; return this; }
    Riga freccia(boolean si) { freccia = si; return this; }

    /** quota: lunghezza della barra rispetto alla voce più grande, da 0 a 1. */
    Riga barra(float[] fette, int[] colori, float quota) { this.fette = fette; this.colori = colori; this.quota = quota; return this; }

    float rientro() { return (conIcona ? 64 : 16) * Stile.dp; }

    @Override protected void onMeasure(int w, int h) {
        float a = 12 * Stile.dp + 20 * Stile.sp + (sotto.isEmpty() ? 0 : 18 * Stile.sp) + (fette == null ? 0 : 14 * Stile.dp) + 11 * Stile.dp;
        setMeasuredDimension(MeasureSpec.getSize(w), Math.max(Stile.dp(48), Math.round(a)));
    }

    @Override protected void onDraw(Canvas c) {
        float dp = Stile.dp, sx = 16 * dp, dx = getWidth() - 16 * dp, h = getHeight();
        if (posto >= 0) {
            float r = 14 * dp, a = (posto & PRIMA) != 0 ? r : 0, b = (posto & ULTIMA) != 0 ? r : 0;
            via.rewind();
            via.addRoundRect(0, 0, getWidth(), h, new float[]{a, a, a, a, b, b, b, b}, Path.Direction.CW);
            p.setStyle(Paint.Style.FILL); p.setColor(Stile.carta);
            c.drawPath(via, p);
            if (b == 0) { p.setColor(Stile.filo); c.drawRect(rientro(), h - 1, getWidth(), h, p); }
        }
        float x = sx, y = 12 * dp + 15 * Stile.sp;
        if (conIcona) {
            int l = Stile.dp(36), t = Stile.dp(12);
            if (icona != null) { icona.setBounds((int) sx, t, (int) sx + l, t + l); icona.draw(c); }
            else {
                p.setColor(Stile.traccia); p.setStyle(Paint.Style.FILL);
                c.drawRoundRect(sx, t, sx + l, t + l, 9 * dp, 9 * dp, p);
                TextPaint s = Stile.penna(Stile.forte, 16, Stile.testo2); s.setTextAlign(Paint.Align.CENTER);
                if (!nome.isEmpty()) c.drawText(nome.substring(0, 1), sx + l / 2f, t + l / 2f + 5.5f * Stile.sp, s);
            }
            x += 48 * dp;
        }
        if (freccia) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * dp); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(Stile.altro);
            float cy = y - 5 * Stile.sp;
            via.rewind(); via.moveTo(dx - 4.5f * dp, cy - 4.5f * dp); via.lineTo(dx, cy); via.lineTo(dx - 4.5f * dp, cy + 4.5f * dp);
            c.drawPath(via, p);
            p.setStyle(Paint.Style.FILL);
        }
        float vx = dx - (freccia ? 13 * dp : 0);
        TextPaint v = Stile.penna(Stile.medio, 16, Stile.testo), u = Stile.penna(Stile.corpo, 13, Stile.testo2);
        float uw = unita.isEmpty() ? 0 : u.measureText(unita) + 4 * dp, vw = v.measureText(valore);
        c.drawText(valore, vx - uw - vw, y, v);
        if (uw > 0) c.drawText(unita, vx - uw + 4 * dp, y, u);
        TextPaint n = Stile.penna(Stile.corpo, 16, Stile.testo);
        c.drawText(TextUtils.ellipsize(nome, n, vx - uw - vw - x - 12 * dp, TextUtils.TruncateAt.END).toString(), x, y, n);
        if (!sotto.isEmpty()) {
            y += 18 * Stile.sp;
            TextPaint s = Stile.penna(Stile.corpo, 13, Stile.testo2);
            c.drawText(TextUtils.ellipsize(s.measureText(sotto) <= dx - x ? sotto : breve, s, dx - x, TextUtils.TruncateAt.END).toString(), x, y, s);
        }
        if (fette != null) disegna(c, p, x, y + 9 * dp, (dx - x) * quota, 6 * dp, fette, colori);
    }

    /** Barra a fette con gli estremi tondi e uno stacco di 2 dp tra una e l'altra. */
    static void disegna(Canvas c, Paint p, float x, float y, float w, float h, float[] fette, int[] colori) {
        float tot = 0;
        for (float f : fette) tot += f;
        if (tot <= 0) return;
        p.setStyle(Paint.Style.FILL);
        w = Math.max(w, 6 * Stile.dp);
        Path giro = new Path();
        giro.addRoundRect(x, y, x + w, y + h, h / 2, h / 2, Path.Direction.CW);
        c.save(); c.clipPath(giro);
        float fine = x + w;
        for (int i = 0; i < fette.length; i++) {
            float l = w * fette[i] / tot;
            p.setColor(colori[i]);
            float stacco = l > 4 * Stile.dp && x + l < fine - 1 ? 2 * Stile.dp : 0;
            if (l >= 0.5f) c.drawRect(x, y, x + l - stacco, y + h, p);
            x += l;
        }
        c.restore();
    }
}
