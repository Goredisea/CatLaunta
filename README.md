# CatLaunta

A minimal, list-based Android launcher inspired by Niagara Launcher.

**CatLaunta 3.0 is a fork of [Grace Launcher](https://github.com/Galaxy-rio/GraceLauncher)**
(`com.galaxyrio.gracelauncher`), rebranded to `com.catlaunta` and released
under the same license. Grace Launcher's code, assets and translations are
© Galaxy-rio and the Grace Launcher contributors; see `NOTICE` and `LICENSE`.

The previous CatLaunta implementation (v2.x, written from scratch) is
preserved in this repository's history on the `main` branch up to commit
`f841f2e` and in the `v2.x` releases.

## Features (inherited from Grace Launcher)

- Fast home screen with favorites, folders and an alphabetical app list with a wave rail
- Icon packs with priority, custom fonts for launcher and clock, and per-app Icon Designer
- Fully customizable clock widget (layouts, fonts, weight, size, spacing, shadows)
- App shortcut popups with notifications, shortcuts and home-screen widgets inside them
- Home-screen widgets, notifications, calendar agenda and weather (via the separately installed Breezy Weather)
- Integrated media controls, Material You dynamic colors, light/dark themes
- No tracking, no ads, no `INTERNET` permission; all data stays on device

## License

GPL-3.0 — see `LICENSE`. This fork includes the complete corresponding
source code of the distributed binary, as required by the license.

## Building

Requires **JDK 21**, **Android SDK Platform 37** and **Build Tools 36.1.0**:

```bash
./gradlew :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
Requires Android 9 (API 28) or later.

## Credits

- [Grace Launcher](https://github.com/Galaxy-rio/GraceLauncher) — base project (GPL-3.0)
- [Niagara Launcher](https://niagaralauncher.app/) — design inspiration for Grace
- Bundled font licenses: see `third_party/fonts/licenses/`
