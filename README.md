<div align="center">

# PixFrame

**사진과 촬영 정보를 하나의 프레임으로.**

원본 화질은 그대로 유지하면서 EXIF 촬영 정보와 카메라 브랜드 로고를 깔끔하게 입혀 내보내는 오픈소스 크로스 플랫폼 사진 프레임 스튜디오입니다.

<p><a href="README.md"><strong>한국어</strong></a> &nbsp;|&nbsp; <a href="README.en.md">English</a></p>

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
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk">Android APK 다운로드</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-altstore.ipa">iOS IPA 다운로드</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json">AltStore 소스</a> &nbsp;|&nbsp;
  <a href="https://github.com/yldst-dev/Pixframe/releases">GitHub Releases</a> &nbsp;|&nbsp;
  <a href="CONTRIBUTING.md">기여 가이드</a>
</p>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.jpg" />
  <source media="(prefers-color-scheme: light)" srcset="docs/assets/hero-light.jpg" />
  <img src="docs/assets/hero-light.jpg" alt="PixFrame Web, iOS, and Android studio preview" width="100%" />
</picture>

</div>

---

## 미리보기

### 웹 스튜디오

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
    <td align="center"><strong>랜딩페이지 (<code>/</code>) · OS 자동 감지 다운로드</strong></td>
    <td align="center"><strong>데스크톱 편집 워크스페이스 (<code>/app</code>)</strong></td>
  </tr>
</table>

### iOS 네이티브 앱 (SwiftUI Liquid Glass + Kotlin Multiplatform + Skia)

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
    <td align="center"><strong>iOS <code>Strap</code> 프레임 (Sony EXIF)</strong></td>
    <td align="center"><strong>iOS <code>One line</code> 프레임</strong></td>
    <td align="center"><strong>iOS 다크 모드 홈</strong></td>
  </tr>
</table>

### Android 네이티브 앱 (Kotlin + Jetpack Compose + Material 3 Expressive)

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
    <td align="center"><strong>Material 3 Expressive 홈</strong></td>
    <td align="center"><strong>폴더블 2패널 적응형 편집기</strong></td>
    <td align="center"><strong>자동 업데이트 및 SHA-256 검증</strong></td>
  </tr>
</table>

---

## 주요 기능

| 영역 | 설명 |
| --- | --- |
| **16종 프레임 테마** | 미니멀한 `Simple`, 브랜드 로고를 배치하는 `Strap`, 필름·모니터·Lightroom·포스터·시네마스코프까지 16종 레이아웃과 실시간 미리보기 제공 |
| **EXIF 자동 추출 및 편집** | 제조사, 카메라 모델, 렌즈, 35mm 환산 화각, 조리개, 셔터 속도, ISO, 촬영 일시를 자동 파싱하며 누락된 항목은 프리셋이나 직접 입력으로 보완 가능 |
| **21개 카메라 브랜드 로고** | Apple, Canon, Contax, DJI, Epson, Fujifilm, GoldStar, Hasselblad, Leica, LG, Lumix, Mamiya, Nikon, Olympus, OM System, Pentax, Phase One, Ricoh, Samsung, Sigma, Sony 라이트·다크 로고 42종 자동 매칭 |
| **고해상도 내보내기 및 EXIF 보존** | JPG/PNG 포맷, 품질 조절, 긴 변 고정 너비, 비율 크롭, 워터마크, JPEG APP1 및 PNG `eXIf` 바이트 단위 원본 EXIF 보존, 다중 사진 일괄 ZIP 다운로드 |
| **완전 네이티브 모바일 앱** | Android(Jetpack Compose + Material 3 Expressive + Material You + 고급 햅틱)와 iOS(SwiftUI Liquid Glass + Kotlin Multiplatform + Skia + Apple ImageIO/PhotosUI/Taptic Engine) 네이티브 구현, 세로·가로·폴더블·iPad 적응형 레이아웃, Lightbox 확대, 자동 업데이트 모달 지원 |
| **다국어 및 듀얼 테마** | 한국어, English, 日本語, 简体中文 4개 언어와 Pretendard Variable 타이포그래피, 라이트·다크 모드 지원 |

---

## 지원 프레임 테마 (16종)

| 테마 | 설명 | 테마 | 설명 |
| --- | --- | --- | --- |
| **No frame** | 프레임 없이 원본 이미지만 내보내기 | **Film** | 필름 사진 감성의 빈티지 레이아웃 |
| **Just frame** | 텍스트 없이 깔끔한 단색 여백만 추가 | **Monitor** | 카메라 모니터 화면 스타일 |
| **Simple** | 정돈된 미니멀 여백과 간결한 정보 배치 | **Lightroom** | Lightroom 인터페이스 감성 프레임 |
| **Strap** | 21개 브랜드 로고와 4분할 EXIF 스트랩 | **Custom One Line** | 사용자 지정 한 줄 문구 |
| **One line** | 하단 한 줄 EXIF 정보 표기 | **Custom Two Line** | 사용자 지정 두 줄 문구 |
| **Two line** | 하단 두 줄 EXIF 정보 표기 | **Poster** | 제목·설명·태그를 담는 포스터 스타일 |
| **Shot on one line** | `Shot on` 문구와 한 줄 EXIF 조합 | **Tip** | 하단 팁 형태의 정보 카드 |
| **Shot on two line** | `Shot on` 문구와 두 줄 EXIF 조합 | **Cinema Scope** | 시네마스코프 비율 레터박스 프레임 |

---

## 프로젝트 구조

```text
Pixframe/
├── web/                              # 데스크톱·모바일 반응형 웹 앱 (React 19 + Vite 8)
│   ├── public/
│   │   ├── fonts/pretendard/         # Pretendard Variable WOFF2
│   │   ├── images/landing/           # 랜딩페이지 실기기 스크린샷 쇼케이스
│   │   └── maker/{light,dark}/       # 21개 카메라 브랜드 로고 (라이트/다크 42종)
│   └── src/
│       ├── core/                     # EXIF 파싱, Canvas 렌더링, PNG/JPG/ZIP 내보내기
│       ├── features/landing/         # 4계층 Clean Architecture (OS 감지 APK/IPA 다운로드, SHA-256)
│       ├── themes/                   # 01_NO_FRAME ~ 16_SIMPLE 프레임 렌더러
│       ├── stores/                   # Zustand 상태 저장소 (photo, settings, ui, toast)
│       └── locales/translations/     # en, ko, ja, zh-CN 4개 언어 번역
├── android/                          # Kotlin + Jetpack Compose + Material 3 Expressive Android 앱
├── ios/                              # SwiftUI Liquid Glass + Kotlin Multiplatform + Skia iOS 앱
├── docs/                             # 설계 문서 및 README 스크린샷 에셋
├── scripts/                          # APK SHA-256 체크섬 및 AltStore 소스 JSON 생성 스크립트
├── .github/workflows/release.yml     # 태그 푸시 시 Android APK 및 iOS AltStore IPA 자동 릴리스
├── Dockerfile                        # Node 22 빌드 -> Nginx 1.28 정적 서빙
├── compose.yaml                      # read-only 루트 및 최소 권한 Docker Compose 구성
└── nginx.conf                        # CSP, HSTS, COOP 보안 헤더 및 SPA 라우팅
```

### 주요 라우트 (`web`)

| 경로 | 역할 |
| --- | --- |
| `/` | 랜딩페이지 (OS 자동 감지 APK/IPA 다운로드, SHA-256 검증, iOS/Android/Web 실화면 미리보기) |
| `/app` | PixFrame 사진 편집 워크스페이스 |
| `/lab` | 여러 사진을 격자로 합치는 콜라주 실험실 |
| `/metadata` | 카메라·렌즈 메타데이터 프리셋 관리 |
| `/sponsors` | 후원자 안내 페이지 |
| `/healthz` | Nginx 헬스 체크 엔드포인트 |

---

## 기술 스택

| 플랫폼 | 기술 |
| --- | --- |
| **Web (`web/`)** | React 19, TypeScript 6, Vite 8, React Router 7, Zustand 5, i18next 27, Tailwind CSS 3, ExifReader 4, `@jsquash/png`, `heic2any`, JSZip 3 |
| **Android (`android/`)** | Kotlin, Jetpack Compose, Material 3 Expressive, Material You, DataStore, Coil/Android Graphics, Coroutines, GitHub Releases 자동 업데이트 |
| **iOS (`ios/`)** | SwiftUI (iOS 26 Liquid Glass), Kotlin Multiplatform, Skia (Skiko), Apple ImageIO, PhotosUI, PHPhotoLibrary, Taptic Engine, Xcode |
| **Release & Hosting** | GitHub Actions (Android APK + SHA-256, iOS AltStore IPA), Nginx 1.28, Docker, Vercel |

---

## 시작하기

### 웹 앱 (`web/`)

Node.js 22 이상([`.nvmrc`](.nvmrc) 참고)과 npm 10 이상이 필요합니다.

```bash
git clone https://github.com/yldst-dev/Pixframe.git
cd Pixframe

(cd web && npm ci)
npm run dev
```

웹 검증 명령어:

```bash
cd web && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build
```

### Android 앱 (`android/`)

JDK 21과 Android SDK가 필요합니다.

```bash
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug
```

### iOS 앱 (`ios/`)

macOS, JDK 21, Xcode가 필요합니다.

```bash
cd ios
./gradlew :shared:jvmTest :shared:iosSimulatorArm64Test
xcodebuild -project Pixframe.xcodeproj -scheme App -configuration Release -sdk iphoneos -derivedDataPath build CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
```

---

## 모바일 앱 설치 및 릴리스

`v*.*.*` 형식의 Git 태그를 푸시하면 [`.github/workflows/release.yml`](.github/workflows/release.yml)가 Android APK와 iOS AltStore IPA를 자동 빌드해 GitHub Release에 첨부합니다.

- **Android**: [`Pixframe-android.apk`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk) / [`Pixframe-android.apk.sha256`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-android.apk.sha256)
- **iOS (AltStore)**: [`Pixframe-altstore.ipa`](https://github.com/yldst-dev/Pixframe/releases/latest/download/Pixframe-altstore.ipa) / [`altstore-source.json`](https://github.com/yldst-dev/Pixframe/releases/latest/download/altstore-source.json)

---

## 배포

### Docker / Dokploy

루트 [`Dockerfile`](Dockerfile)은 `web/`을 빌드해 Nginx 1.28 정적 서버(내부 포트 `8080`, 헬스 체크 `/healthz`)로 서빙합니다.

```bash
docker compose up -d --build
```

기본 바인딩은 `127.0.0.1:8080`이며 외부 인터페이스에 열려면 `PIXFRAME_BIND=0.0.0.0`을 지정합니다.

### Vercel

프로젝트 루트 디렉터리를 `web`으로 지정하고 기본 빌드 명령어(`npm run build`)를 사용합니다. 보안 헤더와 SPA 리라이트는 [`web/vercel.json`](web/vercel.json)에 정의되어 있습니다.

---

## 기여 및 라이선스

- 기여 방법과 PR 체크리스트는 [CONTRIBUTING.md](CONTRIBUTING.md)를 참고해 주세요.
- 이 프로젝트는 [GNU General Public License v3.0](LICENSE) 라이선스를 따릅니다.
