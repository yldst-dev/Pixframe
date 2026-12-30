# Pixframe Agent Guide

This file is for coding agents working in this repo. It captures commands and conventions.

Repo layout
- `web/`: Desktop/Web app (React 19 + Vite 8 + TypeScript 6)
- `android/`: Native Android app (Kotlin + Jetpack Compose + Material 3 Expressive)
- `ios/`: Native iOS app (SwiftUI Liquid Glass + Kotlin Multiplatform + Skia + Xcode)
- `.skills/`: vendored agent skills (not required for builds)

## Build / Lint / Tests

### Root
```bash
npm run dev
```

### Web (`web/`)
```bash
cd web
npm ci
npm run dev
npm run lint
npx tsc -p tsconfig.json --noEmit
npm run build
npm run preview
```

### Android (`android/`)
```bash
cd android
./gradlew testDebugUnitTest lintDebug assembleDebug
```

### iOS (`ios/`)
```bash
cd ios
./gradlew :shared:jvmTest :shared:iosSimulatorArm64Test
xcodebuild -project Pixframe.xcodeproj -scheme App -configuration Release -sdk iphoneos -derivedDataPath build CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO build
```

### Narrow-scope web checks

ESLint a single file
```bash
cd web
npx eslint src/components/desktop-layout.tsx
```

Typecheck only (no bundle)
```bash
cd web
npx tsc -p tsconfig.json --noEmit
```

Security audit (production deps)
```bash
cd web
npm audit --omit=dev
```

## Release automation

Tag pushes create GitHub Releases automatically.
- Workflow: `.github/workflows/release.yml`
- Trigger: push a `v*.*.*` tag (example `v3.0.1`)

Recommended release flow (version bump -> tag -> release notes auto-generated):
1) Bump versions (keep them in sync)
   - `package.json` (root)
   - `web/package.json`
   - `android/app/build.gradle.kts` (`defaultVersionName`)
   - `ios/project.yml` (`MARKETING_VERSION`, regenerate with `xcodegen generate` or update `ios/Pixframe.xcodeproj`)
2) Commit the version bump
3) Create and push the tag `vX.Y.Z` (GitHub generates the Release + notes)

```bash
git commit -am "chore: release v3.0.1"
git tag -a v3.0.1 -m "v3.0.1"
git push origin main
git push origin v3.0.1
```

## Code Style & Conventions

### Formatting

Prettier lives in `web/.prettierrc`.
- `printWidth: 200`, `singleQuote: true`, `semi: true`, `tabWidth: 2`

### ESLint

Config (flat): `web/eslint.config.js`
- `@typescript-eslint/recommended`
- `react-hooks/rules-of-hooks` and `react-hooks/exhaustive-deps` are enabled
- `react-refresh/only-export-components` is enabled

`npm run lint` uses `--max-warnings 0`; do not introduce warnings.

### TypeScript

`web/tsconfig.json`:
- `strict: true`
- `noUnusedLocals`, `noUnusedParameters` enabled

Guidelines
- Avoid `any`. Prefer `unknown` + checks, or a narrow union type.
- Prefer browser-safe timers: `ReturnType<typeof setTimeout>`.
- Keep casts local; avoid `as any`.

### Imports

- Use ES module imports.
- Assume no path aliases; use relative imports under `src/`.
- Group imports: external libs first, then internal modules.

### Naming

- React components: `PascalCase`.
- Hooks: `useX`.
- Files: mostly kebab-case in web UI (`desktop-layout.tsx`, `drop-zone.tsx`). Keep consistent.
- Theme folders: numeric prefix + name (e.g. `07_STRAP/index.ts`). Preserve numbering.
- Boolean names: `isX`/`hasX`/`showX`/`enableX`/`disableX`.

### State management (Zustand in `web/`)

Stores live in `web/src/stores/**`.
- `web/src/stores/index.ts` re-exports the individual stores; there is no merged `useStore()` hook
- Prefer using specific stores: `useUIStore`, `usePhotoStore`, `useSettingsStore`
- Persist user preferences via `SafeStorage` (`web/src/utils/safe-storage`)

Photo/selection boundary conditions to always handle
- Empty list
- Deleting the selected photo
- Selected index out of range after mutation

### i18n

- Web translations: `web/src/locales/translations/{en,ja,ko,zh-CN}.json`
- Android translations: `android/app/src/main/res/values{,-ko,-ja,-zh-rCN}/strings.xml`
- iOS translations: `ios/shared/src/commonMain/kotlin/com/yldst/pixframe/ui/Strings.kt`
- When adding/changing UI strings, update all 4 supported locales (en/ja/ko/zh-CN).

### Error handling

- Wrap heavy async flows (HEIC conversion, EXIF parsing, canvas/Skia render, zip export, downloads) in `try/catch/finally`.
- Log with context (operation + file/theme).
- For user-facing errors, prefer translated messages and avoid leaking stack traces.
- Serialize safely: `error instanceof Error ? error.message : 'Unknown error'`.

### Performance

Image work is expensive.
- Avoid unnecessary re-renders; keep hook deps accurate.
- Prefer progress reporting via the UI store loading/progress state.
- Keep heavy modules isolated to enable lazy loading/code splitting.

## Pre-PR checklist

- `web/`: `npm run lint` then `npx tsc -p tsconfig.json --noEmit` then `npm run build`
- `android/`: `./gradlew testDebugUnitTest lintDebug assembleDebug`
- `ios/`: `./gradlew :shared:jvmTest` (plus `:shared:iosSimulatorArm64Test` and `xcodebuild` on macOS)
- `npm audit --omit=dev` in `web/` after dependency changes
- Ensure `.gitignore` rules are respected (e.g. `특허/` is local-only)
