# SidNet - WiFi Speed Test & Network Manager

A free Android app (Kotlin + Jetpack Compose) with a black and neon-red design.
It measures your real internet speed and shows details about your WiFi. There are no ads, no accounts, no tracking and no paid services.

**Honest note:** this project was written without access to an Android compiler. If the first build fails,
open the failed run on GitHub (Actions tab), copy the red error lines and send them to Claude. Fixes are usually one line.

## What it does
- Speed test: ping, jitter, download, upload (real data, Cloudflare and Hetzner public servers), history, cancel, timeouts.
- WiFi Manager: SSID, BSSID, signal, band, channel, link speed, IP, gateway, subnet, DNS, capabilities, shortcut to Android WiFi settings.
- Tools: Network Info, Signal Analyzer, Ping, DNS, Stability, Diagnostics, IP Info, Real-time Monitor, Data Usage, Local Network Scan, History.
- Settings: theme (Black + Neon Red default, Light, System), sounds, haptics, reduced motion, language, clear history, privacy, about.

## Build the APK from your phone (no computer needed)
1. Create a free account on github.com and sign in with your phone browser.
2. Create a **new repository** (name it `SidNet`, Public or Private).
3. Upload the project: unzip `SidNet.zip` on your phone (Files app), then in the repository choose **Add file > Upload files** and select everything inside the SidNet folder, including the hidden `.github` folder. If the `.github` folder will not upload from your file picker, use "Add file > Create new file", type `.github/workflows/build-apk.yml` as the name and paste the contents of that file.
4. Open the **Actions** tab. If asked, tap "I understand my workflows, enable them".
5. Choose **Build SidNet APK** and tap **Run workflow**. (It also starts by itself after each upload.)
6. Wait about 5 to 10 minutes until the run has a green tick.
7. Download the APK:
   - Open the run, scroll to **Artifacts**, tap **SidNet-APK** (a zip containing `SidNet.apk`), or
   - Open the repository's **Releases** page, tag **latest**, and download `SidNet.apk`.
8. Open the APK on your phone and allow "Install unknown apps" when Android asks.

## Permissions (and why)
| Permission | Reason |
|---|---|
| Internet, network state | Speed test and tools |
| WiFi state | Read your WiFi details |
| Location | Android only reveals the WiFi name and nearby networks to apps with this permission. SidNet never reads or stores your location. Optional. |
| Usage Access | Optional, only for the Data Usage totals |
| Vibrate | Haptic feedback |

SidNet never reads or stores WiFi passwords and cannot bypass any security.

## Good to know (Android limits)
- Internet speed is not the same as WiFi link speed. Both are shown separately.
- Android 10+ does not let apps connect, disconnect or forget WiFi networks; use the settings shortcut.
- Android hides the real MAC address and limits scan frequency.
- Data Usage totals need Usage Access; without it only totals since boot are available.
- The local network scan only checks your own subnet, after you confirm you are authorized, and cannot find every device.
- Language: the Bengali (bn) translation covers navigation and key labels only; other text is English.
- Speed servers: Cloudflare (speed.cloudflare.com) and Hetzner public test files. If one is blocked on your network, choose another in the Speed Test "Test options".

## Project layout
`app/src/main/java/com/sidnet/app/`: `data/` (network engine, Room, settings, sound), `domain/` (models), `ui/` (theme, components, screens, ViewModels).
Min Android 8.0 (API 26). Kotlin 1.9.24, Compose BOM 2024.06, AGP 8.5.2, Gradle 8.9.

The Orbitron font is under the SIL Open Font License. All sounds are generated for this app.
