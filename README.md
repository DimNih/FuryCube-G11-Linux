<div align="center">
  <img src="docs/banner.png" alt="Reverse Engineering FuryCube G11 Linux" width="100%" />

  <h1>FuryCube G11 Hub for Linux</h1>
  <p>
    Open-source native Linux configuration suite &amp; reverse-engineered HID protocol for the
    <strong>FuryCube G11</strong> wireless/wired gaming mouse (PAW3311).
  </p>

  <p>
    <a href="https://github.com/DimNih/FuryCube-G11-Linux/actions/workflows/ci.yml">
      <img src="https://github.com/DimNih/FuryCube-G11-Linux/actions/workflows/ci.yml/badge.svg" alt="CI" />
    </a>
    <a href="https://github.com/DimNih/FuryCube-G11-Linux/releases">
      <img src="https://img.shields.io/github/v/release/DimNih/FuryCube-G11-Linux?color=5e6ad2" alt="Release" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/license-MIT-4cb782" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/python-3.10%2B-blue" alt="Python 3.10+" />
    <img src="https://img.shields.io/badge/platform-Linux%20(hidraw%20%2B%20uinput)-informational" alt="Linux" />
  </p>
</div>

---

**FuryCube G11 Hub for Linux** replaces the Windows-only `FURYCUBE HUB` software with a clean, native PyQt6 desktop app and CLI (`furycube-g11`). Every HID report, lookup table, and checksum was recovered by static reverse-engineering of the vendor binary and verified directly against real `1d57:fa60` hardware over Linux `hidraw`.

## Features

| Area | Capabilities |
| :--- | :--- |
| **9-Key Button Remapping** | Interactive clickable G11 diagram for Left, Right, Middle, Forward, Backward, DPI, Fire, Scroll Up, and Scroll Down (`Report 0x08`), with a Left-Click safety guard. |
| **Hold-to-AutoClick & Scroll Speed** | Software `evdev` + `uinput` helper (`furycube_g11.input_daemon`) delivering true hold-to-repeat Fire auto-click (10–250 ms) and a 1x–10x scroll wheel multiplier. |
| **8-Stage DPI & Sensor** | 50–22,000 DPI (`PAW3311`), per-stage RGB LED colors, Lift-Off Distance (1 / 2 mm), Motion Sync, Angle Snap, Ripple Control, and Key Debounce (4–50 ms). |
| **Polling Rate** | 125 / 250 / 500 / 1000 Hz (`Report 0x06`). |
| **12 RGB Lighting Effects & Power** | Off, Static, Breathing, Neon, Color Breathing, Static Cycle, Mix Breathing, Rainbow Wave, Lightning, Static Mixed, Marquee 1 & 2, Brightness, Speed, Dim Timer (0.5–30 min), and Deep Sleep (1–60 min). |
| **Onboard Macros** | 8 hardware macro slots (`Report 0x09`) with key press/release timing, repeat modes (N times / hold / toggle), and live upload. |
| **Live Telemetry & Profiles** | Non-blocking battery %, charging state, and hardware DPI/light hotkey sync (`Input Report 0x03`), JSON profile import/export, and one-click factory reset. |

## Screenshots

| Buttons & Interactive Diagram | DPI Stages |
| :---: | :---: |
| ![Buttons](docs/screenshots/buttons.png) | ![DPI](docs/screenshots/dpi.png) |

| Lighting & Power | Macros |
| :---: | :---: |
| ![Lighting](docs/screenshots/lighting.png) | ![Macros](docs/screenshots/macros.png) |

## Quick Start

### 1. Install the package

```bash
git clone https://github.com/DimNih/FuryCube-G11-Linux.git
cd FuryCube-G11-Linux

# Recommended: isolated install with GUI support
python3 -m pip install --user ".[gui]"
# Or with pipx:
# pipx install ".[gui]"
```

### 2. Install udev rules & desktop launcher

```bash
sudo ./packaging/install.sh
```

Unplug and re-plug your 2.4 GHz dongle (`1d57:fa60`) so the `udev` permissions take effect, then launch:

```bash
furycube-g11-hub
```

> **Note:** On Debian/Ubuntu, if Qt fails to start with an `xcb` error, install `sudo apt install libxcb-cursor0`.

## CLI Usage (`furycube-g11`)

```bash
# Read current settings directly from the mouse
furycube-g11 status

# Update DPI, polling rate, LOD, debounce, or auto-click interval
furycube-g11 set --dpi 1600 --rate 1000 --lod 1 --debounce 8 --fire-delay 20

# Control the background input helper (scroll speed + auto-click)
furycube-g11 scroll start --multiplier 3 --fire-ms 20
furycube-g11 scroll status
furycube-g11 scroll stop

# Restore factory defaults (buttons, DPI, sensor, lighting)
furycube-g11 reset

# Inspect hidraw nodes and report descriptors
furycube-g11 probe --raw
```

## Documentation

- [HID Protocol Specification](docs/protocol.md) — byte-level layout of reports `0x03`–`0x09`, `0x0C`, and `0xA0`, checksums, and DPI tables.
- [Reverse Engineering Notes](docs/reverse-engineering.md) — methodology, Ghidra analysis, and how to port other FuryCube models.
- [Architecture](docs/architecture.md) — layered package structure (`protocol`, `hid`, `controller`, `input_daemon`, `gui`).
- [Troubleshooting](docs/troubleshooting.md) — common `hidraw`, `uinput`, and Qt fixes.

## Project Structure

```text
FuryCube-G11-Linux/
├── src/furycube_g11/
│   ├── protocol/        # Pure-Python HID codecs, tables, models (zero I/O)
│   ├── hid/             # Linux hidraw ioctl wrapper & descriptor parser
│   ├── gui/             # Flat dark PyQt6 desktop app
│   ├── controller.py    # Device I/O, profiles, macros
│   ├── input_daemon.py  # evdev + uinput helper (auto-click & scroll speed)
│   └── cli.py           # furycube-g11 CLI
├── packaging/           # udev rules, .desktop files, icon, install.sh
├── docs/                # Protocol docs, banner, screenshots
├── tests/               # pytest unit & headless GUI tests
└── tools/               # PE analyzer, banner & screenshot generators
```

## Development

```bash
make dev        # editable install with pytest + ruff
make test       # run 44 unit & headless GUI tests
make lint       # run ruff check
make banner     # regenerate docs/banner.png from the live GUI
```

## Disclaimer & Legal

This is an independent open-source interoperability project and is not affiliated with FuryCube. No vendor binaries, DLLs, or decompiled outputs are redistributed in this repository.

## License

Licensed under the [MIT License](LICENSE).
