package app.batteria.dettaglio;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

public class MainActivity extends Activity implements Dati.Ascolto {
    /** Una schermata: sa ridisegnarsi quando i dati cambiano e sa quando è in vista. */
    interface Schermata {
        View vista();
        void aggiorna();
        default void inVista(boolean si) { }
    }

    private static int aperta;
    private final Schermata[] schermate = new Schermata[5];
    private FrameLayout foglio;
    private Pezzi.Barra barra;
    private Pezzi.Avviso avviso;
    private final Runnable versione = () -> avviso.aggiorna();
    private boolean davanti;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.prepara(this);
        int chiesta = getIntent().getIntExtra("schermata", -1);
        if (b == null && chiesta >= 0 && chiesta < 5) aperta = chiesta;
        LinearLayout radice = Pezzi.colonna(this);
        radice.setBackgroundColor(Stile.fondo);
        foglio = new FrameLayout(this);
        radice.addView(foglio, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        avviso = new Pezzi.Avviso(this);
        radice.addView(avviso);
        barra = new Pezzi.Barra(this, nomi(), this::apri);
        radice.addView(barra, Pezzi.largo());
        setContentView(radice);
        Stile.finestra(this, radice, barra);
        Campiona.programma(this);
        apri(aperta);
    }

    static String[] nomi() { return new String[]{T.s(R.string.now), T.s(R.string.apps), T.s(R.string.components), T.s(R.string.history), T.s(R.string.wakeups)}; }

    private Schermata crea(int i) {
        switch (i) {
            case 1: return new SchermoApp(this);
            case 2: return new SchermoComponenti(this);
            case 3: return new SchermoStorico(this);
            case 4: return new SchermoRisvegli(this);
            default: return new SchermoAdesso(this);
        }
    }

    private void apri(int i) {
        if (davanti && schermate[aperta] != null) schermate[aperta].inVista(false);
        aperta = i;
        if (schermate[i] == null) schermate[i] = crea(i);
        foglio.removeAllViews();
        foglio.addView(schermate[i].vista());
        barra.segna(i);
        schermate[i].aggiorna();
        if (davanti) schermate[i].inVista(true);
    }

    @Override protected void onResume() {
        super.onResume();
        davanti = true;
        Dati.ascolta(this);
        Dati.aggiorna(this, false);
        Aggiorna.ascolta(this, versione);
        Aggiorna.cerca(this, false);
        avviso.aggiorna();
        schermate[aperta].inVista(true);
    }

    @Override protected void onPause() {
        davanti = false;
        schermate[aperta].inVista(false);
        Dati.lascia(this);
        Aggiorna.lascia(this, versione);
        super.onPause();
    }

    @Override public void cambiato() { schermate[aperta].aggiorna(); }
}
