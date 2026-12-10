# 유저 프로필 서비스

이 애플리케이션(`user-profile-service`)은 유저 프로필만 소유한다. 닉네임, 표시 이름, 이미지 참조, 연락처가 그 범위다.

로그인, 로그아웃, 비밀번호, JWT, 리프레시 토큰, OTP, 세션, 인증 메일은 이 서비스에 없다. 역할·등급 정본도 없다(계정 쪽 `users.role`이 정본이며 프로필에 복사하지 않는다). 쇼핑몰 정보와 플랫폼 관리자 계정은 다루지 않는다.

계정 uuid는 게이트웨이가 넣는 `X-Account-Id` 헤더만 사용한다. 평문 로그인 아이디로 프로필을 찾지 않는다.

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| GET | `/api/v1/profiles/me` | 내 프로필 조회 |
| PATCH | `/api/v1/profiles/me` | 닉네임, 표시 이름, 이미지 참조, 연락처 수정 |
| PUT | `/api/v1/profiles/me/contact` | 휴대폰 번호 변경 (본인인증 없음, 숫자만 저장) |
| GET | `/api/v1/profiles/nicknames/availability?nickname=` | 닉네임 사용 가능 확인 (구매자·판매자 합쳐서, 내 닉네임이면 가능) |

- `X-User-Role`로 프로필을 고른다: `MEMBER`(또는 헤더 없음) → 구매자, `SELLER` → 판매자, `MANAGER`·모르는 값 → `403 PROFILE4030`.
- 수정은 부분 수정이다. `nickname`, `displayName`, `imageRef`, `contact` 중 보낸 값만 바꾸고, 프로필이 없으면 `404 PROFILE4040`이다.
- 같은 계정의 동시 수정은 프로필 행 잠금으로 줄 세운다. 요청 예시는 `http/profile.http`.

프로필 행 저장과 프로필 아웃박스 기록만 한 트랜잭션이다. 아웃박스 발행, 메일, 계정 서비스 호출은 그 트랜잭션 밖에 둔다. 실패 메시지는 공통 모듈의 `BusinessException`과 `PROFILE` 접두 에러 코드다. 사용자에게는 `errorCode.message()`를 돌려주고, 상세 문자열은 로그에만 남긴다.

구매자 프로필은 `user_profiles`, 판매자 프로필은 `seller_profiles`에 둔다. auth-service가 `POST /internal/profiles`의 `accountRole`(없으면 `MEMBER`)로 어느 쪽에 열지 정한다. 역할 없이 구매자 쪽에 열린 기존 판매자 프로필은 `SELLER`로 처음 쓸 때 판매자 쪽으로 옮긴다. 닉네임은 두 테이블을 합쳐 하나만 쓸 수 있도록 `profile_nicknames`(PK `nickname`)에 함께 등록한다. 배송지 잠금도 두 테이블을 같은 순서(구매자 → 판매자)로 본다.

스키마는 `src/main/resources/db/cmd_profile.sql`이다.

## 마이페이지 대시보드 읽기 모델

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| GET | `/api/v1/profiles/me/dashboard/summary` | 구독 쇼핑몰 수, 진행중 주문 수(배송준비 + 배송중) |

`shop.events`(ShopSubscribed / ShopUnsubscribed)와 `order.events`(OrderPaid / OrderDeliveryUpdated / OrderCanceled)를 구독해 `dash_subscription`, `dash_order_shipment`에 상태 행을 둔다. 숫자는 조회할 때 센다.

- 같은 이벤트는 `dash_processed_event`(eventId)로 한 번만 반영한다. 처리 기록은 14일 뒤 지운다.
- envelope의 `occurredAt`이 반영된 상태보다 오래된 이벤트는 무시한다.
- 진행중 주문은 쇼핑몰별 배송 단위로 센다. 상태는 order-service `DeliveryStatus` 값을 그대로 저장한다.
- 형식이 잘못된 이벤트는 재시도 없이, 그 밖의 실패는 1초 간격 3번 재시도 후 `{topic}.dlq`로 옮긴다.
- 처음 붙는 Consumer Group은 토픽의 처음부터 읽어 배포 전 이벤트도 반영한다.
- 보유 쿠폰·미확인 알림·ON AIR 수는 발행되는 이벤트가 없어 각 서비스 API를 쓴다.

Kafka 주소는 `SPRING_KAFKA_BOOTSTRAP_SERVERS`, 리스너는 `DASHBOARD_CONSUMER_ENABLED=false`로 끌 수 있다.

## 배송지

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| GET | `/api/v1/profiles/me/addresses` | 내 배송지 목록 (기본 먼저, 나머지는 등록 순) |
| POST | `/api/v1/profiles/me/addresses` | 배송지 추가 |
| PATCH | `/api/v1/profiles/me/addresses/{addressId}` | 배송지 수정 |
| DELETE | `/api/v1/profiles/me/addresses/{addressId}` | 배송지 삭제 (기본 배송지는 불가) |
| PUT | `/api/v1/profiles/me/addresses/{addressId}/default` | 기본 배송지 변경 |

- 계정당 최대 3개, 기본은 항상 1개다. 첫 배송지는 자동으로 기본이 된다.
- 같은 계정의 동시 요청은 `user_profiles` 행 `SELECT … FOR UPDATE`로 줄 세운다. 프로필이 없으면 `404 PROFILE4040`.
- 기본 1개는 DB의 생성 컬럼 `default_owner` UNIQUE로 한 번 더 막는다.
- `X-User-Role`이 `MANAGER`면 `403 PROFILE4030`. 요청 예시는 `http/address.http`.

주문용 내부 API (Gateway 라우트 없음, order-service가 호출):

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| GET | `/internal/users/{accountUuid}/addresses/{addressUuid}` | 배송지 조회 |
| GET | `/internal/users/{accountUuid}/addresses/default` | 기본 배송지 조회 |

응답 필드는 order-service `AddressInfo`와 같다. 요청 예시는 `http/internal-address.http`.
