# Google Drive OAuth 2.0 연동 설정 가이드 (AirTether-KMP)

AirTether는 `:core:google-drive` 모듈에서 **표준 OAuth 2.0 + PKCE**와 **`drive.file` 스코프**를 사용해 Android / iOS / Desktop 전 플랫폼에서 RAW/JPG 파일을 `내 드라이브 / AirTether / <세션명>` 폴더에 백업합니다.

> **보안 원칙**: OAuth Client ID / Secret은 Git 저장소에 커밋하지 않고 `local.properties`, 환경 변수 또는 로컬 Xcode 설정으로 주입합니다.

---

## 1. Google Cloud Console 공통 설정
1. [Google Cloud Console](https://console.cloud.google.com/)에서 프로젝트 생성 (또는 기존 프로젝트 선택)
2. **API 및 서비스 → 라이브러리**에서 **Google Drive API** 사용 설정
3. **Google Auth Platform (OAuth 동의 화면)** 구성:
   - 대상(Audience): 개발 중에는 **외부(테스트)** 선택 후 본인 구글 계정을 **테스트 사용자**에 추가
   - 범위(Scopes): `https://www.googleapis.com/auth/drive.file`, `openid`, `email`, `profile`

---

## 2. 플랫폼별 OAuth 2.0 클라이언트 ID 발급

### A. Android
- 유형: **Android**
- 패키지 이름: `com.dynast.airtether`
- SHA-1 인증서 지문:
  ```bash
  ./gradlew :androidApp:signingReport
  ```
- 프로젝트 루트의 `local.properties`에 추가:
  ```properties
  GOOGLE_OAUTH_ANDROID_CLIENT_ID=여기에_안드로이드_클라이언트_ID.apps.googleusercontent.com
  ```
- 리다이렉트 URI(자동 등록됨): `com.dynast.airtether:/oauth2redirect`

### B. Desktop (JVM)
- 유형: **데스크톱 앱(Desktop app)**
- **방법 1 (가장 간단)**: Google Cloud Console에서 받은 `client_secret_*.json` 파일을 **프로젝트 루트**(또는 `~/.airtether/`)에 그대로 복사해 두면 자동으로 인식합니다. *(이미 `.gitignore`에 포함되어 있어 Git에 올라가지 않습니다.)*
- **방법 2 (`local.properties` 또는 환경 변수)**:
  ```properties
  GOOGLE_OAUTH_DESKTOP_CLIENT_ID=여기에_데스크톱_클라이언트_ID.apps.googleusercontent.com
  GOOGLE_OAUTH_DESKTOP_CLIENT_SECRET=여기에_데스크톱_클라이언트_시크릿
  ```
- 리다이렉트 URI: 실행 시 `http://127.0.0.1:<랜덤포트>/callback` 루프백을 자동 바인딩합니다.

### C. iOS
- 유형: **iOS**
- Bundle ID: `iosApp/Configuration/Config.xcconfig`의 `PRODUCT_BUNDLE_IDENTIFIER`와 동일하게 등록
- `iosApp/Configuration/Config.xcconfig` (로컬 전용, 커밋 주의)에 입력:
  ```xcconfig
  GOOGLE_OAUTH_IOS_CLIENT_ID=여기에_iOS_클라이언트_ID.apps.googleusercontent.com
  ```
- 리다이렉트 URI: `com.dynast.airtether:/oauth2redirect` (`Info.plist`에 등록 완료)
