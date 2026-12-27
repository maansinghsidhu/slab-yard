# 개인정보 처리방침 — SlabYard

**시행일:** 2026년 4월 1일  
**개발사:** Northfield Software LTD (`maanindersinghsidhu@gmail.com`)  
**등록 주소:** 89 Queens Head Road, Birmingham, UK

SlabYard (`com.northfield.slabyard`)는 오프라인 우선 콘크리트 체적, 철근 배근 및 타설 견적 산출 도구로 설계되었습니다. 당사는 데이터 수집을 최소화하며 타사 광고 SDK나 분석 추적기를 포함하지 않습니다.

## 1. 기기 내 로컬 저장소
- 현장 데이터, 슬래브/기초 계산 내역, 로컬 레미콘 공장 프리셋, 회사 견적서 레터헤드 설정은 Android Room 및 Jetpack DataStore를 사용하여 기기에 로컬로 저장됩니다.
- 기본 계산기, 철근 그리드, CSV/JSON/PDF 내보내기, Glance 홈 위젯 및 타설 타이머 알림은 인터넷 연결 없이, 강제 계정 생성 없이 완벽하게 작동합니다.

## 2. 선택적 클라우드 동기화 및 인증
- '동기화 & Pro'에서 명시적으로 **Google로 로그인**을 선택하는 경우, SlabYard는 시공사 계정 인증 목적으로만 Android Credential Manager 및 Firebase Authentication (`fleet-02-maani`, 테넌트 `slab-yard-te4h5`)을 사용합니다.
- **백업 업로드** 또는 **백업 다운로드**를 누르면 프로젝트 대장 및 공급업체 프리셋이 인증된 사용자 ID (`users/{uid}/projects`)로 격리된 명명된 Cloud Firestore 데이터베이스 (`slab-yard`)에 동기화됩니다.

## 3. 선택적 AI 사진 물량 산출
- Pro 사용자가 Android 사진 선택기를 통해 **스케치 사진 스캔**을 실행하면, 선택된 이미지는 콘크리트 치수, 철근 간격 및 yd당 단가를 편집 가능한 현장 클립보드로 추출하기 위해서만 Firebase AI Logic (`gemini-2.5-flash`)을 통해 전송됩니다.
- SlabYard는 백그라운드 사진 권한을 요청하지 않습니다 (`READ_MEDIA_IMAGES`는 요청되지 않으며, 사용자가 선택한 단일 사진에 대한 시스템 사진 선택기 URI 액세스만 사용합니다).

## 4. Google Play 결제
- 선택적 Pro 업그레이드 (`slabyard_pro_monthly`, `slabyard_pro_yearly`, `slabyard_pro_lifetime`)는 Google Play Billing 라이브러리에 의해서만독점 처리됩니다. Northfield Software LTD는 귀하의 결제 카드 세부 정보를 수신하거나 저장하지 않습니다.

## 5. 알림
- 알림 권한 (`POST_NOTIFICATIONS`)은 콘크리트 납품 및 가소성 경과 시간 동안 경고를 제공하기 위해 선택적 타설 스케줄 타이머를 시작할 때만 요청됩니다.

## 6. 데이터 삭제 및 연락처
- 앱 내에서 언제든지 로그아웃하거나 타설 항목을 삭제할 수 있습니다. 클라우드에 선택적으로 동기화된 프로젝트 기록의 삭제를 요청하려면 계정 이메일과 함께 `maanindersinghsidhu@gmail.com`으로 이메일을 보내주세요.
