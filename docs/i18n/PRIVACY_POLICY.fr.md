# Politique de Confidentialité — SlabYard

**Date d\'Entrée en Vigueur :** 01/04/2026  
**Développeur :** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Adresse Enregistrée :** 89 Queens Head Road, Birmingham, Royaume-Uni

SlabYard (`com.northfield.slabyard`) est conçu comme un outil hors ligne de calcul de volume de béton, d\'armature et d\'estimation de devis. Nous minimisons la collecte de données et n'incluons aucun SDK publicitaire tiers ni traqueur analytique.

## 1. Stockage Local sur l'Appareil
- Les chantiers, calculs de dalles/semelles, préréglages de centrales et en-têtes de devis de l'entreprise sont stockés localement sur votre appareil à l'aide d'Android Room et Jetpack DataStore.
- Les calculateurs principaux, grilles d'armature, exportations CSV/JSON/PDF, widget d'accueil et notifications du minuteur fonctionnent sans connexion Internet et sans création de compte obligatoire.

## 2. Synchronisation Cloud et Authentification Optionnelles
- Si vous choisissez explicitement **Se connecter avec Google** dans *Sync & Pro*, SlabYard utilise Android Credential Manager et Firebase Authentication (`fleet-02-maani`, locataire `slab-yard-te4h5`) uniquement pour authentifier votre compte d'entrepreneur.
- Lorsque vous appuyez sur **Envoyer la Sauvegarde** ou **Récupérer la Sauvegarde**, vos carnets de projets et préréglages sont synchronisés avec la base de données Cloud Firestore isolée (`slab-yard`) liée à votre ID utilisateur authentifié (`users/{uid}/projects`).

## 3. Métré par IA Optionnel (Photo vers Coulage)
- Lorsque les utilisateurs Pro lancent **Scanner la Photo du Croquis** via le Sélecteur de Photos Android, l'image sélectionnée est envoyée via Firebase AI Logic (`gemini-2.5-flash`) exclusivement pour extraire les dimensions du béton, l'espacement des armatures et les prix dans votre presse-papiers.
- SlabYard ne demande aucune permission de photos en arrière-plan (`READ_MEDIA_IMAGES` n'est pas demandé ; uniquement l'accès URI du sélecteur de photos pour l'image choisie).

## 4. Facturation Google Play
- Les mises à niveau Pro optionnelles (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) sont traitées exclusivement par la bibliothèque de facturation Google Play. Northfield Software LTD ne reçoit ni ne stocke jamais les détails de votre carte de paiement.

## 5. Notifications
- L'autorisation de notification (`POST_NOTIFICATIONS`) n'est demandée que lors du lancement du minuteur de coulage optionnel pour vous alerter pendant la livraison du béton et les fenêtres de prise.

## 6. Suppression de Données et Contact
- Vous pouvez vous déconnecter ou supprimer des entrées de chantier dans l'application à tout moment. Pour demander la suppression de vos enregistrements cloud optionnels, envoyez un e-mail à `maanindersinghsidhu@gmail.com`.
