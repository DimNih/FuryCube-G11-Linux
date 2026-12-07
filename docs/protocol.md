# FuryCube G11 HID protocol

This document describes the configuration protocol of the **FuryCube G11** wireless gaming mouse as
implemented by [`furycube_g11.protocol`](../src/furycube_g11/protocol/). It was recovered by
reverse-engineering the vendor's Windows configuration software (see
[reverse-engineering.md](reverse-engineering.md)) and verified against real hardware by writing a
report and reading it back.

> **Scope.** Findings were verified on a G11 connected through the 2.4 GHz dongle
> (`1d57:fa60`). Other firmware revisions or the Bluetooth/wired modes may differ.
> Please open a *Hardware report* issue if you see different behaviour.

## 1. Device identification

| Mode          | VID : PID                | Notes                                                      |
| ------------- | ------------------------ | ---------------------------------------------------------- |
| 2.4 GHz dongle| `1d57:fa60`              | Primary target, exposes several HID interfaces             |
| Dongle variants| `1d57:fa65`, `1d57:2047`| Seen in the vendor software's device table                 |
| Bluetooth LE  | `045e:0077`              | Placeholder Microsoft ID; match by device name `G11*`      |

The dongle enumerates four `hidraw` nodes. Configuration happens on the **vendor feature-report
interface** (usually the third node, e.g. `/dev/hidraw3`); the library finds it by inspecting the
report descriptors and picking the node that exposes vendor-defined feature reports.

Hardware: PixArt **PAW3311** sensor, BK3533/BK3633 wireless SoC, 400 mAh battery.

## 2. Transport

All configuration uses HID **feature reports** (`HIDIOCSFEATURE` / `HIDIOCGFEATURE` on Linux).

### 2.1 Writing (SetFeature)

```
byte 0   report id
byte 1   total length of the report (including header)
byte 2   0x01                      (sub-command: "write")
byte 3.. payload
last 2   16-bit big-endian sum of the payload bytes (not on every report, see below)
```

Writes over the 2.4 GHz link must be spaced **≈ 300 ms apart**; faster writes are dropped by the dongle.
The vendor software also sends a *sync* report (`0x0C`) before a configuration burst.

### 2.2 Reading (query + GetFeature)

The firmware does not answer a plain `GetFeature`. Reading is a two-step exchange:

1. `SetFeature` an 8-byte **query**: `A0 <rid> <len> 01 00 00 00 00`
2. Wait ≈ 140 ms, then `GetFeature(<rid>)`.

The response uses a **2-byte header** (`<rid> <len>`), so its payload starts one byte *earlier* than in
the matching write packet. If the mouse is asleep it may echo the query (`A0 <rid> ...`) instead of
data; readers must therefore check that byte 0 equals the requested report id and, for report `0x08`,
verify the checksum before trusting the content.

### 2.3 Checksum

Where present, the checksum is the 16-bit sum of the payload bytes, stored big-endian:

```python
checksum = sum(buf[3:end]) & 0xFFFF      # write packets (3-byte header)
```

## 3. Reports

| Report | Size  | Direction | Purpose                                              |
| ------ | ----- | --------- | ---------------------------------------------------- |
| `0x0C` | 10 B  | write     | Sync / handshake                                     |
| `0xA0` | 8 B   | write     | Query (prepares a `GetFeature`)                      |
| `0x04` | 56 B  | r/w       | DPI stages, stage colours, LOD, sensor options       |
| `0x05` | 15 B  | r/w       | Lighting, sleep timers, key debounce                 |
| `0x06` | 9 B   | r/w       | Report (polling) rate                                |
| `0x07` | 8 B   | write     | "Switch lighting with keys 2 + 4" hotkey             |
| `0x08` | 59 B  | r/w       | Button map (18 hardware slots)                       |
| `0x09` | 3×64 B| write     | Onboard macro upload                                 |
| `0x03` | 5 B   | **input** | Telemetry: battery, DPI stage, report rate, lighting |

### 3.1 `0x04` – DPI and sensor (56 bytes)

| Offset  | Meaning                                                                         |
| ------- | ------------------------------------------------------------------------------- |
| 0–2     | `04 38 01`                                                                      |
| 3       | `(lod_nibble << 4) \| ripple_control` — `lod_nibble` is `0` for 1 mm, `1` for 2 mm |
| 4       | `(angle_snap << 4) \| motion_sync`                                              |
| 5       | bit *n* set ⇒ DPI stage *n+1* enabled                                           |
| 6–7     | bit *n* set ⇒ stage *n+1* uses the high-DPI range (index ≥ 221)                 |
| 8–15    | register byte for each of the 8 stages (from a lookup table, see `tables`)      |
| 16–23   | per-stage range flag                                                            |
| 24      | active stage (1–8)                                                              |
| 25–48   | 8 × RGB colour of the stages                                                    |
| 49      | `0x01`                                                                          |
| 50–51   | checksum of bytes 3–49                                                          |

DPI is stored as an index `1…320`: `50 DPI` steps up to `10 000 DPI` (`index = dpi / 50`), then
`100 DPI` steps up to `22 000 DPI` (`index = dpi / 100 + 100`). `protocol.encoding` contains the
index ↔ register-byte tables.

### 3.2 `0x05` – lighting, sleep, debounce (15 bytes)

| Offset | Meaning                                                                                 |
| ------ | --------------------------------------------------------------------------------------- |
| 0–2    | `05 0f 01`                                                                              |
| 3      | `mode << 4` (modes 0–11, see below)                                                     |
| 4      | `(deep_sleep_min & 0xF0) \| (9 - speed)` — speed 4–8                                    |
| 5      | `((deep_sleep_min & 0x0F) << 4) \| brightness` — brightness only for modes 1 and 9, else `8` |
| 6–8    | effect colour R, G, B                                                                   |
| 9      | dim-after-idle in half-minutes, `1…60` ⇒ 0.5–30 min                                     |
| 10     | key debounce `ms / 2`, `2…25` ⇒ 4–50 ms                                                 |
| 11–12  | checksum of bytes 3–10                                                                  |

Deep-sleep time is 1–60 minutes. Lighting modes:

`0` Off · `1` Static · `2` Breathing · `3` Neon · `4` Colour breathing · `5` Static cycle ·
`6` Mix breathing · `7` Rainbow wave *(factory)* · `8` Lightning · `9` Static mixed colour ·
`10` Marquee · `11` Marquee 2

### 3.3 `0x06` – report rate (9 bytes)

`06 09 01 <code> <~code> 00 00 00 00` with `code`: `0x08` = 125 Hz, `0x04` = 250 Hz, `0x02` = 500 Hz,
`0x01` = 1000 Hz.

### 3.4 `0x08` – button map (59 bytes)

`08 3b 01`, then **18 slots × 3 bytes** (`action, arg1, arg2`), then a 2-byte checksum.

Each slot is a physical (or reserved) control. The G11 uses nine of them:

| Slot | Control        | Factory action |
| ---- | -------------- | -------------- |
| 0    | Left button    | Left Click     |
| 1    | Right button   | Right Click    |
| 2    | Wheel press    | Middle Click   |
| 3    | DPI button     | DPI Cycle      |
| 4    | Fire button    | Fire           |
| 6    | Rear side key  | Backward       |
| 7    | Front side key | Forward        |
| 16   | Wheel up       | Scroll Up      |
| 17   | Wheel down     | Scroll Down    |

Slots 5 and 8–15 are unused (`Disabled`). Action encodings (`action, arg1, arg2`):

| Action             | Bytes            | Action             | Bytes                         |
| ------------------ | ---------------- | ------------------ | ----------------------------- |
| **Disabled**       | `01 00 00`       | Scroll Up          | `09 00 00`                    |
| **Left Click**     | `02 00 00`       | Scroll Down        | `0A 00 00`                    |
| Right Click        | `03 00 00`       | Double Click       | `07 00 00`                    |
| Middle Click       | `04 00 00`       | Fire (rapid click) | `08 00 <delay_ms / 10>`       |
| Backward           | `05 00 00`       | Keyboard shortcut  | `11 <modifier mask> <HID key>`|
| Forward            | `06 00 00`       | Macro              | `12 00 <macro slot>`          |
| DPI cycle / + / −  | `0D` / `0E` / `0F` | Media / browser keys | see `protocol.tables`       |

> **Pitfall that cost this project several iterations:** the *Disabled* action is `01`, **not**
> Left Click. Left Click is `02`. Mixing them up produces a mouse whose left button does nothing and
> whose "scroll" fires rapid clicks (`07` / `08` are Double Click / Fire). At least one slot must
> always be Left Click, otherwise the mouse is unusable until it is reset; the library refuses to
> write a map without one.

Modifier mask for keyboard shortcuts: `0x01` Ctrl, `0x02` Shift, `0x04` Alt, `0x08` Super.

#### Fire button and auto-click

The firmware's Fire action (`08`) emits **a single click** per press; the delay byte only spaces that
one event. To get a real hold-to-autoclick, this project maps the Fire button to the otherwise unused
keyboard shortcut **F24** (`11 00 73`) and runs a small helper (`furycube_g11.input_daemon`) that turns
the held key into repeated left clicks through `uinput`. The same helper multiplies wheel steps, because
the firmware has no scroll-speed setting.

### 3.5 `0x09` – macro upload

A macro is a 131-byte structure sent as three 64-byte feature reports (`09`, length, slot, chunk
index, 60 payload bytes). It holds the repeat mode (`1` N times, `2` until released, `3` toggle),
repeat count (1–255) and up to ~49 key events, each encoded as a delay byte (bit 7 = release) plus a
HID key code; delays above 127 ms use a 4-byte extended form. See `protocol.packets.build_macro_packets`.

### 3.6 `0x03` – input telemetry (5 bytes)

Sent by the mouse on the vendor interface: `03 77 <type> <lo> <hi>`.

| `type`      | Meaning                                                                       |
| ----------- | ----------------------------------------------------------------------------- |
| `0x10`      | active DPI stage = `lo` (1–8)                                                 |
| `0x20`      | report rate index = `lo & 0x0F` (1–4 ⇒ 125/250/500/1000 Hz)                   |
| `0x70`      | lighting mode = `lo >> 4`                                                     |
| bit `0x40`  | battery: `lo == 3` charging, `lo == 2` full (100 %), otherwise `hi` = percent |

## 4. Factory defaults

| Setting         | Value                                   |
| --------------- | --------------------------------------- |
| DPI stages      | 800, 1600, 3200, 4800, 8000, 22000 (6 on) |
| Active stage    | 2                                       |
| Report rate     | 1000 Hz                                 |
| Lighting        | Rainbow wave, dim after 1 min, sleep after 10 min |
| Debounce        | 8 ms                                    |
| Buttons         | see the table in §3.4                   |
