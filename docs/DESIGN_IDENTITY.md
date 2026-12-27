# SlabYard (`com.northfield.slabyard`) — Design Identity

## 1. Visual Archetype & Brand Mood
- **Archetype:** Brutalist Sun-Glare Concrete Ledger
- **Mood:** Job-site clipboard meets architectural structural sheet — high-contrast matte aggregate surfaces, crisp 1dp ledger hairlines, safety burnt-orange primary actions, blueprint cobalt rebar vectors, zero decorative gradients, zero ads, and zero modal friction.
- **Navigation Paradigm:** **Split-Pane Field Clipboard**
  - On compact phones (`< 600dp` width): Sticky top **Field Dispatch Banner** (live `yd³`, ready-mix truck count, 80-lb bag count, Pour Timer trigger, and Share/Export trigger) paired with an ergonomic bottom navigation bar (`Takeoff`, `Ledger`, `Mix & AI`, `Sync & Pro`) and an inline **Gloved Feet-Inch-Fraction Keypad** sheet for zero-typo job-site input.
  - On tablets & landscape (`>= 600dp` width): True side-by-side **Split-Pane Field Clipboard** — left pane (`54%`) houses geometry controls, shape selector, and gloved numeric inputs; right pane (`46%`) anchors the live `MonolithicSlabRebarCanvas`, ASTM rebar schedule, and ready-mix truck split ledger simultaneously.

## 2. Verified WCAG AA Color System (`>= 4.5:1` Text Contrast)
- **Light Theme (Sun-Glare Concrete Ledger):**
  - `background` / `surface`: `#F4F5F6`
  - `surfaceContainer`: `#FFFFFF` · `surfaceContainerHigh`: `#E8EAEE` · `surfaceVariant`: `#DDE1E6`
  - `onBackground` / `onSurface`: `#121417` (~16.5:1 contrast on `#F4F5F6`)
  - `onSurfaceVariant`: `#424852` (~8.5:1 contrast on `#F4F5F6`)
  - `primary`: `#B84512` (High-visibility Safety Burnt Orange; `#FFFFFF` on `#B84512` = **5.36:1**)
  - `onPrimary`: `#FFFFFF`
  - `primaryContainer`: `#FFE5D8` · `onPrimaryContainer`: `#4A1700` (~12.4:1)
  - `secondary`: `#2F6FED` (Structural Blueprint Cobalt; `#FFFFFF` on `#2F6FED` = **4.60:1**)
  - `onSecondary`: `#FFFFFF`
  - `secondaryContainer`: `#DCE7FF` · `onSecondaryContainer`: `#0B2A6F` (~11.8:1)
  - `outline`: `#6B7280` · `outlineVariant`: `#C7CDD6`
  - `error`: `#B91C1C` · `onError`: `#FFFFFF` (~6.4:1)
  - Brand Graphic Accent Token (`BrandSafetyOrange`): `#D95D24` (used for icons, canvas haunch fills, and visual indicators paired with `#121417` text/labels).
- **Dark Theme (Night Pour / Floodlight Ledger):**
  - `background` / `surface`: `#121417`
  - `surfaceContainer`: `#1B1F24` · `surfaceContainerHigh`: `#242A32` · `surfaceVariant`: `#2C333D`
  - `onBackground` / `onSurface`: `#F4F5F6` (~16.5:1 on `#121417`)
  - `onSurfaceVariant`: `#B6BEC9` (~9.2:1 on `#121417`)
  - `primary`: `#F07B42` (`#121417` on `#F07B42` = **6.8:1**) · `onPrimary`: `#121417`
  - `primaryContainer`: `#5A2207` · `onPrimaryContainer`: `#FFDCCF`
  - `secondary`: `#7CA8FF` (`#121417` on `#7CA8FF` = **7.6:1**) · `onSecondary`: `#121417`
  - `secondaryContainer`: `#173473` · `onSecondaryContainer`: `#DCE7FF`
  - `outline`: `#8C96A5` · `outlineVariant`: `#37404C`
- **Material You Dynamic Color:** Optional toggle in Settings (default `false` so SlabYard's sun-glare brutalist palette is unmistakable on first launch).

## 3. Expressive Typography Pairing
- **Display & UI Headers:** `Space Grotesk` (`Regular`, `Medium`, `Bold`) — geometric architectural character with wide aperture for outdoor legibility.
- **Metrics, Dimensions, Yards & Currency:** `JetBrains Mono` (`Regular`, `Medium`) with `fontFeatureSettings = "tnum"` on every cubic-yard total, truck split, rebar count, bag equivalent, and dollar amount so live updates never jitter horizontally.
- **Font Scale Resilience:** All cards, action bars, and split panes use `Modifier.widthIn` + `FlowRow` / adaptive `Column` stacking and `Spacer` avoidance so `150%` system `fontScale` renders with zero truncation or overlapping controls.

## 4. Signature Interactive Compose `Canvas` Control
- **`MonolithicSlabRebarCanvas`**:
  - Draws a scaled structural cross-section (or Sonotube pier elevation / strip trench section) with aggregate gravel sub-base hatching, vapor barrier line, thickened perimeter haunch with 45-degree chamfer, concrete cover clearances, and blueprint-blue rebar mat nodes & continuous footing bars.
  - **Interactive Gestures:** Dragging vertically adjusts slab thickness (`4"–12"`); dragging horizontally adjusts thickened haunch width (`12"–24"`) or Sonotube pier diameter (`8"–36"`), firing subtle `HapticFeedbackType.TextHandleMove` ticks and dynamically recalculating cubic yards, rebar counts, ASTM lap splices, and ready-mix truck load splits in real time. Paired with accessible `48.dp` stepper controls directly beneath the canvas.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget (`SlabYardGlanceWidget`)**: Live summary of the active job's total cubic yards (`yd³`), ready-mix truck dispatch count, waste factor, and a one-tap **Pour Timer** launch button.
2. **Pour-Schedule Timer Notification (`PourTimerNotificationHelper`)**: Tracks truck dispatch intervals and concrete initial-set countdown with quick notification actions (`+15m Check`, `Next Truck`, `Complete`).
3. **Static App Shortcuts (`shortcuts.xml`)**: Direct launch into `New Slab Pour`, `Sonotube Piers`, and `Bid Ledger`.
