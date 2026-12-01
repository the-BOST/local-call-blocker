# Local Call Blocker

Offline call and SMS blocker for Android. Unwanted calls are rejected through the
`CallScreeningService` API before they reach the dialer, so a blocked call never rings,
vibrates or plays through a Bluetooth headset. No `INTERNET` permission: nothing leaves the phone.

| Dashboard | Journal | Rules |
|---|---|---|
| ![Dashboard](docs/screenshots/dashboard.png) | ![Journal](docs/screenshots/journal.png) | ![Rules](docs/screenshots/rules.png) |
| **Rule sandbox** | **Profiles** | **Settings** |
| ![Rule sandbox](docs/screenshots/rule-sandbox.png) | ![Profiles](docs/screenshots/profiles.png) | ![Settings](docs/screenshots/settings.png) |

The UI is in French. Screenshots show sample data (fictitious numbers).

## Installation

Requirements: JDK 17+, Android SDK with platform 35 and build-tools 35.0.0, an Android 10+ device.

```bash
git clone https://github.com/the-BOST/local-call-blocker.git
cd local-call-blocker
echo "sdk.dir=$HOME/Android/Sdk" > local.properties   # path to your Android SDK
./gradlew assembleDebug                                 # app/build/outputs/apk/debug/
adb install app/build/outputs/apk/debug/app-debug.apk
./gradlew test                                          # unit tests
```

On first launch, grant the call screening role. See [TESTING.md](TESTING.md) for emulator test calls
and [PRIVACY.md](PRIVACY.md) for what is stored on the device.

## Features

| Command | Description |
|---|---|
| Rules | Match by `EXACT`, `PREFIX`, `REGEX`, `CONTACT`, `ANONYMOUS` or `ANY` number |
| Actions | `ALLOW`, `SILENCE` (no ring) or `REJECT` (hang up) per rule, first match wins |
| Rule sandbox | Test a number or SMS against the rules before saving |
| Seed rules | French ARCEP telemarketing ranges (+33162/163/…) preloaded, reloadable |
| Profiles | Day / Night / Meeting / Paranoia, with scheduled switching and manual override |
| Quick Settings tile | Toggle blocking from the notification shade |
| Journal | Log of blocked/silenced calls and SMS with the triggering rule |
| Dashboard | Counters and 30-day histogram |
| SMS module | Optional (off by default): become the default SMS app and quarantine spam |
| Import / export | Rules, profiles and schedules as JSON, rules as CSV |
| Diagnostics | Checks role, permissions, battery optimisation and last screening time |

## Compatibility

| OS / Device | Version | Supported |
|---|---|---|
| Android | 10–15 (API 29–35) | ✅ |
| Android | 9 and below (API ≤ 28) | ❌ |
| Android with Google Phone spam filter | any | ⚠️ taking the screening role disables it |
| iOS | any | ❌ |
| Build host (Linux / macOS / Windows) | JDK 17+ | ✅ |

## License

MIT, see [LICENSE](LICENSE).
