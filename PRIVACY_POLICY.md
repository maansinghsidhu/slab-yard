# Privacy Policy — SlabYard

**Effective Date:** 2026-04-01  
**Developer:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**Registered Address:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`) is designed as an offline-first concrete volume, rebar schedule, and pour bid estimator. We minimize data collection and do not include third-party advertising SDKs or analytics trackers.

## 1. Local On-Device Storage
- Job sites, slab/footing calculations, supplier ready-mix presets, and company bid letterhead settings are stored locally on your device using Android Room and Jetpack DataStore.
- Core calculators, rebar grids, CSV/JSON/PDF exports, the Glance home screen widget, and Pour Timer notifications function with zero internet connection and no mandatory account creation.

## 2. Optional Cloud Sync & Authentication
- If you explicitly choose **Sign in with Google** in *Sync & Pro*, SlabYard uses Android Credential Manager and Firebase Authentication (`fleet-02-maani`, tenant `slab-yard-te4h5`) solely to authenticate your contractor account.
- When you tap **Push Backup** or **Pull Backup**, your project ledgers and supplier presets are synced to the isolated named Cloud Firestore database (`slab-yard`) scoped to your authenticated user ID (`users/{uid}/projects`).

## 3. Optional AI Photo-to-Pour Takeoff
- When Pro users invoke **Scan Sketch Photo** via the Android Photo Picker, the selected image is sent via Firebase AI Logic (`gemini-2.5-flash`) exclusively to extract concrete dimensions, rebar spacing, and ready-mix pricing into your editable field clipboard.
- SlabYard requests zero background photo permissions (`READ_MEDIA_IMAGES` is not requested; only system Photo Picker URI access for the single photo you choose).

## 4. Google Play Billing
- Optional Pro upgrades (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`) are processed exclusively by Google Play Billing Library. Northfield Software LTD never receives or stores your payment card details.

## 5. Notifications
- Notification permission (`POST_NOTIFICATIONS`) is requested only when you start the optional Pour-Schedule Timer to alert you during concrete delivery and set-time windows.

## 6. Data Deletion & Contact
- You can sign out or delete job entries inside the app at any time. To request deletion of optional cloud-synced project records, email `maanindersinghsidhu@gmail.com` with your account email.
