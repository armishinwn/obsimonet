<div align="center">

<img src="assets/banner.png" alt="ObsiMonet — Material You for Obsidian" width="100%" />

<br />
<br />

<p>
  <a href="https://github.com/armishinwn/obsimonet/releases"><img src="https://img.shields.io/github/v/release/armishinwn/obsimonet?style=for-the-badge&labelColor=0d1117&color=6750A4" alt="Latest release" /></a>
  <a href="https://github.com/armishinwn/obsimonet/blob/main/LICENSE"><img src="https://img.shields.io/github/license/armishinwn/obsimonet?style=for-the-badge&labelColor=0d1117&color=4F378B" alt="License" /></a>
  <a href="https://github.com/armishinwn/obsimonet/releases"><img src="https://img.shields.io/github/downloads/armishinwn/obsimonet/total?style=for-the-badge&labelColor=0d1117&color=7D5260" alt="Downloads" /></a>
  <a href="https://github.com/armishinwn/obsimonet/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/armishinwn/obsimonet/build.yml?style=for-the-badge&labelColor=0d1117" alt="Build" /></a>
</p>

<p>
  Material You (Monet) dynamic theme generator &amp; CSS snippet injector for <b>Obsidian</b> on Android.<br />
  <sub>Inspired by <a href="https://github.com/mi-g-alex/Telegram-Monet"><b>Telegram-Monet</b></a> · 100% offline · Zero invasive permissions</sub>
</p>

</div>

<br />

<div align="center">

<h2>Screenshots</h2>

<p>
  <img src="assets/screenshots/01-home.png" alt="ObsiMonet home" width="23%" />
  &nbsp;
  <img src="assets/screenshots/02-settings.png" alt="ObsiMonet palette and settings" width="23%" />
  &nbsp;
  <img src="assets/screenshots/03-obsidian-note.png" alt="Obsidian note with Material You" width="23%" />
  &nbsp;
  <img src="assets/screenshots/04-obsidian-sidebar.png" alt="Obsidian sidebar with Material You" width="23%" />
</p>

</div>

<br />

<div align="center">

<h2>Download</h2>
<p><sub>Android 8.0+ · ~1.6 MB · Open source</sub></p>

<p>
  <a href="https://github.com/armishinwn/obsimonet/releases/latest/download/ObsiMonet.apk"><img src="assets/badges/download-apk.svg" alt="Get it on GitHub" height="68" /></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/armishinwn/obsimonet"><img src="assets/badges/badge_obtainium.png" alt="Get it on Obtainium" height="68" /></a>
</p>

</div>

<br />

## Features

- **Native Material You (Monet)** — Reads Android 12+ dynamic system colors with zero storage or wallpaper permissions (clean Material 3 fallback on Android 8–11).
- **Smart Material 3 Spec** — Automatically uses **Spec 2025** on Android 16+ and **Spec 2021** on Android 8–15, with a vivid floating mobile navbar.
- **Live Sync Check** — Compares your vault's snippet against your current wallpaper and settings and displays a verified **Up to date** badge.
- **One-Tap Activation** — Optional **Enable .css** button (with confirmation warning) that updates `.obsidian/appearance.json` automatically.
- **Custom Palettes** — Extract Monet colors from any image or pick a custom color with 9 Material You schemes and tonal strip previews.
- **AMOLED & Contrast** — Pure `#000000` dark background option, Standard / Medium / High contrast, and editable snippet filename.
- **Privacy First** — Uses Android's Storage Access Framework (SAF) to access only the vault folder you select. Never reads your notes, requires no Internet permission.
- **11 Languages** — English, Español, 简体中文, Deutsch, Português, Français, Русский, Italiano, 日本語, 한국어, Українська.

## How to use

1. Select your Obsidian vault root folder (containing `.obsidian`).
2. Keep the **System** palette or create a custom one.
3. Tap **Inject snippet** to write `.obsidian/snippets/material-you.css`.
4. Tap **Enable .css** to activate it automatically — or turn it on inside **Obsidian → Settings → Appearance → CSS snippets**.

<details>
<summary><b>Building from source</b></summary>

Requires **JDK 21** and **Android SDK (API 36)**.

```bash
git clone https://github.com/armishinwn/obsimonet.git
cd obsimonet
./gradlew testDebugUnitTest assembleRelease
```

The release APK is generated at `app/build/outputs/apk/release/app-release.apk`.

</details>

---

<div align="center">
  <sub>
    Inspired by <a href="https://github.com/mi-g-alex/Telegram-Monet">Telegram-Monet</a> ·
    Color engine based on <a href="https://github.com/material-foundation/material-color-utilities">Material Color Utilities</a> ·
    Licensed under <a href="LICENSE">Apache 2.0</a>
  </sub>
</div>
