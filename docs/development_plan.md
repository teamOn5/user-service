# user-service 개발 계획 · 이슈 백로그 (마이페이지)

> API는 [profile_api_spec.md](profile_api_spec.md)를 따른다. 결정 사항(D-xx)을 바꾸면 명세도 같이 고친다.
> 운영 방식은 order-service `docs/development_plan.md`와 같다. 구조는 이 저장소의 **헥사고날**을 유지한다.

## 운영 규칙

- GitHub 이슈는 **미리 만들지 않는다.** 개발자가 `U-xx 진행`처럼 요청할 때 그 항목 **하나만** 이슈로 발행한다.
- 발행 전에 최신 `develop`과 선행 작업(아래 [타 팀 요청](#타-팀-요청)) 상태를 확인하고, 달라진 범위는 이슈 본문에 반영한다. 선행이 안 됐으면 `local` 대체 구현으로 갈지 먼저 묻는다.
- 발행하면 표의 `이슈` 칸에 번호를, `상태` 칸을 `진행`으로 바꾼다. PR이 머지되면 `완료`로 바꾼다.
- 이슈 제목 `[{타입 대문자}] {한글 설명}` (이 저장소 기존 형식, 예: `[FEAT] 배송지 API`), 본문 `### summary` / `### changes` / `### background`. PR 제목은 `{타입} : {한글 설명} (#{이슈})`.
- PR 1건은 변경 파일 20개 이하, 추가+삭제 500줄 이하. 넘으면 구현 전에 알리고 PR stack(`{타입}/#{이슈}-{이름}-{순번}`, 제목 끝 `[n/N]`)으로 나눈다.
- 상태: `대기`(바로 착수 가능) · `선행 필요`(타 팀 작업 필요, local 대체 구현 가능) · `보류`(정책 미결정) · `진행` · `완료`

## 확정 사항

| 항목 | 결정 |
|---|---|
| 서비스 ID | `user-profile-service` (Eureka) |
| 라우팅 | Gateway 경로 직접 라우팅 `/api/v1/profiles/**`. 마이페이지 API는 모두 이 아래에 둔다 (배송지 `/me/addresses`, 최근 본 콘텐츠 `/me/recent-views`) |
| 내부 API | `/internal/profiles` (auth-service), `/internal/users/{accountUuid}/addresses/**` (order-service US-1, order 계약 그대로) |
| 패키지 | auth-service와 같은 레이어 우선 헥사고날: `domain` / `application(port.in, port.out, service, view)` / `adapter(in.web(docs, dto), in.kafka, in.scheduler, out.persistence, out.redis, out.storage)`. 기능은 클래스 이름으로 구분 (#45) |
| 프로필 테이블 | 구매자 `user_profiles`, 판매자 `seller_profiles`로 나누고 같은 마이페이지·같은 API로 보여 준다 |
| 계정 데이터 | 로그인 아이디·이메일·비밀번호·가입일·탈퇴는 auth-service 소유. user-service에 만들지 않는다 |
| 구독 피드 · 쿠폰 · 알림 | 각 소유 서비스 API를 프론트가 직접 부른다. user-service는 요약 숫자(#34 읽기 모델)만 만든다 |
| 에러 코드 | `PROFILE`, `ADDRESS`, `RECENTVIEW` 접두어 + 4자리 (`ErrorCodeValidator`) |

## 끝난 작업

| 이슈 | 내용 |
|---|---|
| #32 | 프로필 등급 표시(`grade_label`) 제거, V2 |
| #34 | 대시보드 읽기 모델(V3)과 Kafka Consumer, `GET /api/v1/profiles/me/dashboard/summary` |
| #36 | 연락처 없이 프로필 개설 허용 |

## 결정 사항

2026-12-11 확정. 바꿀 때는 개발자 승인 후 이 표와 명세를 함께 고친다.

| 키 | 항목 | 결정 | 채택하지 않은 안 | 적용 항목 |
|---|---|---|---|---|
| D-1 | 판매자 프로필 컬럼 · 닉네임 유일성 | `seller_profiles`는 `user_profiles`와 같은 기본 컬럼만 둔다. 닉네임은 공용 `profile_nicknames(nickname PK, account_uuid UK)`로 두 테이블을 합쳐 유일하게 한다 | (b) 테이블별 UNIQUE만 (구매자·판매자 같은 닉네임 허용) (c) 판매자 전용 컬럼 추가 — 사업자 정보는 shop-service 소유라 추천하지 않음 | U-02 |
| D-2 | 어느 테이블을 볼지 | `X-User-Role`로 고른다 (`MEMBER`→`user_profiles`, `SELLER`→`seller_profiles`). 프로필 개설 때는 auth가 역할을 보낸다 (AU-6) | 두 테이블을 모두 조회. 역할 변경(MEMBER→SELLER 전환)이 있으면 이 안이 필요 | U-03, U-04 |
| D-3 | 배송지 3개 · 기본 1개 동시성 | 같은 트랜잭션에서 내 프로필 행을 `SELECT … FOR UPDATE`로 잡고 개수·기본을 검사한다 (계정 단위 직렬화, 경합은 같은 사람의 연속 클릭뿐) | (b) 배송지 행 `FOR UPDATE` — 0개일 때 잡을 행이 없어 갭 락에 기대야 함 (c) 계정별 `address_book` 행 + 낙관적 락 `version` — 충돌 시 409 재시도 필요 | U-09 |
| D-4 | 기본 배송지 DB 보장 | 생성 컬럼 `default_owner = IF(is_default, account_uuid, NULL)` + UNIQUE로 기본 2개를 DB에서도 막는다 | 애플리케이션 검사만 | U-08 |
| D-5 | 남은 1개 삭제 | 화면 안내대로 막는다 (기본 배송지는 삭제 불가 → 1개면 지울 수 없음) | 1개뿐이면 삭제 허용 (0개 상태로 돌아감) | U-09 |
| D-6 | 프로필 사진 저장 | live-service `media` 방식: 업로드 URL 발급(업로드 티켓 저장, S3 presigned PUT 5분) → 클라이언트가 S3에 PUT → 완료 요청 때 티켓 주인·만료 확인 후 S3 HEAD로 크기·형식이 발급 때와 같은지 검증 → 프로필에 반영. 키 `profiles/{accountUuid}/{uuid}.{ext}`, 버킷·리전은 `AWS_S3_BUCKET`·`AWS_S3_REGION` | user-service가 multipart로 받아 S3에 올림 — 10MB 요청이 384MB 메모리 컨테이너를 거쳐 추천하지 않음 | U-07 |
| D-7 | 요약 카드 중 쿠폰·알림 | 프론트가 coupon·notification API를 직접 부른다 | user-service가 Feign으로 모아 한 응답 — 한 곳이 느리면 홈 전체가 늦어짐 | - |
| D-8 | 배송 요청사항 저장 | 문구 그대로 `VARCHAR(50)` 저장 (프론트 드롭다운 문구 + 직접 입력) | 코드값(`SECURITY_OFFICE` 등) + 직접 입력 칸 분리 | U-08 |
| D-9 | 휴대폰 번호 형식 | 숫자만 저장·응답 (`01012345678`). order 내부 응답도 숫자만 | 하이픈 포함 저장 (order local mock은 `010-1234-5678`) | U-06, U-08, U-10 |
| D-10 | 탈퇴 안내 마일리지 | 이번 범위에서 뺀다 (마일리지를 가진 서비스 없음). 프론트는 문구에서 숫자를 숨김 | 마일리지 소유 서비스를 정해 별도 백로그 | - |
| D-11 | 최근 본 콘텐츠 | 프론트가 기록 API를 부른다. Redis ZSET `recent-view:{accountUuid}`(점수=조회 시각) + HASH(표시용 스냅샷), 계정당 최근 **30개**, 키 TTL **30일** | 숏폼·상품 조회 이벤트를 받아 기록 — 그런 이벤트가 아직 없음 | U-12 |

## 백로그

| 키 | 단계 | 제목 | 내부 선행 | 타 팀 선행 | 상태 | 이슈 |
|---|---|---|---|---|---|---|
| U-01 | 0. 기반 | docs : order-service 기준 에이전트 규칙·컨벤션 문서와 마이페이지 API 명세 추가 | - | - | 완료 | #38 |
| U-02 | 1. 프로필 분리 | feat : 판매자 프로필 테이블(V5)과 닉네임 공용 등록 | U-01 | - | 대기 | - |
| U-03 | 1. 프로필 분리 | feat : 프로필 개설 내부 API에 계정 역할 추가 | U-02 | AU-6 | 선행 필요 | - |
| U-04 | 1. 프로필 분리 | feat : 내 프로필 조회·수정 역할 분기와 응답 확장 (부분 수정) | U-02 | - | 대기 | - |
| U-05 | 2. 개인정보 수정 | feat : 닉네임 사용 가능 확인 API | U-02 | - | 대기 | - |
| U-06 | 2. 개인정보 수정 | feat : 휴대폰 번호 변경 API | U-04 | - | 대기 | - |
| U-07 | 2. 개인정보 수정 | feat : 프로필 사진 업로드 URL·완료·기본 이미지 API | U-04 | INFRA-1 | 선행 필요 | - |
| U-08 | 3. 배송지 | feat : 배송지 테이블(V4)과 도메인 모델 | U-01 | - | 완료 | #40 |
| U-09 | 3. 배송지 | feat : 배송지 목록·추가·수정·삭제·기본 변경 API | U-08 | - | 대기 | - |
| U-10 | 3. 배송지 | feat : 주문용 배송지 내부 API (US-1) | U-08 | - | 대기 | - |
| U-11 | 4. 홈 | chore : Redis 연결과 로컬·배포 설정 | - | INFRA-2 | 선행 필요 | - |
| U-12 | 4. 홈 | feat : 최근 본 콘텐츠 기록·조회·삭제 API | U-11 | - | 대기 | - |
| U-13 | 4. 홈 | feat : 요약 카드 LIVE 방송중 쇼핑몰 수 | - | LV-1 | 선행 필요 | - |
| U-14 | 5. 연동 | feat : 회원 탈퇴 이벤트 수신 시 프로필·배송지·최근 기록 삭제 | U-09·12 | AU-2 | 선행 필요 | - |
| U-15 | 0. 기반 | refactor : 패키지를 auth-service와 같은 레이어 우선 구조로 재배치 | U-08 | - | 진행 | #45 |

권장 착수 순서: U-01 → U-02·04·05 → 배송지 U-08~10 (order가 기다리는 US-1이라 우선) → U-06·07 → U-11·12 → U-13·14.

## 이슈 초안

### U-01 · docs : order-service 기준 에이전트 규칙·컨벤션 문서와 마이페이지 API 명세 추가

#### summary
order-service의 에이전트 규칙·컨벤션 문서 체계를 user-service에 맞춰 옮긴다. 구조는 헥사고날로 적는다.

#### changes
- `AGENTS.md`: 서비스 ID·라우팅(`/api/v1/profiles/**`, `/internal/**`)·리소스 제한, `cmd_profile` 스키마만 사용, 헥사고날 패키지 구조와 레이어 규칙, 소유 경계(auth·shop·coupon·notification), Git·PR·승인 게이트
- `CLAUDE.md`: 문서 목차, 빌드·실행, 기술 스택, 핵심·코드·도메인 모델 규칙, 작업 원칙
- `LOOP.md`: OBSERVE → PLAN → DESIGN → IMPLEMENT → TEST → VERIFY 루프 (DESIGN 단계를 port·adapter 기준으로)
- `docs/convention.md`, `docs/code-style.md`, `docs/git-workflow.md`, `docs/common-module.md`
- `docs/profile_api_spec.md`, 이 문서

#### background
- order-service는 모듈별 레이어드, user-service는 헥사고날이다. 문서 형식만 맞추고 구조 규칙은 이 저장소의 `ArchitectureTest`를 기준으로 쓴다.
- 코드 포맷: 현재 코드는 공백 4칸이다. order의 Google Java Style(2칸)로 바꾸지 않고 기존 스타일을 문서화한다.
- 코드 변경 없음.

### U-02 · feat : 판매자 프로필 테이블(V5)과 닉네임 공용 등록

#### summary
판매자 프로필 테이블을 만들고, 닉네임을 구매자·판매자 합쳐 유일하게 관리한다.

#### changes
- `V5__create_seller_profile.sql`, `cmd_profile.sql`
  ```sql
  CREATE TABLE seller_profiles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    account_uuid CHAR(36) NOT NULL,
    nickname VARCHAR(20) NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    image_ref VARCHAR(255) NULL,
    contact VARCHAR(100) NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_seller_profiles_account_uuid (account_uuid),
    UNIQUE KEY uk_seller_profiles_nickname (nickname)
  ) ENGINE=InnoDB;

  CREATE TABLE profile_nicknames (
    nickname VARCHAR(20) NOT NULL,
    account_uuid CHAR(36) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (nickname),
    UNIQUE KEY uk_profile_nicknames_account_uuid (account_uuid)
  ) ENGINE=InnoDB;

  INSERT INTO profile_nicknames (nickname, account_uuid, created_at)
  SELECT nickname, account_uuid, created_at FROM user_profiles;
  ```
- `domain/model/ProfileType` (`BUYER`, `SELLER`), `Profile`에 종류 추가
- `adapter/out/persistence`: `SellerProfileJpaEntity`, 리포지토리, 종류별로 테이블을 고르는 영속 어댑터, `ProfileNicknameJpaEntity`
- 닉네임 변경 = 공용 행 삭제 후 등록을 같은 트랜잭션에서 (PK 충돌 → `409 PROFILE4090`)
- 테스트: 구매자·판매자 같은 닉네임 거절, 동시에 같은 닉네임 선점 시 하나만 성공

#### background
- D-1 적용.
- DB 스키마 변경이라 승인 후 진행한다.

### U-03 · feat : 프로필 개설 내부 API에 계정 역할 추가

#### summary
auth-service가 프로필을 개설할 때 계정 역할을 보내고, 역할에 맞는 테이블에 저장한다.

#### changes
- `POST /internal/profiles` 요청에 `accountRole`(`MEMBER`/`SELLER`) 추가. 없으면 `MEMBER` (전환 기간 하위 호환)
- `MANAGER`는 프로필을 만들지 않고 `400`
- 테스트: 역할별 저장 위치, 같은 계정 재요청 멱등

#### background
- auth-service `EurekaProfileGateway` 요청 본문 수정 필요 (AU-6). 이 이슈가 먼저 머지돼도 기본값 `MEMBER`로 깨지지 않는다.

### U-04 · feat : 내 프로필 조회·수정 역할 분기와 응답 확장 (부분 수정)

#### summary
`GET/PATCH /api/v1/profiles/me`가 `X-User-Role`로 구매자·판매자 프로필을 고르고, 화면에 필요한 값을 돌려준다.

#### changes
- 응답에 `role`, `imageUrl`, `updatedAt` 추가 (명세 1-1)
- PATCH를 부분 수정으로 변경 (null = 그대로). 전환 기간에 `imageRef`·`contact`도 받음
- `MANAGER`면 `403 PROFILE4030`
- `ProfileControllerDocs` 예시, `http/profile.http`
- 테스트: 역할별 조회, 부분 수정, MANAGER 거절

#### background
- D-2 적용.
- 프론트는 지금 현재 값을 읽어 합쳐 보내므로 부분 수정으로 바꿔도 깨지지 않는다.

### U-05 · feat : 닉네임 사용 가능 확인 API

#### summary
"중복 확인" 버튼용 `GET /api/v1/profiles/nicknames/availability`.

#### changes
- 형식 검사 후 `profile_nicknames` 조회. 내 닉네임이면 `available=true`
- 테스트: 형식 오류, 사용 중, 내 닉네임, 사용 가능

#### background
- 확인은 예약이 아니다. 저장 때 다시 검사한다.

### U-06 · feat : 휴대폰 번호 변경 API

#### summary
`PUT /api/v1/profiles/me/contact`. 본인인증 없이 입력한 번호를 바로 저장한다.

#### changes
- `Contact` VO에 휴대폰 형식(`01[016789]` + 7~8자리) 검증, 하이픈 제거 후 저장
- 테스트: 하이픈 유무, 형식 오류

#### background
- D-9 적용.
- 기존 `contact`에 휴대폰이 아닌 값이 있을 수 있다. 읽기는 그대로 두고 쓸 때만 검증한다.
- 본인인증은 만들지 않는다.

### U-07 · feat : 프로필 사진 업로드 URL·완료·기본 이미지 API

#### summary
live-service `media`와 같은 방식(업로드 티켓 + S3 presigned PUT + 완료 검증)으로 프로필 사진을 바꾸고, 기본 이미지로 되돌린다.

#### changes
- `V6__create_profile_image_upload.sql`: 업로드 티켓 테이블
  ```sql
  CREATE TABLE profile_image_uploads (
    id BIGINT NOT NULL AUTO_INCREMENT,
    upload_uuid CHAR(36) NOT NULL,
    account_uuid CHAR(36) NOT NULL,
    object_key VARCHAR(255) NOT NULL,
    content_type VARCHAR(50) NOT NULL,
    file_size BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_profile_image_uploads_upload_uuid (upload_uuid),
    KEY idx_profile_image_uploads_account (account_uuid)
  ) ENGINE=InnoDB;
  ```
- `POST /api/v1/profiles/me/image/upload-url` (`201`), `POST /api/v1/profiles/me/image/uploads/{uploadId}/complete`, `DELETE /api/v1/profiles/me/image`
- 도메인: `ProfileImageUpload`(`PENDING` → `COMPLETED`, 티켓 주인·만료 확인), JPG·PNG, 10MB 이하
- `application/port/out/ImageStoragePort`(`presignUpload`, `findObject`, `urlOf`) + `adapter/out/storage`
  - S3 구현 `@Profile({"dev", "prod", "s3"})`: `S3Presigner`, `S3Client.headObject`
  - `local`·`test` 구현: presign·조회는 `PROFILE5020`, `urlOf`는 `/uploads/{key}`
- 완료 시 S3 객체 크기·Content-Type이 발급 때 값과 다르면 거절. 이미 완료된 티켓은 같은 결과를 돌려준다(멱등)
- `build.gradle`: AWS SDK v2 `s3` (live-service와 같은 버전), `application.yaml` `profile.image.storage.s3.bucket/region`
- 테스트: 형식·크기 거절, 다른 계정 티켓 거절, 만료 거절, 객체 불일치 거절, 완료 재요청 멱등

#### background
- D-6 적용. 참고: live-service `media/application/service/MediaUploadCommandServiceImpl`, `media/infrastructure/s3/S3MediaStorageClient`.
- 프로필 `image_ref`에는 객체 키를 저장하고, 응답 `imageUrl`은 `urlOf(key)`로 만든다. 버킷이 공개 읽기가 아니면 live처럼 presigned GET으로 바꾼다 (INFRA-1).
- 바뀌기 전 사진 객체 삭제는 하지 않는다 (live도 지우지 않음). 필요하면 별도 백로그.
- 버킷·자격 증명은 환경변수·GitHub Secrets로만 넣는다. 의존성 추가와 배포 설정 변경은 승인 후 진행한다.
- 변경 파일이 20개를 넘으면 [1/2] 티켓 도메인·영속·스토리지 포트 [2/2] API·S3 어댑터로 나눈다.

### U-08 · feat : 배송지 테이블(V4)과 도메인 모델

#### summary
배송지 테이블과 도메인 규칙(최대 3개, 기본 1개, 기본 삭제 불가)을 만든다.

#### changes
- `V4__create_user_address.sql`, `cmd_profile.sql`
  ```sql
  CREATE TABLE user_addresses (
    id BIGINT NOT NULL AUTO_INCREMENT,
    address_uuid CHAR(36) NOT NULL,
    account_uuid CHAR(36) NOT NULL,
    kind VARCHAR(10) NOT NULL,
    label VARCHAR(10) NOT NULL,
    recipient_name VARCHAR(20) NOT NULL,
    phone VARCHAR(11) NOT NULL,
    zip_code CHAR(5) NOT NULL,
    address1 VARCHAR(200) NOT NULL,
    address2 VARCHAR(100) NOT NULL,
    delivery_memo VARCHAR(50) NULL,
    is_default TINYINT(1) NOT NULL,
    default_owner CHAR(36) AS (IF(is_default = 1, account_uuid, NULL)) STORED,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_addresses_address_uuid (address_uuid),
    UNIQUE KEY uk_user_addresses_default_owner (default_owner),
    KEY idx_user_addresses_account (account_uuid)
  ) ENGINE=InnoDB;
  ```
- 배송지: `domain/model/AddressBook`(계정의 배송지 묶음: `add`, `update`, `remove`, `changeDefault` — 개수·기본 규칙), `Address`, `AddressKind`, VO(`RecipientPhone`, `ZipCode`), `AddressErrorCode`
- `adapter/out/persistence`: 엔티티, 리포지토리, 영속 어댑터
- 테스트: 도메인 규칙 단위 테스트, `ErrorCodeValidator`

#### background
- D-4·8·9 적용. DB 스키마 변경이라 승인 후 진행한다.
- U-02보다 먼저 진행해 V4를 쓴다 (U-02는 V5, U-07은 V6).
- MySQL 통합 테스트는 Testcontainers로 도입한다 (2026-12-11 결정).

### U-09 · feat : 배송지 목록·추가·수정·삭제·기본 변경 API

#### summary
마이페이지 배송지 관리 API (명세 2장).

#### changes
- `AddressController` + `AddressControllerDocs`: 목록, 추가(`201`), 수정, 삭제, 기본 변경
- 유스케이스별 `port.in` + 서비스 (`@Transactional`, 계정 단위 잠금)
- `http/address.http` (정상 + 3개 초과, 기본 삭제, 다른 사람 배송지)
- 테스트: API 테스트, **동시성 테스트** (같은 계정 동시 추가 4건 → 3건만 성공, 동시 기본 변경 → 기본 1개)

#### background
- D-3·5 적용.
- 변경 파일이 20개를 넘을 것 같으면 [1/2] 조회·추가 [2/2] 수정·삭제·기본 변경으로 나눈다.
- 프론트 mock 에러 코드(`USER409x`)는 `ADDRESS409x`로 바꿔 달라고 전달한다.

### U-10 · feat : 주문용 배송지 내부 API (US-1)

#### summary
order-service가 주문 생성 때 부르는 배송지 내부 API (명세 3장).

#### changes
- `InternalAddressController`: `GET /internal/users/{accountUuid}/addresses/{addressUuid}`, `GET /internal/users/{accountUuid}/addresses/default`
- 응답 필드는 order `AddressInfo`와 같은 이름
- 테스트: 다른 계정 배송지 404, 기본 없음 404

#### background
- order-service는 `UnavailableAddressClient`(502)로 기다리고 있다. 머지 후 order 담당에 경로·필드를 알린다.
- `/internal/**`은 Gateway에 없고, common-auth `permit-all` + 내부 토큰 검사 대상이다.

### U-11 · chore : Redis 연결과 로컬·배포 설정

#### summary
최근 본 콘텐츠용 Redis를 연결한다.

#### changes
- `spring-boot-starter-data-redis`, `SPRING_DATA_REDIS_HOST/PORT/PASSWORD` 환경변수
- `docker-compose.dev.yml`, `docker-compose.prod.yml`, `deploy-prod.yml` Secrets
- 테스트 설정에서 Redis 없이 컨텍스트가 뜨도록

#### background
- 개발·운영 Redis 주소는 인프라 담당 확인 (INFRA-2). CI/CD 워크플로우 변경이라 승인 후.

### U-12 · feat : 최근 본 콘텐츠 기록·조회·삭제 API

#### summary
최근 본 숏폼·상품을 Redis에 계정별로 보관한다 (명세 5장).

#### changes
- 최근 본 콘텐츠: `application/port/out/RecentViewStorePort` + `adapter/out/redis` (ZSET + HASH, 30개 초과분 `ZREMRANGEBYRANK`, TTL 30일)
- `POST/GET/DELETE /api/v1/profiles/me/recent-views`, `DELETE /api/v1/profiles/me/recent-views/{id}`
- 테스트: 같은 콘텐츠 재기록 시 순서만 갱신, 30개 초과 정리, 전체 삭제

#### background
- D-11 적용.
- 표시용 값은 클라이언트가 보낸 값이다. 가격 판단에 쓰지 않는다.

### U-13 · feat : 요약 카드 LIVE 방송중 쇼핑몰 수

#### summary
구독 쇼핑몰 카드의 "LIVE 방송중 N곳"을 채운다.

#### changes
- `live.events` 구독, 쇼핑몰별 방송 상태 읽기 모델(`dash_shop_live`), 요약 응답에 `onAirSubscribedShopCount`

#### background
- live-service가 `LiveStarted`/`LiveEnded`를 발행하지 않는다 (현재 `LiveCanceled`만). LV-1 이후 착수.

### U-14 · feat : 회원 탈퇴 이벤트 수신 시 프로필·배송지·최근 기록 삭제

#### summary
auth 탈퇴 이벤트를 받아 이 서비스의 개인정보를 지운다.

#### changes
- 탈퇴 이벤트 Consumer (멱등), 프로필·공용 닉네임·배송지 삭제, Redis 키 삭제, 대시보드 읽기 모델 정리

#### background
- auth-service 탈퇴 API·이벤트(AU-2, order-service도 요청 중)가 필요하다. 이벤트 이름·토픽 확정 후 착수.

## 타 팀 요청

| 키 | 대상 | 요청 | 이유 |
|---|---|---|---|
| AU-2 | auth-service | 회원 탈퇴 API와 탈퇴 이벤트 (order-service 요청과 같은 이벤트) | 탈퇴 신청 버튼, U-14 |
| AU-3 | auth-service | `GET /api/v1/auth/me` (loginId, email, createdAt, socialProvider) | 개인정보 수정의 로그인 아이디·계정 생성일·현재 이메일 |
| AU-4 | auth-service | 이메일 변경 8자리 코드 발송·확인 API | 이메일 변경 (가입 이메일 코드 로직 재사용) |
| AU-5 | auth-service | `PATCH /api/v1/auth/password` 규칙이 화면 기준(8자 이상, 공백 없음, 대/소문자·숫자·특수문자 중 3종류 이상)과 같은지 확인 | 비밀번호 변경 |
| AU-6 | auth-service | 프로필 개설 요청에 `accountRole` 추가 | U-03 |
| LV-1 | live-service | `LiveStarted`, `LiveEnded` 이벤트 발행 (`live.events`, shopUuid 포함) | U-13, ON AIR 필터 |
| SH-1 | shop-service | `GET /api/v1/shop/subscriptions/me` 응답에 방송 중 여부 (LV-1 이후) | 구독 피드 "ON AIR만 보기" |
| NT-1 | notification-service | 미확인 알림 수 API 확인 | 미확인 알림 카드 |
| FE-1 | front-end | 배송지·프로필 응답 필드와 에러 코드를 명세에 맞추고, `ADDRESS_API_READY` 전환 | 프론트 mock 계약과 차이 정리 |
| INFRA-1 | 인프라 | 프로필 사진 S3 버킷·경로·공개 여부, 자격 증명 Secrets | U-07 |
| INFRA-2 | 인프라 | user-service가 쓸 Redis 주소 (개발·운영) | U-11 |
