# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-07

### Added
- **Reverse-engineered FuryCube G11 HID protocol** (`furycube_g11.protocol`):
  - Full support for `0x04` (8 DPI stages 50–22,000 DPI, per-stage RGB, LOD, Ripple Control, Angle Snap, Motion Sync).
  - Full support for `0x05` (12 RGB lighting modes, brightness, speed, idle dim timer 0.5–30 min, deep sleep 1–60 min, key debounce 4–50 ms).
  - Full support for `0x06` (125 / 250 / 500 / 1000 Hz polling rate) and `0x07` (Keys 2+4 lighting hotkey toggle).
  - Full support for `0x08` (18-slot button remapping for all 9 physical controls, Fire delay 10–250 ms, custom keyboard shortcuts, onboard macro triggers, plus Left-Click safety guard).
  - Full support for `0x09` (3-chunk onboard macro upload) and `0x03` (live battery/DPI/polling/lighting telemetry).
- **Native PyQt6 desktop app** (`furycube-g11-hub`) with a clean flat dark UI, interactive clickable G11 photo diagram, DPI stage editor, performance controls, lighting & power management, onboard macro editor, profile import/export, and sticky unsaved-changes bar.
- **Software input helper** (`furycube_g11.input_daemon`) using `evdev` + `uinput` for true hold-to-autoclick on the Fire button and a 1x–10x scroll wheel speed multiplier.
- **CLI tool** (`furycube-g11`) with `status`, `set`, `reset`, `scroll`, `probe`, and `monitor` sub-commands.
- **Linux packaging** (`packaging/99-furycube-g11.rules`, desktop launcher, icon, autostart helper, and `install.sh`).
- **Documentation & tests**: protocol spec, reverse-engineering write-up, architecture overview, troubleshooting guide, and 44 unit/smoke tests.
