# Datenschutzbestimmungen — SlabYard

**Gültig ab:** 01.04.2026  
**Entwickler:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Eingetragene Adresse:** 89 Queens Head Road, Birmingham, Großbritannien

SlabYard (`com.northfield.slabyard`) wurde als Offline-First-Tool für Betonvolumen-, Bewehrungs- und Angebotsberechnungen entwickelt. Wir minimieren die Datenerhebung und enthalten keine Werbe-SDKs von Drittanbietern oder Analyse-Tracker.

## 1. Lokale Gerätespeicherung
- Baustellen, Platten-/Fundamentberechnungen, Betonwerk-Voreinstellungen und Firmenbriefkopf-Einstellungen werden lokal auf Ihrem Gerät mittels Android Room und Jetpack DataStore gespeichert.
- Hauptrechner, Bewehrungsmatten, CSV/JSON/PDF-Exporte, Startbildschirm-Widget und Guss-Timer-Benachrichtigungen funktionieren komplett ohne Internetverbindung und ohne obligatorische Kontoerstellung.

## 2. Optionale Cloud-Synchronisierung & Authentifizierung
- Wenn Sie in *Sync & Pro* explizit **Mit Google Anmelden** wählen, nutzt SlabYard den Android Credential Manager und Firebase Authentication (`fleet-02-maani`, Mandant `slab-yard-te4h5`) ausschließlich zur Authentifizierung Ihres Handwerkerkontos.
- Wenn Sie auf **Backup Hochladen** oder **Backup Herunterladen** tippen, werden Ihre Projekttagebücher und Voreinstellungen mit der isolierten Cloud Firestore-Datenbank (`slab-yard`) synchronisiert, die an Ihre authentifizierte Benutzer-ID gebunden ist (`users/{uid}/projects`).

## 3. Optionales KI-Aufmass (Foto zu Guss)
- Wenn Pro-Benutzer **Skizzenfoto Scannen** über die Android-Fotoauswahl aufrufen, wird das ausgewählte Bild über Firebase AI Logic (`gemini-2.5-flash`) ausschließlich gesendet, um Betondimensionen, Bewehrungsabstand und Preise in Ihre Feld-Zwischenablage zu extrahieren.
- SlabYard fordert keine Hintergrund-Fotoberechtigungen an (`READ_MEDIA_IMAGES` wird nicht angefordert; nur URI-Zugriff der Fotoauswahl für das von Ihnen gewählte Foto).

## 4. Google Play Abrechnung
- Optionale Pro-Upgrades (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) werden ausschließlich über die Google Play Billing Library abgewickelt. Northfield Software LTD erhält oder speichert niemals Ihre Zahlungskartendaten.

## 5. Benachrichtigungen
- Die Benachrichtigungsberechtigung (`POST_NOTIFICATIONS`) wird nur beim Start des optionalen Guss-Timers angefordert, um Sie während der Betonlieferung und der Abbindezeitfenster zu alarmieren.

## 6. Datenlöschung & Kontakt
- Sie können sich jederzeit abmelden oder Gusseinträge in der App löschen. Um die Löschung optionaler Cloud-synchronisierter Projektdatensätze anzufordern, senden Sie eine E-Mail an `maanindersinghsidhu@gmail.com`.
