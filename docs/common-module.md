# 공통 모듈 (`com.msa.common.*`)

GitHub Packages(`https://maven.pkg.github.com/teamon5/common-module`)에서 받는다. `../common-module` 폴더가 있으면 includeBuild로 로컬 소스(`0.0.1-SNAPSHOT`)를 쓴다.
사용 전에 실제 클래스와 메서드를 확인하고, 구현을 추측하지 않는다. 소스 jar 위치는 `~/.gradle/caches/modules-2/files-2.1/com.teamon5/`이다.
공통 모듈이 이미 제공하는 기능은 서비스 안에 다시 구현하지 않는다.
버전은 `build.gradle`에 선언된 값을 기준으로 하고, 올릴 때는 저장소 태그(`{모듈명}-v*`)를 확인한다.

| 모듈 | 버전 |
|---|---|
| common-core, common-web | 0.1.0 |
| common-monitoring | 0.2.0 |
| common-auth | 0.3.0 |
| common-event | 1.6.0 |

## common-core (`com.msa.common.core`)

- `error`
  - `ErrorCode`: `status()`, `code()`, `message()`
  - `CommonErrorCode`: INVALID_INPUT, NOT_FOUND, CONFLICT, EXTERNAL_SERVICE_ERROR 등 공통 에러
  - `BusinessException(errorCode)`, `(errorCode, detail)`, `(errorCode, cause)`
  - `ErrorCodeValidator.validate(ErrorCode[])`: 코드 형식 `^[A-Z]+(\d{3})\d{0,2}$`, 상태 3자리 = `status()`
- `page`
  - `PageConstants`: `DEFAULT_PAGE=0`, `DEFAULT_SIZE=20`, `MAX_SIZE=100`
  - `PageResult<T>`, `CursorResult<T>`
- `type`: `MediaType`, `ShopRole`, `UserRole`

## common-web (`com.msa.common.web`)

- `response`
  - `ApiResponse<T>`: `status`, `code`, `message`, `data`, `errors`, `timestamp`
  - `ApiResponses`: `ok(data)`, `ok()`, `created(data)`, `fail(errorCode)`. 반환형은 `ResponseEntity<ApiResponse<T>>`
- `exception.GlobalExceptionHandler`: 자동 등록된다. 같은 예외를 처리하는 `@RestControllerAdvice`를 서비스 안에 만들지 않는다.

## common-monitoring (`com.msa.common.monitoring`)

EnvironmentPostProcessor가 가장 낮은 우선순위로 Actuator 노출(`health,info,prometheus`), 메트릭 태그, Eureka Prometheus 메타데이터, `prefer-ip-address=true` 기본값을 넣는다.

## common-auth (`com.msa.common.auth`)

Gateway 헤더(`X-Account-Id`, `X-User-Role`, `X-Internal-Token`)를 검사하고 서비스 간 호출에 서명한다. 의존성만 추가하면 자동 설정된다.

- `InternalTokenFilter`: `X-Internal-Token` 서명 검증. `common.auth.internal-token.mode`(`OFF`/`LOG`/`ENFORCE`), 키 `INTERNAL_TOKEN_SECRET`(32바이트 이상)
- `AccessRuleFilter`: `common.auth.access-rules` 경로 규칙(`permit-all`, `authenticated`, `roles`). 요청 동안 `AuthContextHolder`에 사용자를 담는다.
- `AuthContextHolder`: `current()`, `require()`, `currentAccountId()`. Kafka 컨슈머·스케줄러 스레드에서는 비어 있다.
- 서명 클라이언트: RestClient는 `InternalTokenClientInterceptor`, Feign은 서비스 이름으로 선언하면 자동 등록(0.3.1부터), `url`을 지정한 클라이언트는 `InternalFeignConfig`.
- user-service 컨트롤러는 Swagger 테스트를 위해 `@RequestHeader`로 헤더를 받는다.

## common-event (`com.msa.common.event`)

Kafka 이벤트의 공통 Envelope와 String(JSON) 직렬화. Spring·spring-kafka에 의존하지 않는다.

- `EventEnvelope<T extends EventPayload>`: `eventId`, `eventType`, `aggregateType`, `aggregateUuid`, `occurredAt`, `payload`. `kafkaKey()` = `aggregateUuid`
- `EventTopics`: 도메인당 토픽 하나 (`shop.events`, `order.events`, `live.events`, `coupon.events`, `product.events` …)
- `EventJson`: `toJson`, `fromJson(json, XxxEvent.class)`, `readEventId`, `readEventType`. 실패 시 `BusinessException(EVENT_SERIALIZE_FAILED / EVENT_DESERIALIZE_FAILED)`

### user-service에서 쓰는 규칙

- 대시보드 읽기 모델은 `ShopSubscribed`, `ShopUnsubscribed`, `OrderPaid`, `OrderDeliveryUpdated`, `OrderCanceled`를 받는다. 이벤트 클래스를 서비스 안에 따로 만들지 않는다.
- 쇼핑몰 이벤트의 `LocalDateTime`은 Asia/Seoul로 해석한다.
- 주문 배송 상태는 문자열(order-service `DeliveryStatus` 값)로 받는다. 상수 클래스가 common-event에 없어 `dashboard/domain/model/ShipmentStatus`에 둔다.
- 필드 추가는 하위 호환이다. common-event 버전을 올릴 때는 받는 이벤트의 필드 변경을 확인한다.
- 필요한 이벤트가 common-event에 없으면 만들지 않고 [development_plan.md 타 팀 요청](development_plan.md#타-팀-요청)에 적는다.
