---
name: android-liquid-glass-ui
description: Redesign, extend, or fix the Jetpack Compose Android UI of the my-library app in its Liquid Glass visual system. Use when working on Android glass components, liquid drop or tab transitions, card-to-detail morphing, dynamic home screen work, narrow-screen layout fixes, statistics chart collapsing, or UI-driven list sorting in this repository.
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
  - `Spacing.kt`: `Spacing`, `CardCornerRadius`, `MediumCornerRadius`, `AppShapes`.
  - `Theme.kt`: transparent-background Material theme.
- Glass primitives: `ui/common/Glass.kt`
  - `glassSurface`, `liquidGlassSurface`, `GlassCard`, `GlassButton`, `GlassTextField`, `GlassSegmentedControl`, `GlassFilterChip`, dialogs, sheets, background.
- Liquid motion: `ui/common/LiquidDrops.kt`
  - `rememberLiquidFlow`, `LiquidDropBackdrop`, `LiquidFlowBackdrop`, `LiquidPillFlowBackdrop`.
- Navigation and bars: `Navigation.kt`
  - `NavDisplay` transitions, card morph hand-off, `LibraryBottomBar`.
- Card morph: `ui/books/CardMorph.kt`.
- Books UI: `ui/books/BookListScreen.kt`, `data/model/BookQuery.kt`, `data/BookRepository.kt`, `ui/books/BookListViewModel.kt`.
- Home: `ui/home/HomeScreen.kt`.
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
- Use the spacing scale instead of one-off dp values.
- On narrow screens, prefer `weight(1f, fill = false)` for labels and avoid oversized trailing icons. Verify around 320dp width.
- Selected segmented tabs may expose a trailing indicator only for the selected option. Keep the indicator minimal and accessible via a localized content description.
- Charts with more than six entries should sort by count descending, show top six collapsed, and provide an expandable full list using `rememberSaveable`.

## Motion Recipes

### Liquid plus and bottom bar

- Model the plus and side droplets as one smooth-min liquid body; animate droplet distance, radii, stretch, and blend radius together.
- Closed: equal gaps for all tab icons.
- Expanded: distribute all six discs with equal gaps and push outer tabs outward; guarantee no touching on compact widths.
- Spring expansion with `dampingRatio ≈ 0.55`; rotate the plus icon to 45° and scale it with the shrinking plus body.
- Side actions must remain clickable only after they have separated.

### Selection flow

- `rememberLiquidFlow` commits selection at the midpoint of the liquid travel so page transitions and the drop feel like one gesture.
- External selection changes cancel an in-flight flow.
- Keep top segmented controls faster than bottom bar flows.

### Card-to-detail morph

- Capture `CardMorphOrigin` with root-coordinate bounds, corner radius, layout type, card data, and optional extras.
- Render the detail content inside `CardMorphContainer`; animate translate, scale, clip radius, backdrop replica, and alpha in one progress value.
- Keep `NavDisplay` scenes still during morph; hide the bottom bar while morphing.
- The back stack remains the source of truth; start leaving on pop and finish cleanup in disposal, not a timer.
- On reverse navigation, shrink back into the original card position before restoring the grid.

### Page transitions

- Forward/tab moves: new page slides in fully while old page steps aside by a quarter; fade is shorter than slide.
- Back mirrors the forward motion.
- Scanner rises vertically because it is a task rather than a lateral destination.
- Check previously added motion requirements after every fix to prevent regressions.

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
