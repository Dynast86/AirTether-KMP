# AirTether-KMP Roadmap & TODO

> 최종 업데이트: 2026-12-02 (기준 커밋: `39101f2`)
>
> 이 문서는 **AirTether-KMP**에서 앞으로 진행해야 할 작업을 우선순위별로 추적하고, 완료 시 체크박스를 최신화하기 위한 작업 기록 문서입니다.

---

## P0. 핵심 파이프라인 완성 & 실기기 검증 (최우선)

- [x] **Android `content://` URI 부분 읽기 및 EXIF/프리뷰 추출 지원**
  - `RandomAccessFileSlice.android.kt`에 `ContentResolver.openFileDescriptor(..., "r")` + `FileChannel` 기반 부분 읽기 및 파일 크기 조회 구현 (non-seekable 스트림 fallback 포함).
  - `FastRawPreviewExtractor.kt`에서 `content://` fallback 시 `SystemFileSystem` 대신 `readFileSlice`를 사용하도록 보완.
- [x] **Canon CR3 (ISOBMFF) 부분 읽기 최적화**
  - `IsobmffCr3Parser.parsePartial()` 구현: ISOBMFF 박스 헤더만 seek하며 50MB+ `mdat`를 스킵하고 `CMT1`~`CMT4` EXIF와 최대 `PRVW`/`THMB` JPEG만 선택적으로 추출.
  - `FastRawPreviewExtractorTest`에 50MB `mdat` 스킵(<512KB 읽기) 회귀 테스트 추가.
- [x] **FTP `advertisedHost` Wi-Fi IP 동적 갱신 지원**
  - `FtpIngestService`에 `hostProvider` 및 `refreshAdvertisedHost()` 추가, `AirTetherRuntime`에서 `::resolveLocalIpAddress` 연동 (`FtpIngestServiceJvmTest` 검증 완료).
- [ ] **Android USB-C PTP 실기기 E2E 검증** *(실기기 추후 진행)*
  - Nikon 바디 실기기 연결 후 `AndroidUsbPtpMonitor` 권한 획득, `UsbPtpTransport` 세션 수립, `GetEvent` 폴링(350ms), 신규 촬영 이미지 수신, LiveView 프레임 레이트 및 원격 셔터 동작 검증.
- [ ] **FTP (Port 2121/2122) 실기기 전송 안정성 검증** *(실기기 추후 진행)*
  - 대용량 RAW(50MB+) 연속 촬영 시 전송 안정성, 실패 재시도, Android `AirTetherFtpService` 백그라운드 유지 검증.
- [x] **Google Drive OAuth 2.0 + PKCE (`:core:google-drive`) 및 Desktop 로그인 검증**
  - `drive.file` 스코프 기반 `AirTether/<세션명>` 폴더 자동 생성 및 대용량 RAW Resumable 청크 업로드 구현 (`client_secret_*.json` 자동 인식, `SettingsDialog` 연동 완료).
- [ ] **Android Google OAuth 클라이언트 ID 발급 및 실기기 검증** *(맥미니 로컬 개발 환경에서 진행)*
  - 맥미니에서 `./gradlew :androidApp:signingReport` 실행 → `Variant: debug`의 **SHA-1 인증서 지문** 복사.
  - Google Cloud Console(`Google Auth Platform → 클라이언트 → + 클라이언트 만들기`)에서 유형 **Android** 선택, 패키지 이름 `com.dynast.airtether` + SHA-1 등록.
  - 생성된 Android 클라이언트 상세 → 고급 설정에서 **`맞춤 URI 스킴 사용(Enable custom URI scheme)`** 반드시 체크 (`com.dynast.airtether:/oauth2redirect` 콜백 수신용).
  - 맥미니 프로젝트 루트 `local.properties`에 `GOOGLE_OAUTH_ANDROID_CLIENT_ID=<발급된_ID>` 추가 후 Android 실기기에서 Custom Tabs 로그인 및 RAW 업로드 검증.
  - *(추후 Play Store 릴리즈 시 Release 키스토어 / Play 앱 서명 SHA-1으로 Android OAuth 클라이언트 1개 추가 등록 및 OAuth 동의 화면 프로덕션 게시/인증 진행)*
- [ ] **iOS 실기기 검증** *(실기기 추후 진행)*
  - Xcode 빌드 후 `IosNetworkIpBridge`(Wi-Fi IPv4 조회), `IosPhotoLibraryBridge`(`PHPhotoLibrary` 저장), FTP 수신 및 백그라운드/화면 잠금 정책 검증.
  - Google Cloud Console에서 iOS OAuth 클라이언트 ID 발급 후 `iosApp/Configuration/Config.xcconfig`의 `GOOGLE_OAUTH_IOS_CLIENT_ID` 입력 및 `ASWebAuthenticationSession` 로그인 검증.

---

## P1. 데이터 계층 · 메모리 · 성능 고도화

- [x] **이미지 로딩 및 캐싱 최적화 (Coil 3 Multiplatform 도입)**
  - `io.coil-kt.coil3:coil-compose:3.3.0` + `coil-network-ktor3` 도입 및 `App.kt`에 `setSingletonImageLoaderFactory` (메모리 캐시 25% + 디스크 캐시 + 크로스페이드) 구성.
  - `FilmstripPanel` (256px 썸네일), `MainViewerPanel` (2048px 프리뷰), `SettingsDialog` (Google 프로필 아바타)를 `AsyncImage` 기반으로 통합.
- [ ] **컬링 저장소 Room KMP(SQLite) 전환 및 세션 분리**
  - 현재 `LocalCullingRepository`는 `culling_index.tsv` 전체를 매 변경마다 덮어쓰는 구조.
  - 대량 사진 인덱싱, 필터링/정렬 성능, 동시성 안전성 및 다중 세션 이력 관리를 위해 Room KMP 마이그레이션 검토 및 구현.
- [ ] **Android MediaStore / 일괄 XMP 사이드카 내보내기**
  - 현재 Android `content://` 저장 시 `.xmp`가 앱 내부 `xmp/` 디렉토리로 fallback됨.
  - 사용자가 Lightroom/Capture One에서 바로 불러올 수 있도록 동일 폴더(SAF/MediaStore) 저장 또는 세션 단위 XMP 일괄 내보내기(Export) 기능 구현.

---

## P2. 기능 확장 & 사용자 경험(UX) 개선

- [x] **프로덕션 초기 상태와 데모/시뮬레이션 모드 분리**
  - `App.kt` 및 `TetheringViewModel` 기본값을 `autoSimulateInitialTransfer = false`, `seedMockItems = false`로 변경하여 빈 세션/이전 세션 복원으로 시작.
  - TopBar `DEMO ▾` 드롭다운 메뉴(`+ Simulate FTP Shot`, `Load Sample Session`, `Clear Sample Items`) 및 빈 화면 데모 로더로 분리.
- [x] **무선 PTP/IP (Wi-Fi, Port 15740) 및 테스트용 가상 폰 카메라 (`Phone -> Desktop/Tablet`)**
  - `VirtualNikonPtpServer` (`:core:nikon-ptp`) + Android Camera2 기반 `VirtualCameraActivity` (`:androidApp` `Phone Cam` 버튼) 구현.
  - `AirTetherRuntime.connectWifiPtp` + `TetheringTopBar` `Wi-Fi PTP` IP/Port 연결 다이얼로그 구현 (`VirtualNikonPtpServerTest` 루프백 LiveView/셔터/사진 수신 E2E 검증 완료).
  - *(추후 실제 Nikon Wi-Fi 바디 연동 시 표준 PTP/IP Init Command/Event 핸드셰이크 보완 예정)*
- [x] **컬링 & 뷰어 기능 고도화 (1차: 별점 0~5 스크롤·드래그, Pick/Reject, 컬러 라벨, 키보드 단축키)**
  - `StarRatingControl`: 별점 `0`(제거) 버튼, 가로 드래그 스크럽, 마우스 휠/트랙패드 스크롤 증감(`0..5`) 지원.
  - Pick/Reject 플래그(`CullingFlag`) & 컬러 라벨(`ColorLabel`) + 필름스트립 필터 + XMP(`xmp:Label`, `xmpDM:good`) 반영.
  - Desktop / 태블릿 외장 키보드 단축키 (`0~5` 별점, `P`/`X`/`U` 플래그, `6~9` 컬러 라벨, 방향키 이동, `Space` 1:1 줌, `E` EXIF 토글, `F` Live Follow 토글).
  - *(히스토그램 / 하이라이트 클리핑 / 포커스 피킹 오버레이는 추후 2차 진행)*
- [ ] **반응형 레이아웃 & FTP 연결 가이드 UI**
  - [x] TopBar FTP 상태 배지 클릭 시 **FTP 연결 가이드 다이얼로그** (`ftp://IP:2121` / IP 복사 버튼, 서버 시작/중지, 카메라 체크리스트) 구현.
  - [ ] 모바일/세로 화면 대응 반응형 레이아웃.
- [ ] **`:app-director` 시네마 모니터 모듈 통합 방향 확정**
  - `:app-director`의 OpenGL ES 3.0 3D LUT / 텔레메트리 HUD를 별도 앱으로 유지할지, `:shared` 메인 앱의 LiveView 모드로 통합할지 결정 후 정리.

---

## P3. 엔지니어링 품질 · CI/CD · 배포 준비

- [ ] **GitHub Actions CI 파이프라인 구축**
  - PR 및 `main` push 시 `:core:nikon-ptp:allTests`, `:shared:jvmTest`, `:shared:testAndroidHostTest`, `:androidApp:assembleDebug` 자동 검증.
- [ ] **실제 RAW 샘플 픽스처 기반 회귀 테스트 강화**
  - NEF / ARW / CR2 / CR3 / DNG 헤더 픽스처를 활용한 `FastRawPreviewExtractor` 성능(`<50ms`) 및 정확도 벤치마크 테스트 추가.
- [ ] **릴리즈 패키징 & 배포 준비**
  - Android 릴리즈 서명 / R8 규칙, 앱 아이콘 및 스플래시, Desktop 설치 패키지(DMG/MSI), iOS TestFlight 준비.

---

## 완료된 주요 마일스톤 (참고)

- [x] KMP 멀티모듈 아키텍처 및 `domain/port` DIP 인터페이스 정립 (`docs/ARCHITECTURE.md`)
- [x] 태블릿 가로 2패널 UI (28% 필름스트립 / 72% 메인 뷰어, 핀치/더블탭 줌, EXIF 오버레이, 별점 필터, 세션명 변경)
- [x] Ktor 기반 FTP 수신 서버 (Port 2121 / Passive 2122) 및 Android ForegroundService (`AirTetherFtpService`)
- [x] `:core:nikon-ptp` 통합, `NikonPtpSessionAdapter` (`GetEvent` 폴링 포함), Android USB-C 모니터 (`AndroidUsbPtpMonitor`)
- [x] TIFF/ISOBMFF 임베디드 JPEG & EXIF 추출기 (`FastRawPreviewExtractor`, `RandomAccessFileSlice`)
- [x] 로컬 컬링 영속화 (`LocalCullingRepository`), XMP 사이드카 생성 (`XmpSidecarGenerator`), 세션명-`PhotoStorage` 동기화
- [x] iOS 네이티브 브릿지 (`IosNetworkIpBridge`, `IosPhotoLibraryBridge`)
