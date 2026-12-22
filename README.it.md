![Batteria](grafica/copertina.png)

[English](README.md) · **Italiano**

Batteria è un'app Android che mostra dove va la carica del telefono: quanti mAh ha usato ogni app e ogni componente, a schermo acceso e spento, e chi tiene sveglio il telefono mentre non lo usi.

Funziona su qualsiasi telefono con Android 10 o successivo. Niente account, niente pubblicità: quello che legge resta nel telefono. Usa Internet solo per cercare gli aggiornamenti, e si può spegnere.

<p>
  <a href="https://github.com/antoniocassanoo/batteria/releases/latest/download/batteria.apk"><img src="grafica/pulsanti/it-scarica.png" height="56" alt="Scarica l'APK"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/antoniocassanoo/batteria"><img src="grafica/pulsanti/it-aggiorna.png" height="56" alt="Aggiornamenti automatici con Obtainium"></a><br>
  <a href="#attivare-i-dati-completi"><img src="grafica/pulsanti/it-completi.png" height="56" alt="Attiva i dati completi"></a>
  <a href="https://github.com/antoniocassanoo/batteria/releases"><img src="grafica/pulsanti/it-versioni.png" height="56" alt="Tutte le versioni"></a>
</p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="grafica/schermate/it-scuro.webp">
  <img alt="Le cinque schermate: Adesso, App, Componenti, Storico, Risvegli" src="grafica/schermate/it-chiaro.webp">
</picture>

<sub>Le schermate usano dati di esempio; le app che si vedono non esistono.</sub>

## Cosa mostra

- **Adesso**: la corrente in mA, una volta al secondo, con potenza, tensione, temperatura, carica in mAh e autonomia.
- **App**: i mAh di ogni app, divisi tra CPU, schermo, rete mobile, video, fotocamera, Bluetooth, audio, GPS e altro. Tocca un'app per vedere il traffico di rete, le sveglie e cosa ha fatto in background.
- **Componenti**: gli stessi numeri per tutto il telefono, e quali app hanno usato ogni componente.
- **Storico**: carica, corrente media e temperatura nel tempo, con i periodi a schermo acceso e in carica. Tocca il grafico per leggere un momento preciso.
- **Risvegli**: le app, le sveglie, il kernel e i segnali che non hanno lasciato dormire il telefono.

L'interfaccia è in italiano e in inglese, chiara e scura.

## Installazione

[Scarica l'APK](https://github.com/antoniocassanoo/batteria/releases/latest/download/batteria.apk) dal telefono, aprilo e consenti l'installazione. Il link dà sempre l'ultima versione.

### Aggiornamenti automatici

Dalla versione 1.2 Batteria si aggiorna da sola: quando la apri, al massimo una volta al giorno, chiede a GitHub qual è l'ultima versione. Se ce n'è una nuova compare un avviso: tocca **Aggiorna**, l'app la scarica, la controlla e la passa ad Android, che chiede la tua conferma. La prima volta Android chiede anche di permettere a Batteria di installare app.

Il controllo si spegne in **Adesso › Aggiornamenti**. Da spento, Batteria usa Internet solo se tocchi tu «Cerca adesso» o «Aggiorna».

Chi ha la versione 1.1 deve installare a mano la nuova sopra la vecchia, una volta sola. Gli aggiornamenti conservano lo storico e i permessi.

#### Con Obtainium

In alternativa c'è [Obtainium](https://github.com/ImranR98/Obtainium), un'app gratuita e open source che tiene aggiornate anche altre app: controlla questa pagina e avvisa anche quando Batteria è chiusa.

1. Installa Obtainium dal [suo sito](https://obtainium.imranr.dev/).
2. Dal telefono tocca [Aggiungi Batteria a Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/antoniocassanoo/batteria) e conferma.

## Tre livelli di dettaglio

| | Cosa vedi | Cosa fare |
|---|---|---|
| **Subito** | Adesso e Storico | Niente |
| **Stima** | I mAh di ogni app, stimati dalla carica usata mentre era sullo schermo | Attiva l'accesso ai dati di utilizzo per Batteria: l'app ti porta all'impostazione giusta |
| **Dati completi** | I mAh che Android conta per ogni app e componente, e i Risvegli | Esegui un comando dal computer, una volta sola. Niente root |

### Attivare i dati completi

1. Sul telefono apri **Impostazioni › Informazioni sul telefono** e tocca sette volte il numero di build. Poi, in **Opzioni sviluppatore**, attiva **Debug USB**.
   - Xiaomi, Redmi e Poco: attiva anche **Debug USB (Impostazioni di sicurezza)**.
   - Oppo, OnePlus e realme: attiva anche **Disattiva monitoraggio autorizzazioni**.
2. Sul computer installa [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools), collega il telefono con il cavo e accetta la richiesta sullo schermo.
3. Esegui:

```
adb shell "pm grant app.batteria.dettaglio android.permission.DUMP; pm grant app.batteria.dettaglio android.permission.BATTERY_STATS; pm grant app.batteria.dettaglio android.permission.PACKAGE_USAGE_STATS; pm grant app.batteria.dettaglio android.permission.INTERACT_ACROSS_USERS"
```

I permessi restano dopo un riavvio e dopo gli aggiornamenti dell'app. Finito, puoi disattivare di nuovo il debug USB.

## Da sapere

- I dati completi vengono dalle statistiche della batteria di Android. Il dettaglio dipende dalla versione di Android e dal produttore: le versioni più vecchie non dividono tra schermo acceso e spento, e alcuni telefoni non riportano tutti i componenti.
- Android azzera le sue statistiche dopo una carica completa. Lo Storico conserva anche le letture dell'app, una ogni 15 minuti circa, fatte quando il telefono è già sveglio.
- La stima conta le app solo mentre sono sullo schermo. Tutto il resto va sotto «Schermo spento e sistema».
- Provata su un telefono con Android 17 e su emulatori con Android 11, 12, 14 e 16.

## Permessi

| Permesso | Perché |
|---|---|
| `DUMP`, `BATTERY_STATS`, `INTERACT_ACROSS_USERS` | Leggere le statistiche della batteria di Android. Si danno solo da un computer |
| `PACKAGE_USAGE_STATS` | Sapere quale app era sullo schermo, e quando |
| `QUERY_ALL_PACKAGES` | Mostrare nomi e icone delle app |
| `RECEIVE_BOOT_COMPLETED` | Riprendere le letture ogni 15 minuti dopo un riavvio |
| `INTERNET` | Chiedere a GitHub l'ultima versione e scaricarla. Nessun dato della batteria viene inviato |
| `REQUEST_INSTALL_PACKAGES` | Passare ad Android la versione nuova, che chiede la tua conferma |

## Compilare

Servono JDK 17 e l'Android SDK (piattaforma 37). L'app è scritta in Java e non usa librerie esterne.

```
cd app
./gradlew assembleDebug
```

L'APK è in `app/app/build/outputs/apk/debug/`.

## Licenza

[GPL-3.0](LICENSE): puoi usare, modificare e condividere l'app; se ne distribuisci una versione, il codice deve restare aperto con la stessa licenza.
