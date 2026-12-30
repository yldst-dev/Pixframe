# Contributing to PixFrame

PixFrame에 기여해 주셔서 감사합니다. 아래 절차에 따라 로컬 환경을 구성하고 검증을 마친 뒤 Pull Request를 열어 주세요.

## 개발 환경

- **Web (`web/`)**: Node.js 22 이상([`.nvmrc`](.nvmrc) 참고), npm 10 이상
- **Android (`android/`)**: JDK 21, Android SDK
- **iOS (`ios/`)**: macOS, JDK 21, Xcode

## 설치 및 실행

```bash
(cd web && npm ci)
npm run dev
```

플랫폼별 개발 및 테스트 명령어:

```bash
cd web && npm run dev
cd android && ./gradlew testDebugUnitTest lintDebug assembleDebug
cd ios && ./gradlew :shared:jvmTest :shared:iosSimulatorArm64Test
```

## 코드 규칙

- **포맷 (Web)**: `web/.prettierrc` 기준(`printWidth: 200`, `singleQuote: true`, `semi: true`, `tabWidth: 2`)을 따릅니다.
- **TypeScript**: `strict: true`, `noUnusedLocals`, `noUnusedParameters`가 활성화되어 있습니다. `any` 대신 구체적인 타입이나 `unknown` + 타입 가드를 사용합니다.
- **ESLint**: `npm run lint`는 `--max-warnings 0`으로 실행됩니다. 경고 없이 통과해야 합니다.
- **아키텍처**: 신규 웹 기능 모듈은 `domain` -> `application` -> `infrastructure` -> `presentation` 계층 분리(Clean Architecture)를 지향하고, 기존 코드는 현재 패턴을 유지합니다.
- **다국어(i18n)**: UI 문자열을 추가하거나 변경할 때는 `en`, `ko`, `ja`, `zh-CN` 4개 언어 키를 모두 동일하게 맞춥니다.
- **테마 추가**: 웹(`web/src/themes/`), Android(`android/`), iOS(`ios/`) 16종 프레임 동작 일관성을 유지합니다.

## PR 전 필수 검증

```bash
cd web && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build
cd android && ./gradlew testDebugUnitTest lintDebug assembleDebug
cd ios && ./gradlew :shared:jvmTest
```

웹 의존성을 변경한 경우 보안 감사를 함께 실행합니다.

```bash
cd web && npm audit --omit=dev
```
