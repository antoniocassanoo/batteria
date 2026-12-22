package app.batteria.dettaglio;

import android.content.res.Resources;

/** I testi, nella lingua del telefono. Stile.prepara li collega al contesto della schermata aperta. */
final class T {
    static Resources r;

    static String s(int id) { return r.getString(id); }

    private T() { }
}
