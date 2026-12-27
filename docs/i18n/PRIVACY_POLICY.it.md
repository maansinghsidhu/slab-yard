# Informativa sulla Privacy — SlabYard

**Data di Efficacia:** 01-04-2026  
**Sviluppatore:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Indirizzo Registrato:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`) è progettato come stima offline-first per volumi di calcestruzzo, schemi di armatura e offerte di getto. Riduciamo al minimo la raccolta dei dati e non includiamo SDK pubblicitari di terze parti o tracker di analisi.

## 1. Archiviazione Locale sul Dispositivo
- I cantieri, i calcoli di solette/fondazioni, le preimpostazioni dei betoniere locali e le impostazioni dell'intestazione aziendale sono memorizzati localmente sul dispositivo tramite Android Room e Jetpack DataStore.
- I calcolatori principali, le griglie di armatura, le esportazioni CSV/JSON/PDF, il widget Glance e le notifiche del Timer Getto funzionano con connessione internet zero e senza creazione obbligatoria di account.

## 2. Sincronizzazione Cloud Facoltativa & Autenticazione
- Se scegli esplicitamente di **Accedi con Google** in *Sinc & Pro*, SlabYard utilizza Android Credential Manager e Firebase Authentication (`fleet-02-maani`, tenant `slab-yard-te4h5`) esclusivamente per autenticare il tuo account contractor.
- Quando tocchi **Invia Backup** o **Scarica Backup**, i registri dei progetti e i preset dei fornitori vengono sincronizzati con il database Cloud Firestore denominato e isolato (`slab-yard`) circoscritto al tuo ID utente autenticato (`users/{uid}/projects`).

## 3. Computo Fotografico AI Facoltativo
- Quando gli utenti Pro invocano **Scansiona Foto Schizzo** tramite il selettore foto Android, l'immagine selezionata viene inviata tramite Firebase AI Logic (`gemini-2.5-flash`) esclusivamente per estrarre le dimensioni del calcestruzzo, la spaziatura dell'armatura e i prezzi per yd³ nei tuoi appunti di campo modificabili.
- SlabYard non richiede permessi di foto in background (`READ_MEDIA_IMAGES` non viene richiesto; solo l'accesso URI del selettore foto di sistema per la singola foto scelta).

## 4. Fatturazione Google Play
- Gli aggiornamenti Pro facoltativi (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) vengono elaborati esclusivamente dalla libreria Google Play Billing. Northfield Software LTD non riceve né memorizza mai i dati della tua carta di pagamento.

## 5. Notifiche
- Il permesso di notifica (`POST_NOTIFICATIONS`) viene richiesto solo quando avvii il Timer Programmazione Getto opzionale per avvisarti durante la consegna del calcestruzzo e le finestre di presa.

## 6. Cancellazione Dati & Contatti
- Puoi disconnettere l'account o eliminare le voci di getto all'interno dell'app in qualsiasi momento. Per richiedere la cancellazione dei record di progetto sincronizzati opzionalmente sul cloud, invia un'email a `maanindersinghsidhu@gmail.com` indicando l'email del tuo account.
