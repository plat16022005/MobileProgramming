# Nihonlish Android UI & Engineering Standards

These rules apply to all Jetpack Compose screens, dialogs, components, themes, and features under `D:\MobileProgramming`.

## 1. Multi-Style & Dual-Theme UI Kit (Mandatory)

Nihonlish supports **8 structural UI styles** (`NihonlishUiStyle`: `CLASSIC`, `PLAYFUL_3D`, `WASHI_EDITORIAL`, `SHOJI_GLASS`, `MANGA_INK`, `ZEN_MINIMAL`, `WAGASHI_SOFT`, `SHIBUYA_NEON`) across **2 live color themes** (**Giấy Washi** light / **Đêm Kyoto** dark), totaling 16 combinations. Build every new screen **once** using the shared kit so all styles and themes work automatically:

- **Reactive theme tokens (`com.group02.mobile.ui.theme.*` / `Color.kt`)**:
  - Always read colors from `Color.kt` (`InkBlack`, `InkDark`, `InkMedium`, `InkLight`, `CardBorder`, `TextPrimary`, `TextSecondary`, `TextHint`, `NihonRed`, `NihonRedLight`, `GoldAccent`, `SakuraPink`, `AizomeIndigo`, `SuccessGreen`, `WarningOrange`, `ErrorRed`, `OnAccent`, `OnAccentLight`, `HeroGradientStart`, `HeroGradientMid`).
  - Never hardcode hex colors for backgrounds, surfaces, borders, or body text (only use fixed colors for intentional photo scrims or game/boss artwork).
  - Never store reactive `Color.kt` tokens in top-level `val` lists, maps, or objects. Compute them inside `@Composable` or helper functions so live Light/Dark switching recomposes cleanly.
  - `InkBlack` and `InkDark` automatically become translucent when a wallpaper (`NihonlishThemeState.hasActiveWallpaper`) is active; use `InkBlackSolid` / `InkDarkSolid` for opaque root backing, search boxes, bars, or modal overlays that must stay crisp over vivid photos.
  - To stay wallpaper-proof across any user photo: never place bare section headings or form inputs directly on `InkBlack` — wrap forms in `NihonStyleCard`, use `NihonStyleSectionHeader` (auto-adds frosted surface when wallpaper is active), and use opaque `InkDarkSolid` or `InkMedium` inside `OutlinedTextField` with top labels instead of floating cutout labels.
  - Some files use explicit imports instead of `import com.group02.mobile.ui.theme.*`; verify `OnAccent`, `OnAccentLight`, `HeroGradientStart`, and `NihonlishThemeState` are imported when referenced.

- **Style-aware UI primitives (`com.group02.mobile.ui.components.*` / `NihonlishStyleComponents.kt`)**:
  - Prefer these primitives instead of raw Material `Card`, content `Surface`, `Button`, `OutlinedButton`, or `LinearProgressIndicator`:
    - `NihonStyleCard(modifier, containerColor, borderColor, accentStripeColor, ledgeColor, large, onClick, content)` — auto-renders subtle rounded card (`CLASSIC`), thick-bordered 3D card with press-down ledge (`PLAYFUL_3D`), or sharp editorial card with `drawBehind` left accent bar (`WASHI_EDITORIAL`).
    - `NihonStyleButton(onClick, modifier, containerColor, contentColor, border, enabled, contentPadding, content)` — auto-renders rounded button (`CLASSIC`), press-down 3D button with top highlight (`PLAYFUL_3D`), or sharp bordered stamp button (`WASHI_EDITORIAL`).
    - `NihonStyleOutlinedButton(onClick, modifier, borderColor, contentColor, containerColor, enabled, contentPadding, content)`
    - `NihonStyleProgressBar(progress, modifier, color, trackColor)` — auto-renders 6dp bar (`CLASSIC`), 12dp glossy pill bar (`PLAYFUL_3D`), or razor-thin 3dp square rule (`WASHI_EDITORIAL`).
    - `NihonStyleSectionHeader(title, jpCaption, trailing, modifier)` — auto-renders bold title (`CLASSIC`), pill-accented title (`PLAYFUL_3D`), or Hanko stamp + horizontal divider rule (`WASHI_EDITORIAL`).
    - `NihonStyleBadge(text, accent, modifier)` — auto-renders style-matched status/rank chips.
    - `NihonStyleTopBar(title, onNavigateBack, jpCaption, containerColor, actions, titleContent)` — edge-to-edge top navbar (never add `.statusBarsPadding()` outside it) matching all 8 styles.
    - `NihonStyleIconButton(onClick, modifier, containerColor, size, content)` — icon action buttons across all 8 styles.
    - `NihonStyleSwitch(checked, onCheckedChange, modifier, checkedColor)` — toggle switches across all 8 styles.
    - `NihonStyleFilterChip(selected, onClick, label, modifier, accent, badgeCount, leadingIcon)` — filter, sort, level, and option chips across all 8 styles.
    - `NihonStyleSearchField(value, onValueChange, onSearch, placeholder, modifier, accent, isLoading)` — submit-only opaque wallpaper-proof search bar wrapped in `NihonStyleCard`.
    - `NihonStyleTabBar(tabs, selectedIndex, onSelectTab, modifier, scrollable)` + `NihonTabItem` — segmented tabs and script switchers across all 8 styles.
    - `nihonStyleCornerRadius(large)` / `nihonStyleShape(large)` / `nihonStyleAvatarShape()` / `nihonStyleIconShape()` / `nihonStyleChipShape()` — use for inner thumbnails, avatars, badges, and custom image frames so radii stay coherent across all 8 styles.

- **When to branch directly on `NihonlishThemeState.uiStyle`**:
  - Only branch explicitly when intentionally changing **layout geometry** (e.g., 2×2 grid in `CLASSIC`/`PLAYFUL_3D` vs vertical book-index list with hairline dividers in `WASHI_EDITORIAL`) or custom chrome (bottom navigation bar, avatar/streak badge shapes).
  - For normal cards, lists, forms, dialogs, and buttons, do **not** duplicate screens per style — just compose with `NihonStyle...`.

- **Layout & Compose safety**:
  - For flip cards, apply `Modifier.graphicsLayer { rotationY = ...; cameraDistance = ... }` directly to the `modifier` passed into `NihonStyleCard`.
  - Do not use `IntrinsicSize.Min` + `fillMaxHeight()` inside lazy lists for editorial accent stripes; rely on `NihonStyleCard`'s `accentStripeColor` (implemented with `drawBehind`).
  - Never place `.statusBarsPadding()` above a `CenterAlignedTopAppBar` (let `TopAppBar` extend edge-to-edge behind the status bar) and keep `MainScreen`'s `Scaffold` `contentWindowInsets = WindowInsets(0, 0, 0, 0)` so tab headers cover up to `y = 0` with zero top gap or double padding.
  - Keep rows and 3-column preview cards compact for `360dp` phones (`weight(1f)`, `maxLines = 1`, `overflow = TextOverflow.Ellipsis`).

- **Adding a new `NihonlishUiStyle` preset in the future**:
  - Update only these 3 central files (existing screens adapt automatically):
    1. `app/src/main/java/com/group02/mobile/ui/theme/Color.kt` (`NihonlishUiStyle` enum)
    2. `app/src/main/java/com/group02/mobile/ui/components/NihonlishStyleComponents.kt` (all `NihonStyle...` primitives + `UiStyleMiniPreview`)
    3. `app/src/main/java/com/group02/mobile/ui/screens/MainScreen.kt` (`NihonStyleBottomBar`)

## 2. Audio & Media Standards

- Route all sound effects (`SoundEffectManager`) and Japanese TTS (`TtsManager`) through Media audio (`AudioAttributes.USAGE_MEDIA` / `AudioManager.STREAM_MUSIC`), never System or Notification streams.

## 3. Data, Firestore & Backend Guardrails

- Prefer local offline SQLite (`nihonlish_content.db`) and existing ViewModel state instead of adding redundant Firestore reads when opening a screen.
- Keep gold/rewards, achievements, and exercise-only streaks server-authoritative via `NihonlishBackendClient`. Never bypass backend validation or write reward/streak fields directly from the client.

## 4. Mandatory Verification

- After editing Kotlin/Compose code, compile and confirm zero errors:
  - `D:\MobileProgramming\gradlew.bat -p D:\MobileProgramming :app:compileDebugKotlin --no-daemon`
  - Expect `BUILD SUCCESSFUL` with 0 compilation errors.
- Do **not** build release APKs unless the user explicitly asks for one.
