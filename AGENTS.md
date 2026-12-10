# TeamOn5 User-Profile-Service 에이전트 개발 규칙 (`AGENTS.md`)

이 문서는 `teamOn5/user-service`(유저 프로필·마이페이지 서비스) 개발 시 AI Agent와 개발자가 지켜야 하는 아키텍처, 인프라, 도메인 정책, 협업 규칙이다.

---

## 1. 서비스 등록, 라우팅 및 인프라 규칙
- **서비스 ID & 포트:** `spring.application.name`은 **`user-profile-service`**다. 컨테이너 포트 `8080`, EC2 호스트 매핑 `8085:8080`. 로컬은 `SERVER_PORT` 기본 `0`(빈 포트)으로 Eureka에 등록한다.
- **Gateway:** 경로 직접 라우팅이다. Gateway가 `/api/v1/profiles/**`를 prefix 제거 없이 `lb://user-profile-service`로 보낸다. 서비스 ID prefix(`/user-service/**`) 경로를 쓰지 않는다.

  | 구분 | 경로 | Controller 예 |
  |---|---|---|
  | 마이페이지 | `/api/v1/profiles/**` | `ProfileController`, `DashboardController`, `AddressController` |
  | 내부(auth) | `/internal/profiles` | `InternalProfileController` |
  | 내부(order) | `/internal/users/{accountUuid}/addresses/**` | `InternalAddressController` |

  - 마이페이지 API는 모두 `/api/v1/profiles/**` 아래에 둔다 (배송지 `/me/addresses`, 최근 본 콘텐츠 `/me/recent-views`). 새 최상위 경로가 필요하면 Gateway 라우트 변경이 따라오므로 먼저 묻는다.
  - 내부 API는 버전 없이 `/internal/**`를 쓰고 Gateway 라우트에 넣지 않는다.
  - `server.forward-headers-strategy: framework`를 유지한다.
  - springdoc api-docs 경로는 `/v3/api-docs`다. Gateway 통합 Swagger(`GatewayServiceCatalog`)가 이 경로로 가져간다. 바꾸면 gateway도 같이 바꿔야 한다.
- **리소스 제한 (EC2 `t3.medium` 4GB 공유):** 컨테이너 메모리 `384MB` 이하. 쓰지 않는 스타터를 `build.gradle`에 남기지 않는다. 큰 파일(프로필 사진)은 서비스를 거치지 않고 S3에 직접 올린다.
- **모니터링:** Actuator `health`, `info`, `prometheus` 노출과 `eureka.instance.prefer-ip-address: true`를 유지한다.
- **DB 스키마 & 보안:**
  - MySQL **`cmd_profile`** 스키마만 쓴다. 다른 서비스 DB(계정·주문·쇼핑몰 등)에 직접 접속하거나 조인하지 않는다.
  - 스키마 변경은 Flyway(`src/main/resources/db/migration/V{n}__*.sql`)로만 하고, 누적 스키마 `src/main/resources/db/cmd_profile.sql`을 함께 고친다. 이미 머지된 마이그레이션 파일은 수정하지 않는다.
  - 서버 IP, DB 비밀번호, `INTERNAL_TOKEN_SECRET`, AWS 키, GitHub Token을 코드·설정·문서에 하드코딩하지 않는다.
  - `build.gradle`의 `maven.pkg.github.com/teamon5/common-module` 저장소와 `.github/workflows/*.yml`의 `permissions.packages: read`를 유지한다.

---

## 2. 아키텍처 & 패키지 구조 (레이어 우선 헥사고날)
- auth-service와 같은 **레이어 우선 헥사고날**이다. 최상위를 `adapter` / `application` / `domain` 레이어로 나누고, 기능(프로필·배송지·최근 본 콘텐츠·대시보드)은 레이어 안에서 클래스 이름으로 구분한다. 기능별 최상위 패키지(`profile/`, `address/` …)와 레이어드(`presentation/infrastructure`)를 만들지 않는다.
- **구조:**
  ```text
  com.teamon5.livepick
  ├── domain
  │   ├── model           # 엔티티·애그리거트, 상태 전이와 불변식 (Profile, AddressBook, OrderShipment …)
  │   ├── vo              # 정규식이나 여러 필드가 얽힌 규칙이 있는 값 (AccountUuid, Nickname, RecipientPhone …)
  │   ├── event           # 도메인 이벤트
  │   └── exception       # {기능}ErrorCode (ProfileErrorCode, AddressErrorCode …)
  ├── application
  │   ├── port
  │   │   ├── in          # 유스케이스 인터페이스 ({동사}{대상}UseCase, Command record)
  │   │   └── out         # 저장소·외부 시스템 포트 (Load…Port, Save…Port, …Port)
  │   ├── service         # 유스케이스 구현 (@Transactional 경계)
  │   └── view            # 유스케이스 결과 (adapter.in이 응답 DTO로 바꿈)
  └── adapter
      ├── in
      │   ├── web         # Controller (사용자 / Internal… 분리)
      │   │   ├── docs    # Swagger 문서 인터페이스 ({이름}ControllerDocs), 예시
      │   │   └── dto     # 요청·응답 record
      │   ├── kafka       # Consumer, Kafka 설정
      │   └── scheduler
      └── out
          ├── persistence # JPA Entity, Spring Data 리포지토리, 영속 어댑터
          ├── redis
          └── storage     # S3
  ```
- **기능과 저장소:**

  | 기능 | 대표 클래스 | 테이블·저장소 |
  |---|---|---|
  | 프로필 | `Profile`, `ProfileController` | `user_profiles`, `seller_profiles`, `profile_nicknames`, `profile_outbox` |
  | 배송지 | `AddressBook`, `AddressController` | `user_addresses` |
  | 최근 본 콘텐츠 | `RecentView…` | Redis |
  | 대시보드 | `OrderShipment`, `DashboardController` | `dash_*` (shop.events, order.events) |

- 같은 레이어 안에 기능이 섞이므로 클래스 이름 앞에 기능 이름을 붙인다 (`Address…`, `Dash…`, `Profile…`). 같은 이름의 클래스를 만들지 않는다.
- **레이어 규칙 (`ArchitectureTest`로 검사):**
  - `domain`은 `application`, `adapter`, JPA, Spring Web·Data·Transaction에 의존하지 않는다.
  - `application`은 `adapter`에 의존하지 않는다. 서비스는 `port.out` 인터페이스로만 저장소·외부 시스템을 쓴다.
  - `adapter.in`은 `adapter.out`을 직접 부르지 않는다. 반드시 `port.in` 유스케이스를 거친다.
  - 쓰기 유스케이스 메서드는 `@Transactional`이다. 새 쓰기 서비스를 만들면 `ArchitectureTest`에 규칙을 추가한다.
  - JPA 연관관계(`@ManyToOne`, `@OneToMany`)를 쓰지 않고 ID로 참조한다. 한 기능의 서비스가 다른 기능의 데이터를 쓸 때는 그 기능의 `port.in` 유스케이스를 거친다.
  - 모든 클래스는 `adapter` / `application` / `domain` 아래에 둔다 (애플리케이션 클래스 제외).
  - 엔티티·애그리거트는 `@Builder` 없이 정적 팩토리(생성 `open`/`create`, 복원 `restore`)로 만든다.
- **계층 책임:** Controller에 비즈니스 로직과 `@Transactional`을 두지 않는다. 요청 검증·Command 변환·응답 변환만 한다.

---

## 3. 공통 모듈 & API 컨벤션
- `common-core`, `common-web`, `common-monitoring`, `common-auth`, `common-event`를 쓴다. ([docs/common-module.md](docs/common-module.md))
- **응답 & 예외:** `ApiResponse<T>` / `ApiResponses`, `BusinessException`. 서비스 안에 `@RestControllerAdvice`를 만들지 않는다. 에러 코드는 기능별 enum(`ProfileErrorCode`, `AddressErrorCode`, `RecentViewErrorCode`)이고 `ErrorCodeValidator`로 검증한다.
- **API 규칙:** `/api/v1/…` 버저닝, RESTful, JSON camelCase, 페이지네이션 `page=0` 시작·기본 크기 20(`PageConstants`).
- **인증·인가:** Gateway가 JWT를 검증한 뒤 넣는 헤더를 쓴다. 요청마다 auth-service를 부르지 않는다.
  - `X-Account-Id`: 계정 UUID. 모든 마이페이지 데이터의 소유자 키다. 평문 로그인 아이디로 찾지 않는다.
  - `X-User-Role`: `MEMBER`/`SELLER`/`MANAGER`. 구매자·판매자 프로필 테이블을 고르는 기준이다 (D-2).
  - `X-Internal-Token`: common-auth가 서명을 검사한다. 모드와 경로 규칙은 `application.yaml`의 `common.auth`다.
  - 다른 사람의 리소스(배송지 등)는 없는 것과 같게 404로 숨긴다.

---

## 4. 확정 비즈니스 정책
API 상세는 [docs/profile_api_spec.md](docs/profile_api_spec.md), 결정 근거는 [docs/development_plan.md 결정 사항](docs/development_plan.md#결정-사항)이다.

### 4-1. 데이터 소유 경계
| 데이터 | 소유 | user-service가 하는 일 |
|---|---|---|
| 닉네임, 표시 이름, 프로필 사진, 휴대폰 번호 | **user-service** | 저장·수정 |
| 배송지 주소록 | **user-service** | CRUD, order-service에 내부 조회 제공 (order는 스냅샷 저장) |
| 최근 본 콘텐츠 | **user-service** (Redis) | 기록·조회·삭제 |
| 로그인 아이디, 이메일, 비밀번호, 가입일, 역할 정본, 탈퇴 | auth-service | 만들지 않는다. 탈퇴 이벤트를 받아 개인정보를 지운다 |
| 쇼핑몰 구독, 구독 피드 | shop-service | 요약 숫자 읽기 모델만 (`dash_subscription`) |
| 주문 | order-service | 요약 숫자 읽기 모델만 (`dash_order_shipment`) |
| 쿠폰, 알림 | coupon / notification | 만들지 않는다. 프론트가 직접 부른다 |

- 비밀번호·JWT·OTP·리프레시 토큰·등급 관련 클래스와 필드를 만들지 않는다 (`ArchitectureTest`가 막는다).

### 4-2. 프로필
- 구매자(`MEMBER`)는 `user_profiles`, 판매자(`SELLER`)는 `seller_profiles`. API와 응답 모양은 같고 `X-User-Role`로 테이블을 고른다. `MANAGER`는 프로필이 없다(`403 PROFILE4030`).
- 닉네임은 두 테이블을 합쳐 유일하다. 공용 `profile_nicknames`(PK = 닉네임)로 보장한다. 사용 가능 확인은 예약이 아니고, 저장 때 다시 검사한다.
- 휴대폰 번호는 본인인증 없이 바로 저장한다. 숫자만 저장한다.
- 프로필 사진은 live-service `media` 방식이다: 업로드 티켓 + S3 presigned PUT(5분) → 완료 요청 때 S3 HEAD로 크기·형식 검증. JPG·PNG, 10MB 이하.

### 4-3. 배송지
- 계정당 최대 3개. 첫 배송지는 자동으로 기본. 기본은 항상 1개.
- 기본 배송지는 삭제할 수 없다. 다른 배송지를 기본으로 바꾼 뒤 지운다 (남은 1개는 지울 수 없다).
- 개수·기본 규칙은 같은 트랜잭션에서 내 프로필 행을 `SELECT … FOR UPDATE`로 잡아 직렬화한다. 기본 2개는 생성 컬럼 UNIQUE로 DB에서도 막는다.
- 내부 API 응답 필드는 order-service `AddressInfo`와 같은 이름이다. 바꾸면 order 담당과 먼저 맞춘다.

### 4-4. 대시보드 읽기 모델
- `shop.events`·`order.events`를 구독해 상태 행을 두고 조회할 때 센다. 카운터를 더하고 빼지 않는다.
- 같은 이벤트는 `dash_processed_event`로 한 번만 반영하고, `occurredAt`이 반영된 상태보다 오래된 이벤트는 무시한다.
- 형식 오류는 재시도 없이, 그 밖의 실패는 1초 간격 3번 재시도 후 `{topic}.dlq`.
- common-event에 없는 이벤트는 임의로 만들지 않는다. 필요한 이벤트는 백로그 타 팀 요청에 적는다.

### 4-5. 미결정 정책 (추측 구현 금지)
- [ ] 역할 변경(MEMBER → SELLER 전환) 시 프로필 이전 방식
- [ ] 탈퇴 안내의 마일리지 (소유 서비스 없음)
- [ ] 휴대폰 본인인증 도입 방식

---

## 5. Git, 브랜치, PR 규칙
- **브랜치 전략:** `main`(운영 배포) ← `develop`(통합, push 시 dev 배포) ← `{타입}/#{이슈번호}-{이름}`. `main`, `develop` 직접 push와 리뷰 없는 머지 금지.
- **이슈 백로그 & 발행:** 계획과 이슈 초안은 [docs/development_plan.md](docs/development_plan.md)에 둔다. 개발자가 "U-xx 진행"이라고 하면 **그 항목 하나만** 이슈로 발행하고, 문서 표에 번호와 상태를 적은 뒤 시작한다.
- **이슈 제목:** `[{타입 대문자}] {한글 설명}`. 본문 `### summary` / `### changes` / `### background`.
- **PR 크기:** 변경 파일 20개 이하, 추가+삭제 500줄 이하. 넘을 것 같으면 구현 전에 알리고 PR stack으로 나눈다.
- **커밋·PR 제목:** `{타입} : {한글 메시지} (#{이슈번호})`
- **PR 템플릿:** `summary`, `changes`, `background (or etc.)`, `AI 활용 내역`, `Closes #이슈번호`. ([docs/git-workflow.md](docs/git-workflow.md))
- **승인 게이트:** 미정의 비즈니스 정책, DB 스키마 변경, 다른 서비스와의 API·이벤트 계약 변경, 의존성 추가, CI/CD·배포 설정 변경, 커밋·push·PR·머지는 개발자 승인 후 진행한다.
