# API · 에러 · 통신 규칙

## REST API

- RESTful로 설계하고, 리소스 이름은 복수형 명사를 쓴다. JSON 필드는 camelCase다.
- 응답은 `ApiResponses`로 만든 `ResponseEntity<ApiResponse<T>>`를 반환한다. 생성은 `ApiResponses.created`(201).
- 페이지네이션: 페이지 번호는 0부터, 기본 크기는 20. `PageConstants`를 쓰고 `PageResult`/`CursorResult`로 반환한다.
- 시각은 시간대 없는 ISO-8601(`LocalDateTime`, Asia/Seoul)이다. 이벤트 payload의 시각은 common-event 규칙을 따른다.
- springdoc api-docs 경로: `/v3/api-docs` (Gateway 통합 Swagger가 이 경로를 읽는다)
- Swagger 설명·예시는 Controller가 구현하는 `adapter/in/web/docs/{이름}ControllerDocs` 인터페이스에 둔다.

### 경로 규칙

Gateway는 `/api/v1/profiles/**`를 prefix 제거 없이 그대로 user-profile-service로 보낸다.

| 구분 | 경로 | Controller |
|---|---|---|
| 내 프로필 | `/api/v1/profiles/me`, `/api/v1/profiles/nicknames/**` | `ProfileController` |
| 대시보드 | `/api/v1/profiles/me/dashboard/**` | `DashboardController` |
| 배송지 | `/api/v1/profiles/me/addresses/**` | `AddressController` |
| 최근 본 콘텐츠 | `/api/v1/profiles/me/recent-views/**` | `RecentViewController` |
| 내부(auth) | `/internal/profiles` | `InternalProfileController` |
| 내부(order) | `/internal/users/{accountUuid}/addresses/**` | `InternalAddressController` |

- 외부 API는 `/api/v1/profiles/**` 밖에 만들지 않는다. 다른 경로는 Gateway 라우트가 없어 닿지 않는다.
- 내부 API는 버전 없이 `/internal/**`를 쓰고 내부 Controller를 분리한다. 경로·필드는 부르는 서비스의 클라이언트 계약을 따른다.
- 구체 경로(`/me/addresses/{id}/default`)와 변수 경로가 겹치지 않게 한다.

### 인증 헤더

- 계정 식별은 Gateway가 넣는 `X-Account-Id`(계정 UUID)로 한다. 없거나 형식이 틀리면 `PROFILE4001`/`PROFILE4002`.
- 프로필 종류는 `X-User-Role`로 고른다: `MEMBER` → 구매자, `SELLER` → 판매자, `MANAGER` → `403 PROFILE4030`.
- 헤더 검증은 common-auth 필터가 컨트롤러보다 먼저 한다. 설정은 `application.yaml`의 `common.auth`다.
  - `X-Internal-Token`: 모드 `COMMON_AUTH_INTERNAL_TOKEN_MODE`(`OFF`/`LOG`/`ENFORCE`, 기본 `LOG`), 키 `INTERNAL_TOKEN_SECRET`(Gateway와 같은 값). `ENFORCE`에서는 서명 없는 직접 호출이 401이다.
  - 경로 규칙: `/internal/**` 누구나, `/api/v1/profiles/**` 로그인 필요. 위에서부터 처음 맞는 규칙 하나만 적용하므로 넓은 경로를 아래에 둔다.
  - 컨트롤러는 `@RequestHeader(value = "X-Account-Id", required = false)`로 받고 `AccountUuid.parse`로 검증한다. Swagger에서 헤더를 직접 넣어 테스트하기 위해서다.
- 다른 계정의 리소스는 404로 응답한다. 존재 여부를 드러내지 않기 위해서다.

## 동시성

조회한 값으로 판단한 뒤 저장하는 규칙(개수 제한, 기본 1개, 닉네임 유일)은 동시 요청에서 깨질 수 있다. `@Transactional`만으로는 막을 수 없다.

- 유일성은 DB 유니크 제약으로 막고, 제약 위반을 409로 바꾼다 (닉네임 `profile_nicknames` PK, 기본 배송지 `default_owner` UNIQUE).
- 계정 단위 규칙(배송지 3개, 기본 1개)은 같은 트랜잭션에서 내 프로필 행을 `SELECT … FOR UPDATE`로 잡고 검사한다. 잠금은 `port.out`의 `…ForUpdate` 메서드로 드러내고, 외부 호출은 잠금 안에서 하지 않는다.
- 생성·상태 변경 작업에는 아래 중 해당하는 동시성 테스트를 반드시 추가한다. 작성 방법은 [code-style.md](code-style.md#동시성-테스트)에 있다.

| 항목 | 확인할 것 | 예 |
|---|---|---|
| 개수 제한 | 동시에 여러 건이 와도 제한 개수만 생성 | 같은 계정 배송지 동시 추가 4건 → 3건 |
| 유일성 | 같은 값을 동시에 선점하면 하나만 성공 | 같은 닉네임 동시 저장 |
| 상태 경합 | 서로 다른 변경이 동시에 와도 불변식 유지 | 기본 배송지 동시 변경 → 기본 1개 |
| 중복 수신 | 같은 이벤트가 두 번 와도 한 번만 반영 | `OrderPaid` 재전송 |
| 멱등 요청 | 같은 요청을 다시 보내도 결과가 같음 | 사진 업로드 완료 재요청 |

## 에러 처리

- 비즈니스 예외는 항상 `BusinessException`을 쓴다.
- 기능 전용 에러는 `domain/exception`에 기능별 enum(`ErrorCode` 구현)으로 둔다. 처음 필요할 때 만든다.
  - 이름과 접두어: `ProfileErrorCode`(`PROFILE`), `AddressErrorCode`(`ADDRESS`), `RecentViewErrorCode`(`RECENTVIEW`)
  - 상수명: 대문자 SNAKE_CASE
  - 코드: 접두어 + HTTP 상태 3자리 + 순번 1자리. 예: `ADDRESS4040`, `ADDRESS4090`
  - 테스트에서 `ErrorCodeValidator.validate(XxxErrorCode.values())`로 검증한다.
- 명세([profile_api_spec.md](profile_api_spec.md) 6장)에 없는 코드를 추가하면 명세도 고친다. 프론트가 코드로 분기한다.
- `detail`은 로그용이다. 사용자 응답에는 `errorCode.message()`가 쓰인다.
- 잘못된 입력, 권한, 외부 서비스 오류 같은 공통 상황에는 `CommonErrorCode`를 쓴다.
- 요청 DTO의 Bean Validation은 형식 검사용이다. 비즈니스 규칙(개수, 기본, 중복)은 도메인·서비스에서 검사한다.

## Kafka

- 설정: `application.yaml`의 `spring.kafka`, 접속 주소 `SPRING_KAFKA_BOOTSTRAP_SERVERS`, key·value 모두 String 직렬화.
- 수신: `shop.events`, `order.events` (consumer group `user-profile-service-dashboard`). 리스너는 `DASHBOARD_CONSUMER_ENABLED`로 끈다.
- 수신 처리
  - `EventJson.readEventType`으로 분기하고 처리할 이벤트만 `fromJson`으로 연다. 모르는 eventType은 무시한다.
  - 같은 트랜잭션에서 `dash_processed_event`에 eventId를 넣어 한 번만 반영한다.
  - 반영된 상태보다 오래된 이벤트(`occurredAt < last_event_at`)는 무시한다.
  - 형식 오류(`BusinessException`)는 재시도하지 않고, 그 밖의 실패는 1초 간격 3번 재시도 후 `{topic}.dlq`로 옮긴다.
- 발행: 프로필 이벤트는 상태 변경과 같은 트랜잭션에서 `profile_outbox`에 저장한다. 서비스 코드에서 `KafkaTemplate`을 직접 부르지 않는다.
- 이벤트 클래스는 common-event 것을 쓴다. 없는 이벤트는 만들지 않고 개발자에게 확인한다.

## 외부 저장소

| 저장소 | 용도 |
|---|---|
| MySQL (JPA + Flyway) | 프로필, 닉네임, 배송지, 사진 업로드 티켓, Outbox, 대시보드 읽기 모델 |
| Redis | 최근 본 콘텐츠 (계정당 30개, 30일) |
| S3 | 프로필 사진 (presigned PUT, 서비스는 파일을 받지 않는다) |

이 표에 없는 데이터를 새로 저장하거나 용도를 바꿀 때는 개발자에게 확인한다.

## 다른 서비스 호출

- 지금은 다른 서비스를 동기 호출하지 않는다. 필요해지면 `application/port/out`에 포트를 두고 `adapter/out/client`에 Feign 구현을 둔다.
- Feign은 `url` 없이 Eureka 서비스 이름으로 선언한다. common-auth가 서명을 붙인다.
- 대상 API가 없으면 `local` 프로필 고정 구현으로 먼저 개발하고 백로그 타 팀 요청에 적는다.
