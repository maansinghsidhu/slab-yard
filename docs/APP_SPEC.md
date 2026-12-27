# SlabYard (`slab-yard`) — Bespoke Commercial Google Play Specification

- **Global Portfolio Number:** App #3 of 150 (Wave 1 · Position #3/30)
- **Package ID:** `com.northfield.slabyard`
- **Google Play Title (`<= 30` chars):** `SlabYard: Concrete Calculator`
- **Cluster & Pillar:** `A2` — Civil, Exterior, Concrete, Framing, Roofing & Landscape Contractors (Pillar A — Field Trade & Solo-Business Estimators/Inspectors)
- **Research Rubric Score:** **94/100**
- **Firebase Blaze Project:** `fleet-02-maani`
- **Identity Platform Auth Tenant ID (`FIREBASE_TENANT_ID`):** `slab-yard-te4h5`
- **Named Cloud Firestore Database ID (`FIRESTORE_DATABASE_ID`):** `slab-yard`
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#slab-yard`

---

## 1. Market Research & Competitor Gap Evidence
- **Value Proposition:** Zero-ad concrete yardage, rebar grid & pour bid calculator built for the mud.
- **Competitor Gap Verified:** Top Play Store concrete calculators (Concrete Calculator Plus, Construction Calc Pro) suffer from 1-star complaints over full-screen interstitial ads on job sites, forced monthly subscriptions for simple footing/rebar math, data loss when the screen sleeps or switching apps, and clunky fractional feet-inch keypads. SlabYard delivers 100% offline zero-ad slab, footing, sonotube, and rebar math with persistent auto-saved pour drafts and a high-contrast sun-readable keypad.
- **Primary ASO Keyword:** `concrete calculator`
- **Secondary ASO Keywords:** `rebar grid calculator`, `concrete yardage estimator`, `sonotube footing calculator`, `concrete pour bid maker`

## 2. Strictly Bespoke UX & Visual Identity (ZERO Starter Templates Allowed)
- **UX Navigation Paradigm (Build Ground-Up):** **Split-Pane Field Clipboard**
- **Design Archetype:** Brutalist Sun-Glare Concrete Ledger
- **Verified Light/Dark Brand Palette (`>= 4.5:1` WCAG Contrast):**
  - Light Surface: `#F4F5F6` · Dark Surface: `#121417`
  - Primary Accent: `#D95D24` · Secondary Accent: `#2F6FED`
- **Typography Pairing:** Space Grotesk + JetBrains Mono (use `fontFeatureSettings = "tnum"` on all numeric metrics/calculators).
- **Signature Custom Compose `Canvas` / Interactive Control:** Interactive Monolithic Slab Cross-Section & Rebar Mat Canvas where dragging slab depth, haunch width, or O.C. spacing dynamically updates bar counts, lap splices, and mixer load splits
- **Native Android Superpower:** Glance Home Screen Widget displaying active job cubic yards, mixer truck dispatch count, and one-tap launch into an active Pour-Schedule Timer notification
- **Permissions Policy:** None (zero sensitive runtime permissions; use zero-permission Android Photo Picker where image import is needed)

## 3. Core Pure-Kotlin Domain Engine
Computes cubic yards (L*W*T/27) for rectangular, L-shaped, and thickened-edge monolithic slabs; continuous strip footings; cylindrical Sonotube pier footings (pi*r^2*h/27) with optional bell bases; 40/60/80-lb pre-mix bag equivalents (0.30/0.45/0.60 cu ft/bag); short-load ready-mix delivery splits (9-10 yd^3/truck) with configurable 5-12% slump/waste factor; and #3/#4/#5 rebar grid mat counts on 12/16/18/24" O.C. spacing including ASTM lap-splice lengths, tie wire, and chair counts.

## 4. Two-Tier Commercial Value & Monetization (Google Play Billing Library v8)

### Generous Free Tier (100% Offline-Capable, Zero Forced Login, Zero Ads)
- 100% offline slab, thickened-edge footing, sonotube pier, and rebar mat calculator with zero login wall and zero ads
- Interactive rebar grid & monolithic cross-section Canvas visualizer with gloved-hand feet-inch-fraction keypad
- Auto-persisted active pour clipboard preventing job-site data loss across screen sleep or app switching
- Instant plain-text & CSV ready-mix order summary share for dispatchers and suppliers

### High-Converting Paid Pro Tier (`com.android.billingclient:billing-ktx:8.0.0`)
- **Play Billing Product IDs & Pricing:**
  - Monthly Subscription (`slabyard_pro_monthly`): `$4.99/mo`
  - Annual Subscription (`slabyard_pro_yearly`): `$34.99/yr` *(highlighted best-value plan)*
  - Lifetime One-Time Unlock (`slabyard_pro_lifetime`): `$59.99`
- **Pro Features:**
- Firebase AI Logic (gemini-2.5-flash) photo-to-takeoff sketch & ready-mix batch ticket parser via Photo Picker
- Multi-device cloud backup & crew sync via Firebase Auth (Google Sign-In + Identity Platform) and Named Cloud Firestore DB
- Branded client-ready PDF pour bid & pump/finish schedule with custom company letterhead and terms
- Unlimited multi-job history analytics, custom local concrete plant PSI/short-load presets, and mix comparison matrix
- **Firebase AI Logic (`com.google.firebase:firebase-ai` -> `gemini-2.5-flash`):**
  Multimodal Photo-to-Pour Takeoff using Firebase AI Logic (gemini-2.5-flash): pick a photo of a handwritten job-site slab sketch or supplier ready-mix batch ticket via Android Photo Picker to extract dimensions, thickness, rebar spacing, and per-yard pricing into structured JSON pour items.
  *(Must support deterministic offline/CI preview fallback when `google-services.json` is absent in untrusted PR CI or device is offline, and live `Firebase.ai.generativeModel("gemini-2.5-flash")` when `google-services.json` is present!)*
- **Multi-Device Cloud Sync (Identity Platform Tenant + Named Firestore DB):**
  - Tenant-scoped `FirebaseAuth`: `FirebaseAuth.getInstance().apply { tenantId = BuildConfig.FIREBASE_TENANT_ID }` + Google Credential Manager sign-in (strictly optional in Settings/Sync — never block cold start!).
  - Named `FirebaseFirestore`: `FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)` syncing owner-scoped collections (`users/{uid}/concrete_projects`, `users/{uid}/concrete_projects/{projectId}/pour_elements`, `users/{uid}/supplier_presets`) under `/users/{uid}/records/<collection>/items/{docId}`, `/users/{uid}/backups/{docId}`, `/users/{uid}/preferences/{docId}`, and `/users/{uid}/ai_history/{docId}`.

## 5. Required Skills for This App's Dedicated Builder Chat
- `android-design-craft`
- `ui-ux-craft`
- `firebase-ai-logic-basics`
- `firebase-auth-basics`
- `firestore-rules-author`
- `android-qa-testing`
- `android-release-aso`
- `release-readiness-gate`

## 6. Mandatory Maestro KVM E2E Flows
- `.maestro/01-slab-rebar-calculation.yaml`
- `.maestro/02-sonotube-footing-takeoff.yaml`
- `.maestro/03-pro-pdf-pour-bid-export.yaml`
