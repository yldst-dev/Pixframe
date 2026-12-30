<div align="center">

# PixFrame

**Frame your photos with camera details.**

An open-source cross-platform photo framing studio that preserves original image quality while composing clean gallery borders, EXIF shooting metadata, and camera brand logos.

<p><a href="README.md">한국어</a> &nbsp;|&nbsp; <a href="README.en.md"><strong>English</strong></a></p>

<p>
  <a href="https://github.com/yldst-dev/Pixframe/releases"><img src="https://img.shields.io/badge/version-3.1.0-111318?style=flat-square" alt="Version 3.1.0" /></a>
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk"><img src="https://img.shields.io/badge/Android-APK-C83226?style=flat-square" alt="Android APK" /></a>
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-altstore.ipa"><img src="https://img.shields.io/badge/iOS-IPA%20%2F%20AltStore-111318?style=flat-square" alt="iOS IPA" /></a>
  <img src="https://img.shields.io/badge/SwiftUI-Liquid%20Glass-111318?style=flat-square" alt="SwiftUI Liquid Glass" />
  <img src="https://img.shields.io/badge/Kotlin-Compose-111318?style=flat-square" alt="Kotlin and Compose" />
  <img src="https://img.shields.io/badge/React-19-111318?style=flat-square" alt="React 19" />
  <img src="https://img.shields.io/badge/Vite-8-111318?style=flat-square" alt="Vite 8" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-555B68?style=flat-square" alt="GPL-3.0 License" /></a>
</p>

<p>
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk">Download Android APK</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-altstore.ipa">Download iOS IPA</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json">AltStore Source</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases">GitHub Releases</a> &nbsp;|&nbsp;
  <a href="CONTRIBUTING.md">Contributing</a>
</p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.jpg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero-light.jpg" />
  <img src="docs/assets/hero-light.jpg" alt="PixFrame Web, iOS, and Android studio preview" width="100%" />
</picture>

</div>

---

## Preview

### Web Studio

<table>
  <tr>
    <td width="50%">
      <img src="docs/assets/preview-landing.png" alt="PixFrame Landing Page" width="100%" />
    </td>
    <td width="50%">
      <img src="docs/assets/preview-workspace.png" alt="PixFrame Desktop Workspace" width="100%" />
    </td>
  </tr>
  <tr>
    <td align="center"><strong>Landing Page (<code>/</code>) — OS-Aware Downloads</strong></td>
    <td align="center"><strong>Desktop Editor Workspace (<code>/app</code>)</strong></td>
  </tr>
</table>

### Native iOS App (SwiftUI Liquid Glass + Kotlin Multiplatform + Skia)

<table>
  <tr>
    <td width="33%" align="center">
      <img src="docs/assets/preview-ios-strap.png" alt="PixFrame iOS Strap theme" width="100%" />
    </td>
    <td width="33%" align="center">
      <img src="docs/assets/preview-ios-oneline.png" alt="PixFrame iOS One line theme" width="100%" />
    </td>
    <td width="33%" align="center">
      <img src="docs/assets/preview-ios-dark.png" alt="PixFrame iOS Dark Mode" width="100%" />
    </td>
  </tr>
  <tr>
    <td align="center"><strong>iOS <code>Strap</code> Frame (Sony EXIF)</strong></td>
    <td align="center"><strong>iOS <code>One line</code> Frame</strong></td>
    <td align="center"><strong>iOS Dark Mode Home</strong></td>
  </tr>
</table>

### Native Android App (Kotlin + Jetpack Compose + Material 3 Expressive)

<table>
  <tr>
    <td width="27%" align="center">
      <img src="docs/assets/preview-android-hero.png" alt="PixFrame Android Home" width="100%" />
    </td>
    <td width="46%" align="center">
      <img src="docs/assets/preview-android-fold.png" alt="PixFrame Android Foldable two-pane editor" width="100%" />
    </td>
    <td width="27%" align="center">
      <img src="docs/assets/preview-android-update.png" alt="PixFrame Android Auto-Update Modal" width="100%" />
    </td>
  </tr>
  <tr>
    <td align="center"><strong>Material 3 Expressive Home</strong></td>
    <td align="center"><strong>Foldable Two-Pane Editor</strong></td>
    <td align="center"><strong>Auto-Update &amp; SHA-256 Verification</strong></td>
  </tr>
</table>

---

## Highlights

| Area | Details |
| --- | --- |
| **16 Frame Themes** | Real-time preview and fine-grained customization across `Simple`, `Strap`, `Film`, `Monitor`, `Lightroom`, `Poster`, `Cinema Scope`, and more |
| **EXIF Parsing & Overrides** | Automatically reads camera maker, model, lens, 35mm equivalent focal length, aperture, shutter speed, ISO, and capture date with inline presets and manual overrides |
| **21 Camera Brand Logos** | Automatic light and dark logo matching (42 assets) for Apple, Canon, Contax, DJI, Epson, Fujifilm, GoldStar, Hasselblad, Leica, LG, Lumix, Mamiya, Nikon, Olympus, OM System, Pentax, Phase One, Ricoh, Samsung, Sigma, and Sony |
| **High-Resolution Export & EXIF Preservation** | JPG/PNG export, quality control, fixed width, aspect-ratio cropping, watermark stamping, byte-level JPEG APP1 and PNG `eXIf` preservation, and multi-photo ZIP batch downloads |
| **True Native Mobile Apps** | Kotlin + Jetpack Compose Android app (Material 3 Expressive, Material You, haptics, adaptive portrait/landscape/foldable layouts, Lightbox zoom, auto-update modal) and SwiftUI Liquid Glass + Kotlin Multiplatform + Skia iOS app (Apple ImageIO, PhotosUI, PHPhotoLibrary, Taptic Engine) |
| **4 Languages & Dual Themes** | English, 한국어, 日本語, and 简体中文 localization with Pretendard Variable typography and Light/Dark modes |

---

## Built-in Themes (16)

| Theme | Description | Theme | Description |
| --- | --- | --- | --- |
| **No frame** | Original image without a border | **Film** | Vintage film-inspired layout |
| **Just frame** | Solid gallery border without text | **Monitor** | Camera monitor HUD style |
| **Simple** | Minimal border with clean metadata | **Lightroom** | Lightroom-inspired frame layout |
| **Strap** | Brand logo with 4-corner EXIF strap | **Custom One Line** | Custom single-line text |
| **One line** | Single-line bottom EXIF bar | **Custom Two Line** | Custom two-line text |
| **Two line** | Two-line bottom EXIF bar | **Poster** | Title, description, and tag poster |
| **Shot on one line** | `Shot on` label with one-line EXIF | **Tip** | Compact bottom tip card |
| **Shot on two line** | `Shot on` label with two-line EXIF | **Cinema Scope** | Cinemascope letterbox framing |

---

## Repository Structure

```text
Pixframe/
├── web/                              # Responsive desktop & mobile web app (React 19 + Vite 8)
│   ├── public/
│   │   ├── fonts/pretendard/         # Pretendard Variable WOFF2
│   │   ├── images/landing/           # Real-device landing showcase screenshots
│   │   └── maker/{light,dark}/       # 21 camera brand logos (42 light & dark assets)
│   └── src/
│       ├── core/                     # EXIF parsing, Canvas rendering, PNG/JPG/ZIP export
│       ├── features/landing/         # 4-layer Clean Architecture (OS-aware APK/IPA download, SHA-256)
│       ├── themes/                   # 01_NO_FRAME through 16_SIMPLE renderers
│       ├── stores/                   # Zustand state stores (photo, settings, ui, toast)
│       └── locales/translations/     # en, ko, ja, zh-CN locale files
├── android/                          # Native Android app (Kotlin + Jetpack Compose + Material 3 Expressive)
├── ios/                              # Native iOS app (SwiftUI Liquid Glass + Kotlin Multiplatform + Skia)
├── docs/                             # Architecture docs & README preview screenshots
├── scripts/                          # APK SHA-256 checksum & AltStore source JSON generators
├── .github/workflows/release.yml     # Automated Android APK & iOS AltStore IPA releases on tag push
├── Dockerfile                        # Node 22 build -> Nginx 1.28 static container
├── compose.yaml                      # Hardened read-only Docker Compose setup
└── nginx.conf                        # CSP, HSTS, COOP headers & SPA routing
```

### Routes (`web`)

| Path | Description |
| --- | --- |
| `/` | Landing page (OS-aware APK/IPA download, SHA-256 verification, iOS/Android/Web live screenshot showcase) |
| `/app` | PixFrame photo framing workspace |
| `/lab` | Multi-photo Collage Lab with aspect-ratio presets |
| `/metadata` | Camera and lens metadata preset manager |
| `/sponsors` | Sponsors page |
| `/healthz` | Nginx health check endpoint |

---

## Tech Stack

| Platform | Technologies |
| --- | --- |
| **Web (`web/`)** | React 19, TypeScript 6, Vite 8, React Router 7, Zustand 5, i18next 27, Tailwind CSS 3, ExifReader 4, `@jsquash/png`, `heic2any`, JSZip 3 |
| **Android (`android/`)** | Kotlin, Jetpack Compose, Material 3 Expressive, Material You, DataStore, Android Graphics, Coroutines, GitHub Releases auto-update |
| **iOS (`ios/`)** | SwiftUI (iOS 26 Liquid Glass), Kotlin Multiplatform, Skia (Skiko), Apple ImageIO, PhotosUI, PHPhotoLibrary, Taptic Engine, Xcode |
| **Release & Hosting** | GitHub Actions (Android APK + SHA-256, iOS AltStore IPA), Nginx 1.28, Docker, Vercel |

---

## Getting Started

### Web App (`web/`)

Requires Node.js 22+ (see [`.nvmrc`](.nvmrc)) and npm 10+.

```bash
git clone https://github.com/yldst-dev/Pixframe.git
cd Pixframe

(cd web && npm ci)
npm run dev
```

Web verification commands:

```bash
cd web && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build
```

### Android App (`android/`)

Requires JDK 21 and Android SDK.

```bash
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug
```

### iOS App (`ios/`)

Requires macOS, JDK 21, and Xcode.

```bash
cd ios
./gradlew :shared:jvmTest :shared:iosSimulatorArm64Test
xcodebuild -project Pixframe.xcodeproj -scheme App -configuration Release -sdk iphoneos -derivedDataPath build CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
```

---

## Mobile Builds & Releases

Pushing a `v*.*.*` tag triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to build and publish native release artifacts:

- **Android**: [`Pixframe-android.apk`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk) and [`Pixframe-android.apk.sha256`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk.sha256)
- **iOS (AltStore)**: [`Pixframe-altstore.ipa`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-altstore.ipa) and [`altstore-source.json`](https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json)

---

## Deployment

### Docker / Dokploy

The root [`Dockerfile`](Dockerfile) builds `web/` and serves it with Nginx 1.28 on port `8080` (`/healthz` health check).

```bash
docker compose up -d --build
```

### Vercel

Set the root directory to `web` and build command to `npm run build`. Security headers and SPA rewrites are configured in [`web/vercel.json`](web/vercel.json).

---

## Contributing & License

- See [CONTRIBUTING.md](CONTRIBUTING.md) for development guidelines and PR verification steps.
- Licensed under the [GNU General Public License v3.0](LICENSE).
