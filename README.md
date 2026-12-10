# Ola S1 Pro Custom HMI (`ola-s1-hmi`)

A full-screen Android 10 (API 29) infotainment HMI app (`:hmi-app`) built for the **Ola S1 Pro** 7" touchscreen head unit (MoveOS 4.0.5+ / 5.x), paired with a phone-side discovery & probe companion app (`:companion-app`).

> **Safety & Scope:** Strictly userland Android HMI layer. Does **not** modify MCU, BMS, throttle/powertrain mappings, braking, or system/boot/vendor partitions. 100% reversible by uninstalling or rebooting.

## Modules

1. **`:hmi-app` (`com.olas1.hmi`) — Runs on the Ola S1 Pro Display**
   - **Digital Cluster (`DashboardScreen`)**: Speedometer gauge, Ride Mode badge (`ECO`, `NORMAL`, `SPORT`, `HYPER`), Battery SoC %, Range, Motor/Battery temperatures, ODO/Trip, Media playback controls, and Quick Launch tiles (Maps, Music, Browser, All Apps).
   - **Telemetry**: Reads read-only local properties if exposed and checks local diagnostics (`127.0.0.1:50005`), falling back to a clearly badged `DEMO TELEMETRY` mode when parked/unconnected.
   - **App Drawer (`AppDrawerScreen`)**: Grid launcher for all sideloaded apps on MoveOS.
   - **Quick Settings (`QuickSettingsScreen`)**: Brightness & Media Volume sliders, Night/Day theme toggle, Wi-Fi/Bluetooth/Android Settings shortcuts.
   - **Floating Return Pill (`FloatingNavService`)**: `SYSTEM_ALERT_WINDOW` overlay (`HMI | APPS | SET`) so you never get stuck inside Google Maps, Spotify, or a browser.

2. **`:companion-app` (`com.olas1.mods.companion`) — Runs on Your Phone**
   - Scans your phone hotspot subnet (`/proc/net/arp` + IPv4 subnet) for MoveOS diagnostics (`:50005`) and wireless ADB (`:5555`).
   - Includes a **MAC-to-IPv6 SLAAC EUI-64** converter (`fe80::...`) and prints the exact ADB commands to install `hmi-app` and grant `SYSTEM_ALERT_WINDOW` / `WRITE_SETTINGS`.

## Building the APKs

Java / Android SDK are not pre-installed in this local environment, so build using either:

- **Option A — Android Studio**: Open `C:\Users\AAI\.gemini\antigravity\scratch\ola-s1-hmi` in Android Studio and click **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
- **Option B — GitHub Actions**: Push this folder to GitHub; `.github/workflows/build-apks.yml` will automatically compile both APKs and upload them as workflow artifacts.

## Installing on Your Ola S1 Pro

1. Enable wireless ADB on your scooter using **S1Mods** (or `ola-s1-rea`).
2. Either:
   - Sideload `hmi-app-debug.apk` directly using S1Mods' **Custom APK** button, **or**
   - From a PC/Termux connected to the same hotspot:
     ```bash
     adb connect <SCOOTER_IP>:5555
     adb install -r hmi-app-debug.apk
     adb shell appops set com.olas1.hmi SYSTEM_ALERT_WINDOW allow
     adb shell appops set com.olas1.hmi WRITE_SETTINGS allow
     ```
3. Open **S1 Pro HMI** on your scooter display and enable **Floating Return Pill** in Settings!
