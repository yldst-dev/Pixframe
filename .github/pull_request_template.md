## 변경 요약

- 무엇을 왜 변경했는지 간단히 적어 주세요.

## 변경 영역

- [ ] `web/` (데스크톱 / 웹)
- [ ] `android/` (Kotlin Android 네이티브)
- [ ] `ios/` (SwiftUI Liquid Glass + Kotlin Multiplatform iOS 네이티브)
- [ ] 테마 / EXIF / 렌더링
- [ ] 문서 / 인프라 / CI

## 확인 사항

- [ ] `cd web && npm run lint && npx tsc -p tsconfig.json --noEmit && npm run build` 통과
- [ ] `cd android && ./gradlew testDebugUnitTest lintDebug assembleDebug` 통과 (Android 변경 시)
- [ ] `cd ios && ./gradlew :shared:jvmTest` 통과 (iOS 변경 시)
- [ ] UI 문자열 변경 시 `en`, `ko`, `ja`, `zh-CN` 4개 언어 키 동기화 완료
- [ ] UI 변경이 있는 경우 전/후 스크린샷 첨부

## 스크린샷

UI 변경 사항이 있다면 전/후 스크린샷을 첨부해 주세요.
