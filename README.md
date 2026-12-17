# MLBB Map Awareness AI - Phase 1

Status: source written; compiled only via GitHub Actions (see Actions tab).

## Open and build
1. Android Studio (Ladybug or newer), JDK 17.
2. File > Open this folder. Accept the Gradle sync; Android Studio supplies the wrapper
   jar (only gradle-wrapper.properties is included here). If it offers an AGP/Gradle
   upgrade, accept it. Versions used: AGP 8.9.1, Gradle 8.11.1, Kotlin 2.1.0.
3. Run on the Vivo V60 Lite 5G (USB debugging on), or Build > Build APK(s) for a debug APK.

## Phase 1 test checklist (please report results)
- [ ] Project syncs and compiles.
- [ ] Dashboard opens; shows Overlay permission and Capture status.
- [ ] Start > overlay permission screen > back > Start > notification prompt (Android 13+)
      > system screen-capture dialog (choose entire screen).
- [ ] Persistent notification appears; radar floats at right of screen.
- [ ] Radar title bar drags; "-" minimizes; "x" stops everything.
- [ ] Frames counter on radar and dashboard keeps increasing.
- [ ] Notification "Stop" and dashboard Stop both remove radar and notification.
- [ ] Switch to MLBB (landscape): radar stays on top, frames keep counting.

## Not in Phase 1
No detection, tracking, alerts, settings, OpenCV or Room yet. The radar deliberately draws
no indicators because nothing is detected.
