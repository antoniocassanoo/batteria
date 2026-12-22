package app.batteria.dettaglio;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.provider.Settings;
import android.text.SpannableString;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** I pezzi piccoli usati da più schermate. */
final class Pezzi {
    interface Scelta { void scelto(int i); }

    static LinearLayout colonna(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams largo() { return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT); }

    /** Un gruppo di righe su una scheda arrotondata, con i filetti tra una riga e l'altra. */
    static final class Gruppo extends LinearLayout {
        private final Paint p = new Paint();
        Gruppo(Context c) {
            super(c);
            setOrientation(VERTICAL);
            GradientDrawable d = new GradientDrawable();
            d.setColor(Stile.carta); d.setCornerRadius(14 * Stile.dp);
            setBackground(d); setClipToOutline(true);
            LayoutParams l = largo();
            l.setMargins(Stile.dp(16), Stile.dp(6), Stile.dp(16), Stile.dp(6));
            setLayoutParams(l);
        }
        Gruppo piu(View v) { addView(v); return this; }
        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            p.setColor(Stile.filo);
            for (int i = 0; i < getChildCount() - 1; i++) {
                View v = getChildAt(i), dopo = getChildAt(i + 1);
                if (v.getTag() == SENZA_FILO) continue;
                float x = dopo instanceof Riga ? ((Riga) dopo).rientro() : 16 * Stile.dp;
                c.drawRect(x, v.getBottom() - 1, getWidth(), v.getBottom(), p);
            }
        }
    }

    static final Object SENZA_FILO = new Object();

    /** Il velo sotto il dito, o sulla voce scelta con i tasti. */
    static StateListDrawable premuto() {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(0x22808088));
        d.addState(new int[]{android.R.attr.state_focused}, new ColorDrawable(0x22808088));
        return d;
    }

    /** Una riga che si può toccare: si scurisce sotto il dito. */
    static Riga tocca(Riga r, Runnable f) {
        r.setForeground(premuto());
        r.freccia(true).setOnClickListener(v -> f.run());
        return r;
    }

    /** Titolo grande della schermata con il periodo sotto e «Rileggi» a destra. */
    static final class Testata extends LinearLayout {
        final TextView sotto, rileggi;
        Testata(Context c, String titolo) {
            super(c);
            setPadding(Stile.dp(16), Stile.dp(12), Stile.dp(4), Stile.dp(8));
            setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout t = colonna(c);
            TextView a = Stile.testo(c, titolo, Stile.titolo, 32, Stile.testo);
            a.setIncludeFontPadding(false);
            a.setAccessibilityHeading(true);
            t.addView(a);
            t.addView(sotto = Stile.testo(c, "", Stile.corpo, 13, Stile.testo2));
            addView(t, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            addView(rileggi = comando(c, T.s(R.string.refresh), () -> Dati.aggiorna(c, true)));
            stato();
        }
        void stato() {
            rileggi.setText(Dati.leggo ? T.s(R.string.reading) : T.s(R.string.refresh));
            rileggi.setEnabled(!Dati.leggo);
            rileggi.setTextColor(Dati.leggo ? Stile.testo2 : Stile.accento);
            sotto.setText(periodo());
        }
    }

    /** Una parola da toccare, nel colore d'accento. */
    static TextView comando(Context c, String s, Runnable f) {
        TextView t = Stile.testo(c, s, Stile.corpo, 16, Stile.accento);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Stile.dp(48)); t.setMinWidth(Stile.dp(48));
        t.setPadding(Stile.dp(12), 0, Stile.dp(12), 0);
        t.setAccessibilityDelegate(ruolo(() -> false));
        t.setOnClickListener(v -> f.run());
        return t;
    }

    /** La striscia sopra la barra quando c'è una versione nuova: il testo apre la pagina, il comando la installa. */
    static final class Avviso extends LinearLayout {
        private final TextView nome, sotto, fai;
        Avviso(Context c) {
            super(c);
            setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable d = new GradientDrawable();
            d.setColor(Stile.carta); d.setCornerRadius(14 * Stile.dp);
            setBackground(d); setClipToOutline(true);
            LayoutParams p = largo();
            p.setMargins(Stile.dp(16), Stile.dp(6), Stile.dp(16), Stile.dp(10));
            setLayoutParams(p);
            LinearLayout t = colonna(c);
            t.setPadding(Stile.dp(16), Stile.dp(10), Stile.dp(4), Stile.dp(10));
            t.addView(nome = Stile.testo(c, "", Stile.medio, 16, Stile.testo));
            t.addView(sotto = Stile.testo(c, "", Stile.corpo, 13, Stile.testo2));
            t.setForeground(premuto());
            t.setAccessibilityDelegate(ruolo(() -> false));
            t.setOnClickListener(v -> Dettaglio.apriAggiornamenti(c));
            addView(t, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            addView(fai = comando(c, "", () -> Aggiorna.aggiorna(c)));
            fai.setTypeface(Stile.forte);
            aggiorna();
        }
        void aggiorna() {
            String v = Aggiorna.daMostrare(getContext());
            setVisibility(v == null ? GONE : VISIBLE);
            if (v == null) return;
            nome.setText(String.format(T.s(R.string.version_available), v));
            boolean scarico = Aggiorna.stato == Aggiorna.Stato.SCARICO;
            sotto.setText(scarico ? String.format(T.s(R.string.downloading), Aggiorna.percento)
                    : Aggiorna.errore != 0 ? T.s(Aggiorna.errore) : F.dati(Aggiorna.peso(getContext())));
            fai.setText(T.s(Aggiorna.pronta() ? R.string.install : R.string.update));
            fai.setEnabled(!scarico);
            fai.setTextColor(scarico ? Stile.testo2 : Stile.accento);
        }
    }

    /** Una riga con l'interruttore a destra: si tocca tutta. Disegnato qui, così acceso e spento si distinguono su ogni telefono. */
    static final class Interruttore extends CompoundButton {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Interruttore(Context c, String s, boolean acceso, java.util.function.Consumer<Boolean> f) {
            super(c);
            setText(s); setTypeface(Stile.corpo); setTextSize(16); setTextColor(Stile.testo);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(Stile.dp(16), Stile.dp(8), Stile.dp(80), Stile.dp(8));
            setMinHeight(Stile.dp(52));
            setForeground(premuto());
            setClickable(true); setFocusable(true);
            setChecked(acceso);
            setLayoutParams(largo());
            setOnCheckedChangeListener((v, si) -> f.accept(si));
        }
        @Override public CharSequence getAccessibilityClassName() { return Switch.class.getName(); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float d = Stile.dp, m = getHeight() / 2f, fine = getWidth() - 16 * d, da = fine - 50 * d;
            p.setColor(isChecked() ? Stile.accento : Stile.altro);
            c.drawRoundRect(da, m - 15 * d, fine, m + 15 * d, 15 * d, 15 * d, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(isChecked() ? fine - 15 * d : da + 15 * d, m, 12.5f * d, p);
        }
    }

    static String periodo() {
        if (Dati.errore != null) return T.s(R.string.could_not_read) + Dati.errore;
        Registro g = Dati.registro;
        if (g == null || g.inizio == 0) return Dati.leggo ? T.s(R.string.reading_system_statistics) : "";
        return T.s(R.string.from) + F.quando(g.inizio) + ", " + F.durata(g.batteriaMs) + T.s(R.string.on_battery);
    }

    /** Controllo a segmenti: la scelta attiva è una tessera rialzata sulla pista grigia. */
    static final class Selettore extends LinearLayout {
        private final TextView[] voci;
        private int attiva;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Selettore(Context c, String[] nomi, int iniziale, Scelta s) {
            super(c);
            setWillNotDraw(false);
            setPadding(Stile.dp(18), 0, Stile.dp(18), 0);
            voci = new TextView[nomi.length];
            for (int i = 0; i < nomi.length; i++) {
                final int k = i;
                TextView t = voci[i] = Stile.testo(c, nomi[i], Stile.medio, 13, Stile.testo);
                t.setGravity(Gravity.CENTER); t.setMaxLines(1);
                t.setAccessibilityDelegate(ruolo(() -> attiva == k));
                t.setOnClickListener(v -> { if (attiva != k) { segna(k); s.scelto(k); } });
                addView(t, new LayoutParams(0, Stile.dp(48), 1));
            }
            segna(iniziale);
        }
        void segna(int k) {
            attiva = k;
            for (int i = 0; i < voci.length; i++) voci[i].setTypeface(i == k ? Stile.forte : Stile.medio);
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float d = Stile.dp, su = 7 * d, giu = getHeight() - 7 * d;
            p.setColor(Stile.traccia);
            c.drawRoundRect(16 * d, su, getWidth() - 16 * d, giu, 9 * d, 9 * d, p);
            TextView t = voci[attiva];
            p.setColor(Stile.notte ? 0xFF636366 : 0xFFFFFFFF);
            c.drawRoundRect(t.getLeft(), su + 2 * d, t.getRight(), giu - 2 * d, 7 * d, 7 * d, p);
        }
    }

    interface Attiva { boolean si(); }

    static View.AccessibilityDelegate ruolo(Attiva a) {
        return new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View v, AccessibilityNodeInfo i) {
                super.onInitializeAccessibilityNodeInfo(v, i);
                i.setClassName(Button.class.getName());
                i.setSelected(a.si());
            }
        };
    }

    /** Barra delle schede: un disegno e una parola, nell'accento quella aperta. */
    static final class Barra extends LinearLayout {
        private final Linguetta[] voci;
        private int attiva;
        Barra(Context c, String[] nomi, Scelta s) {
            super(c);
            setBackgroundColor(Stile.barra);
            voci = new Linguetta[nomi.length];
            for (int i = 0; i < nomi.length; i++) {
                final int k = i;
                Linguetta t = voci[i] = new Linguetta(c, i, nomi[i]);
                t.setAccessibilityDelegate(ruolo(() -> attiva == k));
                t.setOnClickListener(v -> s.scelto(k));
                addView(t, new LayoutParams(0, Stile.dp(56), 1));
            }
        }
        void segna(int k) {
            attiva = k;
            for (int i = 0; i < voci.length; i++) voci[i].accendi(i == k);
        }
        @Override protected void dispatchDraw(Canvas c) {
            super.dispatchDraw(c);
            Paint p = new Paint(); p.setColor(Stile.filo);
            c.drawRect(0, 0, getWidth(), 1, p);
        }
    }

    private static final class Linguetta extends View {
        private final int quale; private final String nome;
        private boolean accesa;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path v = new Path();
        Linguetta(Context c, int quale, String nome) { super(c); this.quale = quale; this.nome = nome; setContentDescription(nome); }
        void accendi(boolean si) { accesa = si; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            int col = accesa ? Stile.accento : Stile.testo2;
            TextPaint t = Stile.penna(Stile.medio, 10.5f, col);
            t.setTextAlign(Paint.Align.CENTER);
            c.drawText(nome, getWidth() / 2f, 47 * Stile.dp, t);
            c.save();
            c.translate(getWidth() / 2f - 12 * Stile.dp, 8 * Stile.dp); c.scale(Stile.dp, Stile.dp); // disegni su una griglia di 24
            p.setColor(col); p.setStrokeWidth(1.9f); p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND);
            v.rewind();
            switch (quale) {
                case 0: v.addArc(3, 4, 21, 22, 150, 240); v.moveTo(12, 13); v.lineTo(16, 8.5f); break; // strumento con la lancetta
                case 1: for (int i = 0; i < 4; i++) { float x = 3.5f + 9.5f * (i % 2), y = 3.5f + 9.5f * (i / 2); v.addRoundRect(x, y, x + 7.5f, y + 7.5f, 2, 2, Path.Direction.CW); } break;
                case 2: // chip
                    v.addRoundRect(6, 6, 18, 18, 2.5f, 2.5f, Path.Direction.CW);
                    for (float k = 9; k <= 15; k += 6) { v.moveTo(k, 2.5f); v.lineTo(k, 6); v.moveTo(k, 18); v.lineTo(k, 21.5f); v.moveTo(2.5f, k); v.lineTo(6, k); v.moveTo(18, k); v.lineTo(21.5f, k); }
                    break;
                case 3: v.moveTo(3, 3.5f); v.lineTo(3, 20.5f); v.lineTo(21, 20.5f); v.moveTo(7, 8); v.lineTo(11, 11); v.lineTo(15, 10); v.lineTo(20, 16); break;
                default: v.addCircle(12, 13, 8, Path.Direction.CW); v.moveTo(12, 8.5f); v.lineTo(12, 13); v.lineTo(15, 15); v.moveTo(2.5f, 6.5f); v.lineTo(6, 3.5f); v.moveTo(21.5f, 6.5f); v.lineTo(18, 3.5f);
            }
            c.drawPath(v, p);
            c.restore();
        }
    }

    /** Legenda che va a capo da sola. */
    static final class Legenda extends View {
        private final String[] nomi; private final int[] colori;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Legenda(Context c, String[] nomi, int[] colori) { super(c); this.nomi = nomi; this.colori = colori; setContentDescription(T.s(R.string.legend) + String.join(", ", nomi)); }
        static Legenda componenti(Context c) {
            String[] n = new String[Comp.INCHIOSTRO.length + 1];
            for (int i = 0; i < Comp.INCHIOSTRO.length; i++) n[i] = Comp.nome(Comp.INCHIOSTRO[i]);
            n[Comp.INCHIOSTRO.length] = T.s(R.string.other);
            return new Legenda(c, n, Comp.colori());
        }
        private int giro(Canvas c, int w) {
            TextPaint t = Stile.penna(Stile.corpo, 12, Stile.testo2);
            float x = 16 * Stile.dp, y = 14 * Stile.sp, fine = w - 16 * Stile.dp;
            for (int i = 0; i < nomi.length; i++) {
                float l = 14 * Stile.dp + t.measureText(nomi[i]);
                if (x + l > fine) { x = 16 * Stile.dp; y += 19 * Stile.sp; }
                if (c != null) {
                    p.setColor(colori[i]);
                    c.drawCircle(x + 4.5f * Stile.dp, y - 4 * Stile.sp, 4 * Stile.dp, p);
                    c.drawText(nomi[i], x + 14 * Stile.dp, y, t);
                }
                x += l + 14 * Stile.dp;
            }
            return Math.round(y + 9 * Stile.dp);
        }
        @Override protected void onMeasure(int w, int h) { int l = MeasureSpec.getSize(w); setMeasuredDimension(l, giro(null, l)); }
        @Override protected void onDraw(Canvas c) { giro(c, getWidth()); }
    }

    /** Riga di tabella: etichetta e una o più colonne allineate a destra. */
    static LinearLayout riga(Context c, boolean testa, String etichetta, String... valori) {
        LinearLayout r = new LinearLayout(c);
        r.setPadding(Stile.dp(16), Stile.dp(testa ? 10 : 11), Stile.dp(16), Stile.dp(testa ? 6 : 11));
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(Stile.testo(c, due(etichetta), Stile.corpo, testa ? 13 : 16, testa ? Stile.testo2 : Stile.testo), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        for (int i = 0; i < valori.length; i++) {
            boolean ultimo = i == valori.length - 1 && valori.length > 1;
            TextView t = Stile.testo(c, valori[i], ultimo ? Stile.medio : Stile.corpo, testa ? 13 : 16, testa || !ultimo ? Stile.testo2 : Stile.testo);
            t.setGravity(Gravity.END);
            t.setPadding(Stile.dp(8), 0, 0, 0);
            r.addView(t, new LinearLayout.LayoutParams(valori.length == 1 ? ViewGroup.LayoutParams.WRAP_CONTENT : Stile.dp(valori.length > 2 ? 66 : 96), ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        return r;
    }

    /** Dopo l'a capo, il testo è secondario: più piccolo e grigio. */
    private static CharSequence due(String s) {
        int i = s.indexOf('\n');
        if (i < 0) return s;
        SpannableString t = new SpannableString(s);
        t.setSpan(new RelativeSizeSpan(0.82f), i, s.length(), 0);
        t.setSpan(new ForegroundColorSpan(Stile.testo2), i, s.length(), 0);
        return t;
    }

    static TextView capo(Context c, String s) {
        TextView t = Stile.testo(c, s, Stile.titolo, 20, Stile.testo);
        t.setPadding(Stile.dp(20), Stile.dp(22), Stile.dp(16), Stile.dp(2));
        t.setAccessibilityHeading(true);
        return t;
    }

    static TextView nota(Context c, String s) {
        TextView t = Stile.testo(c, s, Stile.corpo, 13, Stile.testo2);
        t.setPadding(Stile.dp(32), Stile.dp(2), Stile.dp(32), Stile.dp(6));
        return t;
    }

    static TextView paragrafo(Context c, String s) {
        TextView t = Stile.testo(c, s, Stile.corpo, 15, Stile.testo);
        t.setPadding(Stile.dp(16), Stile.dp(12), Stile.dp(16), Stile.dp(12));
        t.setTag(SENZA_FILO);
        return t;
    }

    /** Una riga che fa qualcosa, scritta nel colore d'accento. */
    static TextView azione(Context c, String s, Runnable f) {
        TextView t = Stile.testo(c, s, Stile.medio, 16, Stile.accento);
        t.setPadding(Stile.dp(16), 0, Stile.dp(16), 0);
        t.setGravity(Gravity.CENTER_VERTICAL); t.setMinHeight(Stile.dp(48));
        t.setLayoutParams(largo());
        t.setForeground(premuto());
        t.setAccessibilityDelegate(ruolo(() -> false));
        t.setOnClickListener(v -> f.run());
        return t;
    }

    /** Come accendere quello che manca, oppure l'attesa della prima lettura. */
    static View vuoto(Context c, boolean stima) {
        LinearLayout l = colonna(c);
        if (Dati.leggo && Dati.consumi == null) { l.addView(nota(c, T.s(R.string.reading_system_statistics))); return l; }
        if (stima && !Stima.accesso(c)) {
            l.addView(capo(c, T.s(R.string.an_estimate_right_away)));
            l.addView(new Gruppo(c)
                    .piu(paragrafo(c, T.s(R.string.the_app_measures_how_much_charge_is_used)))
                    .piu(azione(c, T.s(R.string.open_settings), () -> {
                        try { c.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)); }
                        catch (ActivityNotFoundException e) { c.startActivity(new Intent(Settings.ACTION_SETTINGS)); }
                    })));
        }
        l.addView(capo(c, T.s(R.string.full_data)));
        l.addView(new Gruppo(c)
                .piu(paragrafo(c, T.s(R.string.the_mah_android_counts_for_every_app_and)))
                .piu(azione(c, T.s(R.string.how_to_turn_it_on), () -> Dettaglio.apriAttiva(c))));
        l.addView(nota(c, T.s(R.string.now_and_history_work_without_it_too)));
        return l;
    }

    private Pezzi() { }
}
