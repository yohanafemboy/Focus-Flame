# FocusFlame 🔥

App Android per concentrazione e controllo del tempo di utilizzo. Tutto in locale: nessun account, nessuna rete, nessun dato inviato (`allowBackup=false`, nessun permesso INTERNET).

## Come ottenere l'APK

**Opzione A, Android Studio (la più semplice)**
1. Installa Android Studio (ultima versione stabile) e apri la cartella `FocusFlame`.
2. Aspetta la sincronizzazione Gradle.
3. Menu **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. L'APK si trova in `app/build/outputs/apk/debug/app-debug.apk`. Copialo sul telefono e installalo (consenti le "origini sconosciute").

**Opzione B, senza installare nulla (GitHub)**
1. Crea un repository GitHub e carica tutto il contenuto della cartella (compresa `.github`).
2. Vai su **Actions → Build APK → Run workflow**.
3. A fine lavoro scarica l'artefatto `FocusFlame-apk`: dentro c'è `app-debug.apk`.

**Opzione C, da terminale** (con Android SDK, JDK 17 e Gradle 8.11+ installato): `gradle assembleDebug`. Il wrapper `gradlew` non è incluso: Android Studio lo crea da solo.

## Primo avvio
Apri **Impostazioni** nell'app e concedi:
- Accesso ai dati di utilizzo (per sapere quale app è aperta)
- Mostra sopra altre app (per la schermata di blocco)
- Notifiche e "nessuna ottimizzazione batteria" (consigliati, così il servizio non viene fermato)

## Funzioni
- **Blocchi programmati** illimitati, ognuno con nome, colore, app, giorni, fascia oraria (anche oltre mezzanotte), modalità *blocco totale* o *limite giornaliero*, e *modalità rigida* (non modificabile mentre è attivo).
- **Blocca ora**: prima scegli le app, poi la durata (5 min – 8 h). Una volta avviata non c'è alcun pulsante per interromperla, e sopravvive alla chiusura dell'app.
- **Serie 🔥**: la fiamma si accende e il contatore sale per ogni giorno in cui raggiungi i minuti di concentrazione impostati (conta il tempo con una sessione o un blocco attivo). Mostra anche record e ultimi 7 giorni.
- **Tempo di utilizzo** di oggi con le app più usate.
- **Material You**: colori dinamici dallo sfondo (Android 12+), oppure colore personalizzato; tema chiaro, scuro o di sistema.

## Come funziona il blocco
Un servizio in primo piano controlla ogni ~0,7 s l'app in primo piano tramite `UsageStatsManager` e, se va bloccata, apre `BlockActivity` sopra di essa.

## Limiti da conoscere
- Il codice non è stato compilato né provato su un dispositivo (nel mio ambiente non c'era l'Android SDK): al primo build potrebbe servire qualche piccola correzione.
- Un'app non può impedire al sistema di fermarla: "Arresto forzato", disinstallazione o revoca dei permessi aggirano il blocco. Alcuni produttori (Xiaomi, Huawei, Samsung…) uccidono i servizi in background in modo aggressivo: abilita l'avvio automatico e togli le restrizioni batteria per FocusFlame.
- Il blocco ha un ritardo di circa un secondo: l'app bloccata può comparire per un istante prima di essere coperta.
