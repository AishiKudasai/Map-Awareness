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

## Phase 2 (minimap recognition)
- Vision core (`vision/`) is pure Kotlin: HSV masks, blob finding, ring/disc shape checks.
  Verified with synthetic minimaps (8 checks: rings, gapped rings, noise, lines,
  oversized/tiny blobs, wrong colours, objective-region counts, calibration scaling).
- NOT verified: real MLBB screenshots. Colour ranges and size limits are starting guesses
  and will likely need tuning (sensitivity slider first).
- Calibration: start capture, open MLBB, tap SNAP on the radar, then Dashboard > Calibrate minimap.
- Turtle/Lord regions are unverified estimates; objective awareness is region-based
  (counts visible indicators inside the region). No objective icon recognition yet.
- Automatic minimap detection is intentionally not implemented (cannot be made reliable
  without reference data); the preset comes from the 1536x694 reference coordinates.


## Phase 3.1 – Cleaner compact radar

- Reduced floating window width from 220dp to 168dp.
- Reduced header height and made the panel translucent.
- Replaced large yellow detection rings and cluttered trails with small blue ally and red enemy markers.
- Only tracks seen in at least two observations are drawn.
- Missing observations are summarized as a count; no stale positions are drawn.
- Tightened initial colour/shape thresholds to reduce obvious false positives.

These thresholds are still starting values and must be validated against real MLBB captures on the target device. They may miss some legitimate indicators. Recalibrate sensitivity if necessary.
