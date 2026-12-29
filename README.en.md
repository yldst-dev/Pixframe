<div align="center">

# PixFrame

**Frame your photos with camera details.**

An open-source photo framing studio that preserves original image quality while composing clean gallery borders, EXIF shooting metadata, and camera brand logos.

<p><a href="README.md">한국어</a> &nbsp;|&nbsp; <a href="README.en.md"><strong>English</strong></a></p>

<p>
  <a href="https://github.com/yldst-dev/Pixframe/releases"><img src="https://img.shields.io/badge/version-2.3.0-111318?style=flat-square" alt="Version 2.3.0" /></a>
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk"><img src="https://img.shields.io/badge/Android-APK%20Download-C83226?style=flat-square" alt="Android APK Download" /></a>
  <img src="https://img.shields.io/badge/React-19-111318?style=flat-square" alt="React 19" />
  <img src="https://img.shields.io/badge/TypeScript-6-111318?style=flat-square" alt="TypeScript 6" />
  <img src="https://img.shields.io/badge/Vite-8-111318?style=flat-square" alt="Vite 8" />
  <img src="https://img.shields.io/badge/Capacitor-8-111318?style=flat-square" alt="Capacitor 8" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0-555B68?style=flat-square" alt="GPL-3.0 License" /></a>
</p>

<p><a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk">Download Android APK</a> &nbsp;|&nbsp; <a href="https://github.com/yldst-dev/Pixframe/releases">GitHub Releases</a> &nbsp;|&nbsp; <a href="CONTRIBUTING.md">Contributing</a> &nbsp;|&nbsp; <a href="https://github.com/yldst-dev/Pixframe/issues">Issues</a></p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.jpg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero-light.jpg" />
  <img src="docs/assets/hero-light.jpg" alt="PixFrame studio showcase" width="100%" />
</picture>

</div>

---

## Preview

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
    <td align="center"><strong>Landing Page (<code>/</code>)</strong></td>
    <td align="center"><strong>Desktop Editor Workspace (<code>/app</code>)</strong></td>
  </tr>
</table>

<details>
<summary>Mobile & Dark Mode Preview</summary>
<br />
<div align="center">
  <img src="docs/assets/preview-mobile.png" alt="PixFrame Mobile Dark Mode" width="320" />
</div>
</details>

---

## Highlights

| Area | Details |
| --- | --- |
| **16 Frame Themes** | Real-time preview and fine-grained customization across `Simple`, `Strap`, `Film`, `Monitor`, `Lightroom`, `Poster`, `Cinema Scope`, and more |
| **EXIF Parsing & Overrides** | Automatically reads camera maker, model, lens, 35mm equivalent focal length, aperture, shutter speed, ISO, and capture date with inline presets and manual overrides |
| **21 Camera Brand Logos** | Automatic light and dark logo matching for Apple, Canon, Contax, DJI, Epson, Fujifilm, GoldStar, Hasselblad, Leica, LG, Lumix, Mamiya, Nikon, Olympus, OM System, Pentax, Phase One, Ricoh, Samsung, Sigma, and Sony |
| **High-Resolution Export** | JPG/PNG export, quality control, fixed width (100-4000px), aspect-ratio cropping, watermark stamping, EXIF/PNG eXIf preservation, and multi-photo ZIP batch downloads |
| **Workflow & Lab Tools** | Drag-and-drop and clipboard image paste (`Cmd/Ctrl + V`), HEIC/HEIF conversion, visual template tag toggles, and Collage Lab (`/lab`) |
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
│   │   ├── images/landing/           # Studio 3D landing showcase assets
│   │   └── maker/{light,dark}/       # 21 camera brand logos (light & dark)
│   └── src/
│       ├── core/                     # EXIF parsing, Canvas rendering, PNG/JPG/ZIP export
│       ├── features/landing/         # 4-layer Clean Architecture (domain / application / infrastructure / presentation)
│       ├── themes/                   # 01_NO_FRAME through 16_SIMPLE renderers
│       ├── stores/                   # Zustand state stores (photo, settings, ui, toast)
│       └── locales/translations/     # en, ko, ja, zh-CN locale files
├── mobile/                           # Capacitor 8 native Android & iOS app
├── docs/                             # Architecture docs & README preview assets
├── .github/workflows/release.yml     # Automated Android APK & iOS AltStore IPA releases on tag push
├── Dockerfile                        # Node 22 build -> Nginx 1.28 static container
├── compose.yaml                      # Hardened read-only Docker Compose setup
└── nginx.conf                        # CSP, HSTS, COOP headers & SPA routing
```

### Routes (`web`)

| Path | Description |
| --- | --- |
| `/` | Single-section landing page (Web App launch, Android APK download, interactive frame preview) |
| `/app` | PixFrame photo framing workspace (desktop and mobile responsive) |
| `/lab` | Multi-photo Collage Lab with aspect-ratio presets |
| `/metadata` | Camera and lens metadata preset manager |
| `/sponsors` | Sponsors page |
| `/healthz` | Nginx health check endpoint |

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React 19, TypeScript 6, Vite 8, React Router 7 |
| **State & i18n** | Zustand 5, i18next 27, react-i18next 18 |
| **Styling & Typography** | Tailwind CSS 3, Pretendard Variable, Barlow |
| **Image & Metadata** | HTML5 Canvas API, ExifReader 4, `@jsquash/png`, `heic2any`, JSZip 3 |
| **Mobile & Release** | Capacitor 8 (Android APK, iOS AltStore IPA), GitHub Actions |
| **Hosting & Security** | Nginx 1.28, Docker, Vercel (CSP, HSTS, COOP, X-Frame-Options) |

---

## Getting Started

### Prerequisites

- Node.js 22+ (see [`.nvmrc`](.nvmrc))
- npm 10+

### Install & Run

```bash
git clone https://github.com/yldst-dev/Pixframe.git
cd Pixframe

npm install
(cd web && npm ci)
(cd mobile && npm ci)

npm run dev
```

Individual app checks:

```bash
cd web && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build
cd mobile && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build
```

---

## Mobile Builds & Releases

Pushing a `v*.*.*` tag triggers [`.github/workflows/release.yml`](.github/workflows/release.yml) to build and publish release artifacts:

- **Android**: [`Pixframe-android.apk`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk)
- **iOS (AltStore)**: [`altstore-source.json`](https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json) and `Pixframe-altstore.ipa`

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
