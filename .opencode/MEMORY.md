# Project Memory: bluetooth_vehicle_command_center

## Decisions Made
- App name: **FRESHTAC**
- Wireless protocol: **Wi-Fi AP mode** (ESP32 as Access Point), no internet/SIM required. AP IP `192.168.4.1`.
- Hardware: **ESP32-WROOM-32E 6-channel 12V relay board** (Amazon B0DTK2PB26).
- Firmware: Arduino framework, `WiFi` + `WebServer`, HTTP GET endpoints.
- Endpoints: `GET /relay?r=<0-5>&a=<on|off>`, `GET /telemetry` (JSON), `GET /status` (JSON).
- Android: Kotlin, `HttpURLConnection` in coroutines, phone manually connects to ESP32 AP (Android 10+ restrictions).
- Cleartext HTTP allowed (`usesCleartextTraffic="true"`).

## Standing Preferences & Rules
- Maintain append-only `docs/PROJECT_LOG.md` with dated entries (`## YYYY-MM-DD`) containing Goal, Architectural Decisions & Why, Files Changed, Known Issues. **[HIGH]**
- Do not delete or rewrite previous PROJECT_LOG.md entries unless explicitly instructed. **[HIGH]**
- Relay control is local only; no cloud dependency. **[HIGH]**
- Use fused 12V vehicle power tap; verify relay contact ratings for light bar inrush current. **[HIGH]**
- App name must be "FRESHTAC" everywhere. **[HIGH]**

## Active Context / Next Features
- **8 themes**: Dark Midnight, Neon Cyber, Ocean Deep, Forest Green, Sunset Orange, Royal Purple, Steel Blue, Carbon Gray. Stored in SharedPreferences, applied via `ThemeManager.applyTo()` before `setContentView()`.
- **Per-button customization**: Each of **8 relays** has configurable name, color, trigger type (TOGGLE/MOMENTARY/STROBE/LAUNCH_APP), and icon (50+ options from iconLibrary based on reference image).
- **Gesture scheme**: Tap = execute mode (based on trigger type), Hold (long press) = open relay editor to customize that button, Double tap = turn relay off. Works on both mouse and touch devices.
- **Icon picker**: Hold a relay button → scroll 50+ icon grid → tap icon → Save. Icon displays 85% of button size on button and lights up with button's glow color when ON. All 8 relay icons display correctly.
- **CustomizeActivity**: RecyclerView-based config screen with color picker, trigger dropdown, rename per relay.
- **Theme selector**: Available in CustomizeActivity top bar ("Theme" button).
- **Settings gear**: Top bar gear icon replaced by settings gear above Voltage in metrics panel (opens Settings modal with ESP32 IP, Debug Mode toggle, Theme selector, Units dropdown, and GitHub repo link).
- **Top bar auto-hide**: Top bar shows at bootup for 3 seconds, then auto-hides. Shows again when Settings modal is open.
- **App launching**: Each relay can be set to LAUNCH_APP trigger type with an app package name (e.g., com.example.app) to launch external apps on the device.
- **Telemetry polling**: 5s interval for voltage/temp/elevation from ESP32 `/telemetry` endpoint.
- **Units**: Metric (°C, m) or Imperial (°F, ft) selectable in Settings modal. Temperature stored internally as Celsius, elevation stored internally as feet; converted on display based on selection.
- **Persistence**: All settings (theme, units, ESP32 IP, debug mode, top bar visibility, and all 8 relay configs including name/color/trigger/icon) are saved to browser localStorage and restored on page refresh. Relay on/off states are NOT persisted (represent physical hardware state).
- **Bug fix**: Toggle button now works correctly - `stopStrobe()` no longer overrides `relayStates[relayIdx]` to false after manual toggle. Removed `stopStrobe()` call from TOGGLE case in `executeRelayMode()`.
- **Responsive layout**: Body overflow changed from hidden to auto (scrollable). Main-content overflow changed to auto. Added media queries: max-width 600px hides metrics panel and shrinks cards; max-width 400px uses 2-column grid. Grid uses `auto-fit`/`minmax()` for adaptive columns.

## Active Context / Next Steps
- Verify relay amp rating, coil voltage, and GPIO pin mapping on the physical board (not yet received).
- Flash ESP32 firmware (`RelayController.ino`) and test endpoints via laptop browser at `192.168.4.1`.
- Open Android project in Android Studio, sync Gradle, install on test device.
- Manually connect phone to "FRESHTAC" Wi-Fi AP, then use app to toggle relays.
- Test theme switching, per-button color/trigger/gesture config in CustomizeActivity.
- Add real elevation sensor (GPS NEO-6M or barometric BMP280) when board arrives.
- Mount board in vehicle with vibration/waterproof enclosure.