---
name: android-liquid-glass-ui
description: Redesign, extend, or fix the Jetpack Compose Android UI of the my-library app in its Liquid Glass visual system. Use when working on Android glass components, liquid ring/drop or tab transitions, card-to-detail morphing, dynamic home screen and welcome video work, guest/login sheet flow, batch ISBN scanning, narrow-screen layout fixes, statistics chart collapsing, or UI-driven list sorting in this repository.
---

# Android Liquid Glass UI Refactor

## Overview

Guide the agent through evolving this app's Android Jetpack Compose UI without changing its business behavior. The app uses a custom Liquid Glass system rather than stock Material surfaces: translucent fills, specular rims, colored shadows, an aurora canvas background, liquid motion, and card-to-page morphing.

## Scope And Guardrails

- Preserve existing navigation stacks, ViewModels, repository calls, query semantics, strings, and content descriptions.
- Do not modify the Web frontend or logo assets unless explicitly asked.
- Do not commit or push unless explicitly requested.
- Keep changes scoped to the requested visual or behavioral surface; avoid unrelated refactors.
- Before finishing, restore the default debug build and run tests without a temporary `-PbaseUrl`.
- If a UI change depends on a server query parameter, verify the deployed backend contract, not only the client request.

## Repository Map

- Theme tokens: `android/app/src/main/java/top/dingfengbo/mylibrary/theme/`
  - `Color.kt`: `GlassPalette`, light/dark colors, accent ramp, status colors.
  - `Spacing.kt`: `Spacing`, `CardCornerRadius`, `MediumCornerRadius`, `OverlayCornerRadius`, `SheetCornerRadius`, `CardElevation`, `RaisedElevation`, `OverlayElevation`, `AppShapes`.
  - `Theme.kt`: transparent-background Material theme.
- Glass primitives: `ui/common/Glass.kt`
  - `glassSurface`, `liquidGlassSurface`, `GlassCard`, `GlassButton`, `GlassOutlinedButton`, `GlassIconButton`, `GlassTextField`, `GlassSegmentedControl`, `GlassSlidingTabs`, `GlassFilterChip`, `GlassNotice`, `GlassAlertDialog`, `GlassBottomSheet`, `LiquidGlassBackground`.
- Liquid motion: `ui/common/LiquidDrops.kt`
  - `rememberLiquidFlow`, `LiquidFlowBackdrop`, `LiquidPillFlowBackdrop`, `LiquidRingBackdrop`, `LiquidDiscBackdrop`.
- Menu motion: `ui/common/GlassMenu.kt` (`GlassMenuDialog`, cascading pills + highlight).
- Navigation and bars: `Navigation.kt`
  - `NavDisplay` transitions (`forwardMotion`, `backMotion`, `tabMotion`, `menuFanMotion`, `FanSlideIn`, `cardMorphMotion`), card morph hand-off, `LibraryBottomBar`.
- Card morph: `ui/books/CardMorph.kt`.
- Books UI: `ui/books/BookListScreen.kt`, `data/model/BookQuery.kt`, `data/BookRepository.kt`, `ui/books/BookListViewModel.kt`.
- Scanning: `ui/books/IsbnScanScreen.kt` (shared camera permission, `ManualEntry`, `ScanOverlay`, `BarcodePreview`, `ScanHintPill`), `ui/books/IsbnBatchScanScreen.kt`, `ui/books/IsbnBatchScanViewModel.kt`.
- Home: `ui/home/HomeScreen.kt`, `ui/home/FeatheredVideoView.kt` (`FeatheredWelcomeVideo`).
- Auth and background: `ui/auth/AuthScreen.kt` (`AuthSheetOverlay`), `data/BackgroundState.kt`, `data/net/AuthInterceptor.kt`.
- Stats: `ui/stats/StatsScreen.kt`.
- Backend sort: `backend/models/book.py`, `backend/routers/book.py`, `backend/spec/openapi.yaml`.

## Workflow

1. Read the current theme tokens and target screen before editing.
2. Reuse existing glass primitives and spacing tokens. Create a new primitive only when the pattern repeats or the interaction needs custom motion.
3. For visual redesigns:
   - Keep the full-screen `LiquidGlassBackground` behind transparent Scaffolds.
   - Prefer `glassSurface` for panels/cards and `liquidGlassSurface` for pills, selected tabs, and primary glass actions.
   - Use `CardCornerRadius` consistently for cards and morph origins.
   - Preserve loading, empty, error, dark-mode, and edge-to-edge states.
4. For motion work:
   - Define the start state, midpoint commit, end state, cancellation rule, timing, easing, and geometry constants.
   - Use `rememberLiquidFlow` for selection hand-offs; keep navigation/selection state driven by the back stack or existing state holder.
   - Ensure the animation cancels cleanly when selection changes externally or the composable leaves composition.
5. For a screen or feature that also needs backend data, define the wire contract first, update both server and client, add repository/ViewModel tests, then verify the deployed backend.
6. Run the build and tests, then verify the actual UI on the emulator. Take screenshots of stable states, not only mid-transition frames.
7. Clean up temporary emulator/backend processes and restore the default build.

## Design System Rules

- Compose cannot blur what is painted behind a composable; do not fake backdrop blur with `Modifier.blur` on a full-screen layer. Build the look from the aurora canvas, translucent gradient fill, rim, gloss, and soft shadow.
- Keep Material color roles tonal so stock components inherit the palette, and keep `background` transparent so Scaffolds pass through to the background.
- Use the spacing scale and shape/elevation tokens instead of one-off dp values; overlays use `OverlayCornerRadius`/`SheetCornerRadius` and `OverlayElevation`, raised cards use `RaisedElevation`.
- `LiquidGlassBackground` receives the resolved URL from `BackgroundState`: signed-in readers see their selected background, falling back to the backend-configured default; signed-out readers also see the configured default (背景 8 / `bg8`), never the previous account's picture. With no URL it falls back to the aurora/linear gradient.
- On narrow screens, prefer `weight(1f, fill = false)` for labels and avoid oversized trailing icons. Verify around 320dp width.
- Selected segmented tabs may expose a trailing indicator only for the selected option. Keep the indicator minimal and accessible via a localized content description. Segmented controls and sliding tabs suppress the gray press ripple (`indication = null`) and rely on accent highlight only.
- Charts with more than six entries should sort by count descending, show top six collapsed, and provide an expandable full list using `rememberSaveable`.
- UI copy must live in all three locales (`values`, `values-en`, `values-zh-rTW`). Wire-only prompts (for example the assistant's `"录入 <isbn>"` action message parsed by the backend) stay as named protocol constants, not localizable strings.

## Motion Recipes

### Bottom bar ring and quick actions

- Closed: the floating glass bar holds Home, Books, Plus and Mine with equal gaps (`gap = (contentWidth - tabWidth * 3 - plusWidth) / 5`); Home/Books/Mine are 48dp discs, Plus is 52dp.
- Tap Plus: a full frosted ring (`LiquidRingBackdrop`, no accent tint) grows around the Plus centre, and a frosted disc (`LiquidDiscBackdrop`, accented while open) sits under Plus.
- Open layout: Home and Books move toward the left edge, Mine moves to the right edge, and Plus moves to the exact midpoint between Books and Mine. The ring's outer radius is `ringInner + 38dp` clamped by the room between Books and Mine with `outerGap + ringToTabGap` clearance.
- Ring cutout: the bar's glass capsule is cut away with a circular `ClipOp.Difference` hole of `(ringOuterTarget + outerGap) * holeReveal`, so the ring sits in a hole with a small gap to the bar glass instead of layered on top.
- Side actions: scan, search and assistant sit on the ring's mid radius (`ringMid`) at left, right and top. They translate outward from Plus (`actionOffset = ringMid * progress.coerceIn(0f, 1.08f)`), fade in with `liquidSmooth(0.02f, 0.24f, settle)` and scale `0.35 + 0.65 * actionTravel`. Each is a clear glass disc until pressed (120ms accent tween, no ripple), and is clickable only when expanded; tapping collapses and triggers the action.
- Plus: spring `dampingRatio = 0.55f`, stiffness 90 opening / 120 closing; radius shrinks `26dp → 22dp` with `liquidSmooth(0.05f, 0.7f, settle)`; icon rotates `progress.coerceIn(0f, 1.05f) * 45°` and scales `plusRadius / 26f`; icon color lerps to `onAccent` with `highlight = liquidSmooth(0.04f, 0.6f, settle)`.
- Geometry constants: `outerMargin = 4dp`, `tabGap = 6dp`, `innerGap = 3dp`, `outerGap = 3dp`, `ringToTabGap = 3dp`, `ringInnerFinal = 22dp + innerGap`, `sideSize = min(30dp, ringThickness - 4dp).coerceAtLeast(22dp)`, `QuickActionOverhang = 64dp`, `QuickActionLift = 22dp`.
- Collapsing is tied to `selectedRoot`: stepping away and returning starts closed. Choosing a tab or leaving the root collapses the ring.

### Selection flow

- `rememberLiquidFlow` commits selection at the midpoint of the liquid travel so page transitions and the drop feel like one gesture.
- External selection changes cancel an in-flight flow.
- Keep segmented controls faster than bottom bar flows (tab 384ms, segmented 300ms).

### Card-to-detail morph

- Capture `CardMorphOrigin` with root-coordinate bounds, corner radius, layout type, card data, and optional extras.
- Render the detail content inside `CardMorphContainer`; animate translate, scale, clip radius, backdrop replica, and alpha in one progress value.
- Keep `NavDisplay` scenes still during morph; hide the bottom bar while morphing.
- The back stack remains the source of truth; start leaving on pop and finish cleanup in disposal, not a timer.
- On reverse navigation, shrink back into the original card position before restoring the grid.

### Page transitions and long-press menu

- Forward/tab moves: `ScreenMotionMillis = 520`, `FadeMotionMillis = 340`; new page slides in fully while old page steps aside by a quarter; fade is shorter than slide.
- Back mirrors the forward motion.
- Scanner (`IsbnScan`, `IsbnBatchScan`) rises vertically because it is a task rather than a lateral destination.
- Books long-press menu: `MenuEnterMillis = 260` cascade with `MenuEnterStaggerMillis = 34`, `MenuHighlightMillis = 110`, `MenuExitMillis = 240`, `MenuWidth = 216dp`, `MenuSlideDistance = 44dp`. Selecting highlights, calls `onSelect`, then fades out; there is no liquid travel drop.
- Model pages opened from that menu use `menuFanMotion()`: the old page fades and scales out in `MenuFadeMillis = 320`, while `FanSlideIn` brings the new page in over `MenuPageMillis = 880` around a bottom-end pivot (`rotationZ` 12°, `translationX` 18% width, `translationY` 5% height, scale 0.94→1). Clear `menuFadeTarget` after `MenuPageMillis + 120`.
- Closing the assistant fades the whole overlay over `AssistantCloseFadeMillis = 750` before hiding and clearing its store.
- Check previously added motion requirements after every fix to prevent regressions.

### Home, auth and background

- Home is offline-first: local time refresh, greetings per time slot, daily quote (`floorMod(dayOfYear, 4)`), and a 520ms entrance fade/rise.
- `FeatheredWelcomeVideo` loops `R.raw.welcome` in a 16:9 `FeatheredVideoView` whose rounded-rect alpha mask feathers the edges into the page; it pauses on `ON_PAUSE`, resumes on `ON_RESUME`, and keeps audio on. `HomeAmbientGlow` adds three slow 14s light blooms.
- Signed-out home shows a centered 200dp `GlassOutlinedButton` login action; tapping it slides up `AuthSheetOverlay` (scrim fade + bottom sheet slide, strong glass with rounded top corners `SheetCornerRadius`, `OverlayElevation`). Signed-in home hides the login button and has no extra "open library" button.
- Background choice follows `BackgroundState`: signed-in personal selection or configured default; signed-out configured default (背景 8); sign-out drops the previous account's picture immediately and falls back to default. `AuthInterceptor` allows `/api/backgrounds` without a token but keeps `/api/backgrounds/me` authenticated.

## Cross-Layer Feature Rule

For a UI control backed by an API parameter:

1. Define server defaults and accepted enum values.
2. Apply them to all relevant endpoints, not just the main one.
3. Update OpenAPI/spec, generated client surface, repository mapping, ViewModel state, and UI.
4. Add MockWebServer tests asserting exact query key/value pairs and ViewModel toggle behavior.
5. Verify the running/deployed backend supports the new parameter via its OpenAPI document or a real request. If not, report the deployment prerequisite instead of assuming the client is broken.
6. For sort controls, define field defaults explicitly (title ascending, created time descending, series ascending), toggle only on re-selecting the current field, and reset to the field default when switching fields.

## Prompt Patterns

### Global restyle

```text
Redesign <area> in the app's existing Liquid Glass system. Preserve all behavior,
navigation, data, strings, and semantics. Reuse GlassPalette/Spacing/Glass*
primitives; only add new primitives for repeated patterns or custom motion.
Verify light/dark, narrow 320dp, and key states on the emulator.
```

### Motion specification

```text
Implement <interaction>. Start state: <...>. End state: <...>.
At 50% of the flow, <commit/switch>; before that, <preview state>.
Geometry: <radii/distance/stretch/blend>. Timing: <ms/easing/spring>.
Cancel when <external change>. Do not lose previously requested interactions.
```

### Screen or layout fix

```text
Update <screen> using existing glass primitives. Keep all interactions and
semantics. Handle loading/empty/error, dark theme, and <=320dp width without
truncation or overlap. Verify with screenshots in stable states.
```

### Cross-layer bug

```text
<Control> appears to work but <observable result> does not change.
Check the client state, emitted request parameters, backend contract, and
deployed server version in that order. Add/adjust tests for the wire contract
and state transition, then verify real returned data.
```

## Verification Gate

Run backend tests when backend code changed:

```bash
cd backend && pytest tests/test_book_sort.py -q
```

Build and test Android with Java 21:

```bash
JAVA_HOME=/home/wenzhi/toolchain/jdk-21.0.12.1+1 ./android/gradlew \
  -p android assembleDebug testDebugUnitTest --console=plain
```

For UI verification:

1. Build with `-PbaseUrl=http://10.0.2.2/my-library` only for local-backend testing.
2. Boot AVD `mylib36` headlessly with SwiftShader if needed.
3. Set density to 540 to approximate a 320dp-wide viewport.
4. Use `adb shell uiautomator dump` for real click bounds; screenshots can be scaled.
5. Capture stable screenshots after transitions complete.
6. Stop emulator and temporary backend tasks, remove temporary screenshots.
7. Rebuild without `-PbaseUrl` and confirm `BuildConfig.BASE_URL` is back to production.

## Resources

- `references/design-system.md`: palette values, component inventory, file map, and glass/liquid surface rules.
- `references/motion-recipes.md`: bottom-bar layout equations, liquid geometry, timing constants, transition specs, and card morph state machine.
- `references/verification.md`: emulator commands, narrow-screen checks, local backend proxy workaround, API contract checks, cleanup and regression checklist.
