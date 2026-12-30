<p align="center">
  <img src="./assets/icons/shriradhakrishna-anveshaka-agni-logo.svg" width="144" height="144" alt="shriradhakrishna-anveshaka-agni" />
</p>

# Shriradhakrishna Anveshaka Agni (श्रीराधाकृष्ण अन्वेषक अग्नि | श्रीराधाकृष्ण-अन्वेषक-अग्निः)

<p align="center">
  <img alt="Engine: Mozilla GeckoView" src="https://img.shields.io/badge/Engine-Mozilla%20GeckoView-D84315?style=flat-square" />
  <img alt="Extensions: Firefox Add-ons (.xpi)" src="https://img.shields.io/badge/Extensions-Firefox%20Add--ons%20(.xpi)-FF8F00?style=flat-square" />
  <img alt="DevTools: On-Device + Firefox Remote" src="https://img.shields.io/badge/DevTools-On--Device%20%2B%20Firefox%20Remote-880E4F?style=flat-square" />
  <img alt="Auto-Updates: Upstream GeckoView + Obtainium" src="https://img.shields.io/badge/Auto--Updates-GeckoView%20%2B%20Obtainium-2E7D32?style=flat-square" />
  <img alt="License: GNU AGPLv3" src="https://img.shields.io/badge/License-GNU%20AGPLv3-1565C0?style=flat-square" />
  <img alt="UI: हिन्दी | English | संस्कृतम्" src="https://img.shields.io/badge/UI-%E0%A4%B9%E0%A4%BF%E0%A4%A8%E0%A5%8D%E0%A4%A6%E0%A5%80%20%7C%20English%20%7C%20%E0%A4%B8%E0%A4%82%E0%A4%B8%E0%A5%8D%E0%A4%95%E0%A5%83%E0%A4%A4%E0%A4%AE%E0%A5%8D-6A1B9A?style=flat-square" />
</p>

A privacy-hardened, lightweight, open-source Android & Tablet web browser built on **Mozilla GeckoView**, featuring native **Firefox WebExtension (`.xpi`) support**, a **desktop-grade on-device DevTools bridge** (official Chrome DevTools Frontend + `chobitsu` + privileged GeckoView WebExtension agent, plus native Firefox Remote Debugging), an **automated upstream GeckoView Stable update pipeline**, and a trilingual offline-first **Web Companion & Firefox Extension Toolkit PWA** at [`https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-anveshaka-agni/`](https://shriradhakrishnasharnam-informatics.github.io/shriradhakrishna-anveshaka-agni/).

---

## Side-by-Side Sibling Editions

| Edition | Engine | Android Package ID | Repository |
| :--- | :--- | :--- | :--- |
| **Shriradhakrishna Anveshaka Agni** (this repo) | Mozilla GeckoView (`MPL-2.0`) | `in.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni` | [shriradhakrishna-anveshaka-agni](https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni) |
| **Shriradhakrishna Anveshaka** | Chromium (`BSD-3-Clause`) | `in.shriradhakrishnasharnam.shriradhakrishna.anveshaka` | [shriradhakrishna-anveshaka](https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka) |

Both browsers use distinct Android package IDs and install/run **side-by-side** on the same smartphone or tablet without conflict.

---

## Key Features

1. **Adaptive Phone & Tablet UX** — Desktop-style top horizontal tab strip and full toolbar on `sw600dp+` tablets/landscape; thumb-friendly bottom omnibox and tab grid drawer on phones.
2. **Native Firefox WebExtension Support (`.xpi` & AMO)** — Install, audit permissions, enable/disable, open popups/options, and remove standard Firefox add-ons (`uBlock Origin`, `NoScript`, `Dark Reader`, custom MV2/MV3 `.xpi` packages) from `addons.mozilla.org` or local storage.
3. **Desktop-Grade On-Device Shriradhakrishna DevTools + Remote Debugging** —
   - `android/scripts/fetch-devtools-assets.sh` fetches and trims DevTools Frontend + `chobitsu` under 35 MB during CI/build.
   - `ShriradhakrishnaDevToolsLocalServer.kt` serves `assets/devtools/` over `127.0.0.1` with RFC 6455 WebSocket pairing per tab and `/json/list`.
   - Built-in privileged GeckoView WebExtension (`shriradhakrishna-devtools-agent`) hooks `webRequest`, `cookies`, `DOM`, `CSS`, `Overlay`, `Runtime/Console`, `Page`, and `DOMStorage`.
   - Resizable bottom/side split-screen pane on tablets and dedicated DevTools tab on phones, plus toggleable native GeckoView USB/Wi-Fi remote debugging (strictly gated OFF by default under Settings → Advanced → Developer Settings).
4. **Privacy Hardening & Nuclear Session Purge** — Strict Enhanced Tracking Protection, HTTPS-Only mode, DNS-over-HTTPS (DoH), WebRTC IP leak protection, per-site permission prompts, JSON Bookmark Export/Import, built-in Download Manager, and 1-tap **Session Purge** wiping tabs, cookies, cache, history, DOM storage, and IndexedDB.
5. **Trilingual UI (`hi` / `en` / `sa`) & Accessibility** — Full English, Hindi (`श्रीराधाकृष्ण अन्वेषक अग्नि`), and Classical Sanskrit (`श्रीराधाकृष्ण-अन्वेषक-अग्निः`) resources with `AppCompatDelegate.setApplicationLocales`, Light/Dark modes, and high-contrast Grayscale legibility.
6. **Automated Upstream GeckoView Updates & Obtainium** — Daily workflow checks Mozilla Maven metadata (`check-geckoview.sh`): patch/security point-releases bump `android/gradle/libs.versions.toml` and immediately publish a new GitHub Release + `SHA256SUMS.txt`; major milestone jumps open a labeled PR (`geckoview-update`) with automated compile verification.

---

## Obtainium Background Auto-Updates

- **1-Tap Add:** [Add Shriradhakrishna Anveshaka Agni to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni)
- **Config File:** [`docs/obtainium-shriradhakrishna-anveshaka-agni.json`](./docs/obtainium-shriradhakrishna-anveshaka-agni.json)


## Download & Automatic Updates

[![Get it on Obtainium](https://img.shields.io/badge/Get_it_on-Obtainium-7E57C2?style=for-the-badge&logo=android&logoColor=white)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni)
[![Latest GitHub Release](https://img.shields.io/github/v/release/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni?style=for-the-badge&label=GitHub%20Releases&color=E65100)](https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni/releases/latest)

### One-Click Setup with Obtainium (Recommended)
1. Install **[Obtainium](https://github.com/ImranR98/Obtainium/releases/latest)** on your Android device.
2. Tap the **Get it on Obtainium** badge above—it opens Obtainium with this repository pre-filled.
3. Tap **Add** → **Install** to receive automatic updates whenever a new GeckoView release is published.

### Manual Setup in Obtainium
If you prefer adding it manually:
- **App Source URL:** `https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni`
- **APK Filter (Optional):** `arm64-v8a\.apk$` *(recommended for modern 64-bit Android phones and tablets; omit to use the universal APK)*

### Direct APK & Integrity Verification
- Download `ShriradhakrishnaAnveshakaAgni-*-arm64-v8a.apk` (or `universal.apk`) directly from **[GitHub Releases](https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni/releases/latest)**.
- Verify your download against the attached `SHA256SUMS.txt`.
- **Package ID:** `in.shriradhakrishnasharnam.shriradhakrishna.anveshaka.agni` *(installs cleanly side-by-side with Chromium-based **Shriradhakrishna Anveshaka**)*.

---

## GitHub Actions Release Signing Secrets

Configure these repository secrets (**Settings → Secrets and variables → Actions**) for consistent release APK signing. If omitted, `.github/workflows/android-build.yml` cleanly falls back to building a debug-signed APK.

| Secret Name | Purpose |
| :--- | :--- |
| `KEYSTORE_B64` | Base64-encoded release `.jks` / `.keystore` file (`base64 -w0 release.keystore`) |
| `KEYSTORE_PASSWORD` | Password for the release keystore |
| `KEY_ALIAS` | Signing key alias inside the keystore |
| `KEY_PASSWORD` | Password for the signing key alias |

---

## Local Build Quickstart

```bash
# 1. Fetch & trim on-device DevTools frontend (<35 MB)
bash android/scripts/fetch-devtools-assets.sh

# 2. Check upstream GeckoView Stable release
bash android/scripts/check-geckoview.sh

# 3. Compile Android APKs (requires JDK 17+, Gradle 9.6+, Android SDK 37.0)
cd android
gradle assembleDebug
```

---

## License, Upstream Attribution & Contributor Agreement

- **License:** Verbatim **GNU Affero General Public License v3.0 (GNU AGPLv3)** in [`LICENSE`](./LICENSE).
- **Upstream & Trademark Notice:** 5-part notice including **Mozilla GeckoView (MPL-2.0)** attribution, Commercial Dual-Licensing, and AGPLv3 Section 7(e) Trademark Reservation in [`NOTICE.md`](./NOTICE.md) and [`NOTICE`](./NOTICE).
- **Contributor License Agreement:** All external contributions are governed by [`CLA.md`](https://github.com/Shriradhakrishnasharnam-Informatics/.github/blob/main/CLA.md) in `Shriradhakrishnasharnam-Informatics/.github`.

---

## Attribution

- **English:** A Shriradhakrishnasharnam Informatics Initiative
- **हिन्दी (Hindi):** श्रीराधाकृष्णशरणम् इन्फॉर्मेटिक्स का एक उपक्रम
- **संस्कृतम् (Classical Sanskrit):** श्रीराधाकृष्णशरणम् इन्फॉर्मेटिक्स इत्यस्य उपक्रमः
- **Source Code (GNU AGPLv3):** <https://github.com/Shriradhakrishnasharnam-Informatics/shriradhakrishna-anveshaka-agni>
- **Official Portal:** <https://shriradhakrishnasharnam-informatics.github.io/>

---

## Enterprise Adoption, Commercial Licensing & Custom Engineering

Using this project in a commercial product, private enterprise environment, or need custom automation or features built around it?

**Shriradhakrishnasharnam Informatics** provides **Commercial Dual-Licensing (AGPLv3 copyleft waivers)**, white-label deployments, private AI workflow automation, and dedicated engineering support.

- **[Book a 15-Min Discovery Call](https://cal.com/shriradhakrishnasharnam/15min)** — Fastest path to scope licensing, pilots, or custom builds
- **[Commercial License Terms](https://github.com/shriradhakrishnasharnam-informatics/.github/blob/main/COMMERCIAL-LICENSE.md)** — Proprietary, SaaS & OEM dual-licensing details
- **[Custom Engineering & Services](https://shriradhakrishnasharnam-informatics.github.io/#work-with-us)** — 7-day audits, 14-day sprints & enterprise engineering
- **[Direct Commercial Inquiry](mailto:shriradhakrishnasharnamji@gmail.com?subject=Commercial%20Inquiry%20-%20shriradhakrishna-anveshaka-agni)** — `shriradhakrishnasharnamji@gmail.com`

---

<div align="center">
  <picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/shriradhakrishnasharnam-informatics/.github/main/assets/shriradhakrishnasharnam-informatics-logo-dark.svg" />
  <source media="(prefers-color-scheme: light)" srcset="https://raw.githubusercontent.com/shriradhakrishnasharnam-informatics/.github/main/assets/shriradhakrishnasharnam-informatics-logo-light.svg" />
  <img alt="Shriradhakrishnasharnam Informatics" src="https://raw.githubusercontent.com/shriradhakrishnasharnam-informatics/.github/main/assets/shriradhakrishnasharnam-informatics-logo-light.svg" width="120" />
</picture>
  <p><strong>An Initiative of Shriradhakrishnasharnam Informatics — Shriradhakrishna Software Ecosystem</strong><br/>
  <span>श्रीराधाकृष्णशरणम् इन्फॉर्मेटिक्स का एक उपक्रम • श्रीराधाकृष्णशरणम् इन्फॉर्मेटिक्स इत्यस्य उपक्रमः</span><br/>
  <strong>Jai Shriradhakrishna • जय श्रीराधाकृष्णः</strong></p>
</div>
