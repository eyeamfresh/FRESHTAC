# Project Log

## 2026-11-30
**Goal:** Design Wi-Fi AP mode system for Android-controlled 6-relay vehicle board.
**Architectural Decisions & Why:** ESP32 as Wi-Fi Access Point (192.168.4.1) for direct phone-to-board control; avoids need for phone hotspot config and internet dependency. Simple HTTP endpoints for relay on/off. Android app manually connects to ESP32 AP due to Android 10+ restrictions on programmatic Wi-Fi connections to captive/no-internet networks.
**Files Changed:** Created `.opencode/MEMORY.md`, `docs/PROJECT_LOG.md`.
**Known Issues:** Android 10+ restrictions on programmatic Wi-Fi connection to networks without internet; user must manually join "RelayBoard" AP in system Settings. Relay amp rating and coil voltage not yet verified against physical board.

## 2026-11-30
**Goal:** Design Android app UI matching XKGLOW reference image and wire HTTP control to ESP32.
**Architectural Decisions & Why:** Dark Material theme with 2x4 GridLayout of CardView relay buttons (6 relay-mapped + 2 navigation arrows), right-side voltage/current/temp metrics panel, bottom navigation bar. Each relay card toggles via HTTP GET to ESP32 at `192.168.4.1/relay?r=<index>&a=<on|off>`. Selected state uses green 3dp stroke border and green icon/text tint. Coroutines used for network to avoid blocking UI.
**Files Changed:** `app/src/main/res/layout/activity_main.xml`, `app/src/main/res/values/colors.xml`, `app/src/main/res/values/styles.xml`, `app/src/main/res/values/strings.xml`, `app/src/main/res/menu/bottom_nav_menu.xml`, vector drawables (ic_wifi, ic_menu, ic_roof, ic_hood, ic_headlights, ic_rock, ic_strobe, ic_control, ic_customize, ic_circle), `app/src/main/java/com/example/relaycontroller/MainActivity.kt`, `AndroidManifest.xml`, project-level `build.gradle`, `settings.gradle`, `app/build.gradle`.
**Known Issues:** Vector drawables are simplified placeholders—replace with final branded icons. `android:usesCleartextTraffic="true"` is needed for plain HTTP to ESP32 (no HTTPS). App does not yet auto-connect to Wi-Fi AP; user must join manually in Settings.

## 2026-11-30
**Goal:** Complete end-to-end app design with FRESHTAC branding, debug mode, ESP32 firmware, and telemetry (voltage/temp/elevation) for debugging without physical board.
**Architectural Decisions & Why:** Renamed app to "FRESHTAC" across all files. Added dark-themed 2x4 relay grid matching XKGLOW reference aesthetic with green selected-state borders. Added right-side metrics panel (voltage, outside temp, elevation). Added debug mode toggle (top-right) allowing custom ESP32 IP input without recompiling. ESP32 firmware serves `/relay`, `/telemetry` (JSON), `/status` endpoints on Wi-Fi AP at 192.168.4.1. Telemetry reads voltage from ADC pin 34 (via divider), temp from ADC pin 35, elevation placeholder (0 until GPS/barometric added). Android app polls telemetry every 5s when connected, parses simple JSON without Gson dependency.
**Files Changed:** `AndroidManifest.xml` (theme fix, cleartext traffic), `app/src/main/res/layout/activity_main.xml` (full redesign with debug overlay), `app/src/main/res/values/strings.xml` (FRESHTAC name, debug/conn strings), `app/src/main/res/values/styles.xml` (Theme.FRESHTAC), `app/src/main/res/drawable/ic_aux.xml` (new), `app/src/main/java/com/example/relaycontroller/MainActivity.kt` (complete rewrite: debug mode, IP dialog, telemetry polling, JSON parsing, card visuals), `app/proguard-rules.pro` (new), `esp32_firmware/RelayController.ino` (new complete firmware).
**Known Issues:** Vector drawables are simplified placeholders. Elevation reads 0.0 until GPS/barometric sensor added to ESP32. Android SDK/Gradle not installed in this environment—APK not compiled; verify build in Android Studio. Temperature reading is a placeholder linear map—calibrate for actual sensor.

## 2026-11-30
**Goal:** Add theme system (8 themes), per-button customization (color, trigger type, tap/hold/double-tap gestures), and CustomizeActivity.
**Architectural Decisions & Why:** Created `ThemeManager` with 8 themes (Dark Midnight, Neon Cyber, Ocean Deep, Forest Green, Sunset Orange, Royal Purple, Steel Blue, Carbon Gray) stored in SharedPreferences and applied via `setTheme()` before `setContentView()`. Created `RelayConfig` data model with trigger types (TOGGLE/MOMENTARY/STROBE) and per-gesture actions (tap/hold/double-tap). Added `CustomizeActivity` with RecyclerView for per-relay configuration: color picker, trigger dropdown, gesture action dropdowns, rename. Gesture detection via `GestureDetector` on each CardView handles single tap, long press, and double tap independently. Strobe logic runs in coroutines with 200ms on/off cycle. All configs persisted to SharedPreferences as JSON.
**Files Changed:** `app/src/main/java/com/example/relaycontroller/model/RelayConfig.kt` (new), `app/src/main/java/com/example/relaycontroller/model/ThemeManager.kt` (new), `app/src/main/java/com/example/relaycontroller/MainActivity.kt` (rewrite: theme apply, gesture detection, strobe, per-relay configs), `app/src/main/java/com/example/relaycontroller/CustomizeActivity.kt` (new), `app/src/main/res/layout/activity_customize.xml` (new), `app/src/main/res/layout/item_relay_config.xml` (new), `app/src/main/res/layout/dialog_color_picker.xml` (new), `app/src/main/res/layout/item_color_swatch.xml` (new), `app/src/main/res/drawable/bg_setting_button.xml` (new), `app/src/main/res/values/styles.xml` (8 theme variants + base), `app/src/main/res/values/attrs.xml` (new theme attributes), `app/src/main/res/values/colors.xml` (preset colors), `AndroidManifest.xml` (added CustomizeActivity), `app/build.gradle` (added RecyclerView dependency).
**Known Issues:** `showThemeSelector()` in MainActivity is defined but not wired to a UI trigger—use CustomizeActivity's Theme button instead. APK not compiled (no Android SDK/Gradle in this environment). Strobe runs at fixed 200ms interval—no user-configurable speed yet. MOMENTARY trigger type defined in model but not yet implemented in gesture handler (treated as toggle).

## 2026-11-30
**Goal:** Update gesture scheme: hold=edit button properties, tap=execute mode based on trigger type, double tap=turn off. Build interactive browser preview.
**Architectural Decisions & Why:** Simplified gesture model removes per-gesture-action configuration (tap/hold/double-tap actions) in favor of fixed behaviors: short tap executes the relay's trigger type (TOGGLE/MOMENTARY/STROBE), long press opens the relay editor to customize that specific button's color/trigger/name, double tap turns the relay off. Built interactive HTML/CSS/JS preview at `preview/` that mirrors the Android app exactly — includes all 8 themes, per-button color/trigger editing, gesture simulation, telemetry simulation, and ESP32 command simulation. Updated Android MainActivity.kt to match: `executeRelayMode()` handles trigger-type-based execution, `turnRelayOff()` for double-tap, `openRelayEditor()` launches CustomizeActivity with the relay index.
**Files Changed:** `preview/app.js` (rewrote setupCardListeners, added executeRelayMode/turnRelayOff/openRelayEditor/saveRelayEdit/updateColorPreview), `preview/index.html` (unchanged), `preview/style.css` (unchanged), `app/src/main/java/com/example/relaycontroller/MainActivity.kt` (rewrote RelayGestureListener, removed handleGesture, added executeRelayMode/turnRelayOff/openRelayEditor).
**Known Issues:** CustomizeActivity gesture action dropdowns (tap/hold/double-tap) are now vestigial — the fixed gesture scheme overrides them. MOMENTARY trigger auto-off timing is 300ms fixed. No way to pass the EDIT_RELAY relay index to CustomizeActivity for pre-selection yet.

## 2026-11-30
**Goal:** Add icon selection system — users can choose from 50+ icons per relay button based on the reference 8-gang switch panel image.
**Architectural Decisions & Why:** Created `iconLibrary` with 50+ SVG icon definitions matching the reference image labels (LIGHT BAR, STROBE, SIREN, CAMERA, FUEL, WINCH, GPS, HORN, etc.). Each relay config now stores an `icon` property. Icon picker added to relay editor modal (accessed via hold gesture) — scrollable 6-column grid with visual selection state. Icons render 2x bigger (88px×64px) and light up with the button's glow color when ON. Updated `renderIcons()` to use `iconLibrary` lookup, `renderMain()` to use `config.name`/`config.icon`, `saveRelayEdit()` to persist icon choice, and `renderIcons()` to re-render after save.
**Files Changed:** `preview/app.js` (added iconLibrary, icon property to configs, updated renderIcons/renderMain/openRelayEditor/saveRelayEdit, added selectIcon), `preview/style.css` (added .icon-grid, .icon-chip, .icon-chip.selected styles).
**Known Issues:** CustomizeActivity gesture action dropdowns are vestigial under the fixed gesture scheme. Android MainActivity.kt not yet updated with icon support — icon picker only exists in web preview.

## 2026-11-30
**Goal:** Replace hand-drawn SVG icons with real icons extracted from user's screenshot image using Python/Pillow.
**Architectural Decisions & Why:** Loaded `pictures/Screenshot 2026-11-30 233426.png` (590x403, 10x4 icon grid). Used numpy to detect grid structure (row separators at y=0,100,200,300,400; 10 columns). Extracted 40 individual icon PNGs by cropping each cell's icon region (above text labels). Created `icon_library.js` mapping icon names to relative PNG paths. Updated app.js to render `` tags instead of inline SVG paths. Updated icon picker in relay editor to show real images with labels.
**Files Changed:** `preview/icon_library.js` (new, 40 icon entries), `preview/app.js` (removed inline SVG icons, updated renderIcons to use  tags, updated icon picker in openRelayEditor), `preview/style.css` (updated .icon-chip styles for img elements), `preview/index.html` (added icon_library.js script tag), `pictures/icons/*.png` (40 extracted icon files), `pictures/generate_icons.py` (extraction script).
**Known Issues:** Android MainActivity.kt not yet updated with icon support — icon picker only exists in web preview. CustomizeActivity gesture action dropdowns are vestigial under the fixed gesture scheme.

## 2026-11-30
**Goal:** Fix bugs: button name not updating on save, icon not applying on save. Add settings gear, top bar auto-hide, and app launching.
**Architectural Decisions & Why:** Fixed `saveRelayEdit()` to also update the card label textContent after saving name. Added `settings-gear` div replacing debug toggle + customize nav item — opens Settings modal with ESP32 IP, Debug Mode toggle, Theme selector. Added `topBarVisible` state with 3-second bootup delay then auto-hide; shows again when Settings modal opens. Added `LAUNCH_APP` trigger type with `launchApp` package name field in relay editor — tapping button launches external app via intent URL scheme. Added `toggleLaunchAppInput()` to show/hide package name field based on trigger selection. Replaced SVG gear icon with real image from `pictures/714e97768dbe51616c88e333b06b50d7.jpg`.
**Files Changed:** `preview/app.js` (added topBarVisible state, settings gear with real image, settings modal, launch app support, label text update in saveRelayEdit), `preview/style.css` (added .top-bar.hidden, .settings-gear styles), `preview/icon_library.js` (updated file paths with ../ prefix).
**Known Issues:** Android MainActivity.kt not yet updated with any of these features — all only exist in web preview. LAUNCH_APP uses Android intent URL scheme which won't work in browser preview (shows toast instead).

## 2026-12-01
**Goal:** Fix app layout not fully visible on browser screen.
**Architectural Decisions & Why:** Changed body overflow from hidden to auto to allow scrolling on small screens. Changed main-content overflow from hidden to auto. Added responsive media queries: at max-width 600px, hide metrics panel and shrink relay grid cards; at max-width 400px, reduce to 2 columns with smaller icons and text. Used `auto-fit` with `minmax()` on GridLayout so columns adapt to available screen width. Added `min-width: 0` to main-content to prevent flex overflow.
**Files Changed:** `preview/style.css` (body overflow, main-content overflow, relay-grid auto-fit, new media queries at bottom).
**Known Issues:** None.

## 2026-12-01
**Goal:** Add buttons 7 and 8 (relays 7 and 8) to the app.
**Architectural Decisions & Why:** Expanded relayStates and strobeActive arrays from 6 to 8 entries. Added two new relay configs (AUX 2 with red color, AUX 3 with white color) with default icons and trigger types. All existing logic (tap/hold/double-tap, telemetry, strobe, launch app) automatically applies to the new relays since they use array-indexed state.
**Files Changed:** `preview/app.js` (expanded relayStates, strobeActive, and configs arrays from 6 to 8 entries).
**Known Issues:** None.

## 2026-12-01
**Goal:** Add metric/imperial unit selection to settings.
**Architectural Decisions & Why:** Added `units` field to state (imperial/metric). Temperature is stored internally as Celsius and converted to Fahrenheit for imperial display. Elevation is stored internally as feet and converted to meters for metric display. Added Units dropdown in Settings modal (Imperial °F/ft or Metric °C/m). `saveSettings()` persists the selection and immediately refreshes the telemetry display.
**Files Changed:** `preview/app.js` (added units to state, updated updateTelemetryDisplay with unit conversion, added Units dropdown to Settings modal, updated saveSettings to persist units).
**Known Issues:** None.

## 2026-12-01
**Goal:** Remove settings gear background, remove bottom navigation bar, add connection indicator light.
**Architectural Decisions & Why:** Removed background and border from settings-gear icon (transparent background, no border) so it blends with top bar. Removed bottom navigation bar entirely (Control/Customize/Circle nav items removed). Added connection indicator light at bottom right of screen - green dot + "CONNECTED" text when connected, red dot + "DISCONNECTED" when not. The indicator updates whenever connection state changes. Removed setupNavListeners() call since bottom nav is gone.
**Files Changed:** `preview/app.js` (removed bottom-nav HTML, added connection-indicator HTML, removed setupNavListeners call, added indicator light updates to updateTelemetryDisplay), `preview/style.css` (removed .bottom-nav/.nav-item styles, added .connection-indicator/.conn-light/.conn-text styles, removed background/border from .settings-gear).
**Known Issues:** None.

## 2026-12-01
**Goal:** Move settings gear icon above voltage in metrics panel.
**Architectural Decisions & Why:** Removed settings gear from top bar (top bar now empty except brand). Added settings gear icon directly above the Voltage metric in the right-side metrics panel. Added `.settings-gear-metric` CSS class for positioning above voltage. Updated `setupSettingsGear()` to attach click handler to both `settingsGear` (if present) and `settingsGearMetric` elements. Settings icon remains the same image `pictures/714e97768dbe51616c88e333b06b50d7.jpg`.
**Files Changed:** `preview/app.js` (removed settings gear from top bar HTML, added settings gear metric HTML above voltage metric, updated setupSettingsGear to handle both gear elements), `preview/style.css` (added `.settings-gear-metric` class with hover effect).
**Known Issues:** None.

## 2026-12-01
**Goal:** Add GitHub repo link to Settings modal.
**Architectural Decisions & Why:** Added an "Updates" section to the Settings modal with a GitHub octocat icon, "GitHub Repository" title, "Coming soon — updates and releases will be posted here" subtitle, and an external link arrow icon. This section is a placeholder for the soon-to-be-formed GitHub repo. The Settings modal now includes: ESP32 IP, Debug Mode toggle, Units dropdown (Imperial/Metric), Theme selector (8 themes), and GitHub repo link.
**Files Changed:** `preview/app.js` (added GitHub repo link section to openSettingsModal HTML with Octocat SVG icon and external link arrow).
**Known Issues:** None.

## 2026-12-01
**Goal:** Make icons 80% of button size and add button background behind icons.
**Architectural Decisions & Why:** Changed `.card-icon` from fixed 88x64px to `width: 80%; height: 80%` with `max-width: 88px; max-height: 64px` constraints so icons scale proportionally with button size. Added `.icon-bg` div with subtle white background and border-radius behind each icon image so the button background is visible around icons. Card-icon now uses relative positioning with z-index layers (bg at z-index 0, icon at z-index 1).
**Files Changed:** `preview/style.css` (updated `.card-icon`, `.card-icon img`, added `.icon-bg` and `.card-icon-img` classes), `preview/app.js` (added `.icon-bg` div inside `.card-icon`).
**Known Issues:** None.

## 2026-12-01
**Goal:** Add localStorage persistence so settings survive page refresh and browser shutdown.
**Architectural Decisions & Why:** Added `loadSettings()` and `persistSettings()` functions using browser localStorage. Settings saved: theme, esp32Ip, debugMode, units, topBarVisible (as `freshtac_settings` key) and all 8 relay configs (as `freshtac_configs` key). `loadSettings()` is called at init before `applyTheme()` so saved theme and other preferences restore on page load. `saveSettings()` now calls `persistSettings()` to write to localStorage. `saveRelayEdit()` calls `persistSettings()` to persist per-relay config changes. `setTheme()` calls `persistSettings()` to persist theme changes immediately.
**Files Changed:** `preview/app.js` (added loadSettings/persistSettings functions, added loadSettings() call at init, updated saveSettings to call persistSettings, updated saveRelayEdit to call persistSettings, updated setTheme to call persistSettings).
**Known Issues:** localStorage is per-origin/per-browser, so settings won't transfer between different browsers or devices. Relay states (on/off) are NOT persisted — they reset on refresh since they represent physical relay states.

## 2026-12-01
**Goal:** Remove status indicator under elevation in metrics panel.
**Architectural Decisions & Why:** Removed the `connection-status` div and its divider from under the Elevation metric in the metrics panel. The connection status is already displayed via the bottom-right connection indicator light, so the duplicate under elevation was redundant. Also removed references to the `connStatus` element from `updateTelemetryDisplay()` since it no longer exists.
**Files Changed:** `preview/app.js` (removed divider + connection-status HTML under elevation, removed connStatus references from updateTelemetryDisplay).
**Known Issues:** localStorage is per-origin/per-browser, so settings won't transfer between different browsers or devices. Relay states (on/off) are NOT persisted — they reset on refresh since they represent physical relay states.

## 2026-12-01
**Goal:** Fix relay toggle not working - buttons wouldn't turn ON.
**Architectural Decisions & Why:** Fixed bug where `executeRelayMode()` TOGGLE case called `stopStrobe(relayIdx)` AFTER toggling `relayStates[relayIdx]`, but `stopStrobe()` immediately set `relayStates[relayIdx] = false`, overriding the toggle back to OFF. Fix: removed `state.relayStates[relayIdx] = false` from `stopStrobe()` (let caller manage state), added explicit `relayStates[relayIdx] = false` in `toggleStrobe()` when stopping strobe, removed `stopStrobe(relayIdx)` call from TOGGLE case in `executeRelayMode()`. Now tap toggles ON/OFF correctly.
**Files Changed:** `preview/app.js` (removed `relayStates[relayIdx] = false` from `stopStrobe()`, added explicit state set in `toggleStrobe()` stop branch, removed `stopStrobe()` call from TOGGLE case in `executeRelayMode()`).
**Known Issues:** None.

## 2026-12-01
**Goal:** Fix buttons 7 & 8 not showing icons and make icons much bigger.
**Architectural Decisions & Why:** Added 'aux2' and 'fan-off' to relayIcons array (was only 6 entries, now 8 to match 8 relays). Changed renderIcons() to iterate over state.configs (all 8 relays) instead of relayIcons (only 6). Removed max-width/max-height constraints from .card-icon and increased size from 80% to 85% so icons fill more of each button card. Now all 8 relays display their icons correctly.
**Files Changed:** `preview/app.js` (added aux2/fan-off to relayIcons, added AUX 2/AUX 3 to relayNames, changed renderIcons() to use state.configs instead of relayIcons), `preview/style.css` (removed max-width/max-height from .card-icon, increased from 80% to 85%).
**Known Issues:** None.

## 2026-12-01
**Architectural Decisions & Why:** Created a single-file HTML/CSS/JS prototype at `preview/` that mirrors the Android app exactly. Includes all 8 themes, per-button color/trigger/gesture customization, tap/hold/double-tap detection, strobe logic, telemetry simulation, debug mode, and ESP32 command simulation. Uses vanilla JS (no frameworks) so it runs directly in any browser. The preview communicates no real network—it simulates ESP32 responses so the full UI can be tested immediately.
**Files Changed:** `preview/index.html`, `preview/style.css`, `preview/app.js` (all new).
**Known Issues:** `prompt()` not supported in this browser environment—debug mode toggle skips IP input dialog. Telemetry is simulated (random voltage/temp/elevation based on relay states). No actual ESP32 communication in preview mode.