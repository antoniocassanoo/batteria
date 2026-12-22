package app.batteria.dettaglio;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/** Tutto quello che il sistema sa di un'app, oppure le app che usano un componente. */
public class Dettaglio extends Activity implements Dati.Ascolto {
    static void apriApp(Context c, int uid) { c.startActivity(new Intent(c, Dettaglio.class).putExtra("uid", uid)); }
    static void apriComponente(Context c, String k) { c.startActivity(new Intent(c, Dettaglio.class).putExtra("componente", k)); }

    static void apriAttiva(Context c) { c.startActivity(new Intent(c, Dettaglio.class).putExtra("attiva", true)); }

    static void apriAggiornamenti(Context c) { c.startActivity(new Intent(c, Dettaglio.class).putExtra("aggiornamenti", true)); }

    private LinearLayout l;
    private boolean versioni;
    private final Runnable versione = this::cambiato;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Stile.prepara(this);
        versioni = getIntent().getBooleanExtra("aggiornamenti", false);
        ScrollView s = new ScrollView(this);
        s.setClipToPadding(false);
        l = Pezzi.colonna(this);
        s.addView(l);
        LinearLayout radice = Pezzi.colonna(this);
        radice.setBackgroundColor(Stile.fondo);
        radice.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(radice);
        Stile.finestra(this, radice, s);
        cambiato();
    }

    @Override protected void onResume() {
        super.onResume();
        if (versioni) { Aggiorna.ascolta(this, versione); cambiato(); }
        else { Dati.ascolta(this); Dati.aggiorna(this, false); }
    }

    @Override protected void onPause() { Aggiorna.lascia(this, versione); Dati.lascia(this); super.onPause(); }

    @Override public void cambiato() {
        if (versioni) { new Scheda(this, l).aggiornamenti(this::finish); return; }
        if (getIntent().getBooleanExtra("attiva", false)) { new Scheda(this, l).attiva(this::finish); return; }
        new Scheda(this, l).riempi(getIntent().getStringExtra("componente"), getIntent().getIntExtra("uid", 0), this::finish);
    }
}
