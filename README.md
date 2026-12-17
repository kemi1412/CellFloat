# BMS Float

**English** | [简体中文](README.zh-CN.md)

Real-time battery monitoring for JK (极空), ANT (蚂蚁), JBD and DALY A5 BMS boards — with floating overlay, background monitoring, and selectable data fields.

- **Author**: [kemi1412](https://github.com/kemi1412)
- **Former name**: CellFloat (电池浮窗)
- **Platform**: Android
- **Latest**: v0.4.0 Beta

## Features

- Floating window overlay showing voltage, current, power, SOC, max cell voltage delta and more — above other apps
- Background monitoring without keeping a WeChat mini-program open
- Per-field visibility toggles, custom names, units and emoji
- Group scaling 50%–160% with live preview
- Independent portrait / landscape layouts, import & export
- Lock-screen dashboard and lock-screen notification
- Ride energy statistics, average consumption, voltage/current/temperature history curves, smart range estimation
- Low battery / cell delta / high temperature voice and visual alerts with custom thresholds
- Multi-battery profiles with independent ride data and thresholds

## Supported BMS

| Brand | Status |
| --- | --- |
| JK (极空) | Supported |
| ANT (蚂蚁) old & new | Supported |
| JBD (嘉佰达) | Experimental |
| DALY A5 | Experimental |

## Download

Grab the APK from [Releases](https://github.com/kemi1412/CellFloat/releases). Every release ships both the APK and the versioned source archive.

## Version history

| Version | Notes |
| --- | --- |
| v0.4.0 Beta | Dashboard UI, dark mode, i18n, permission center, overlay scaling, JBD/DALY support, ride stats, alerts — see [release notes](RELEASE_NOTES_v0.4.0.md) |
| v0.3.x | Source archived as `BMS-Float-v0.3.x-source.zip` |
| v0.2.x | Source archived as `BMS-Float-v0.2.x-source.zip` |

## Disclaimer

Data and alerts are for reference only; always defer to the actual BMS state. Experimental protocols, lock-screen display and some features still require real-device verification. Compatibility varies by phone model, BMS model and firmware.

## Feedback

Open an issue or use the in-app feedback entry.

---

MIT License
