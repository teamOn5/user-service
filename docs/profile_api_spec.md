# user-service API 명세 (마이페이지)

> 상태: 확정 v1 · 2026-12-11 · 결정 사항(D-xx)은 [development_plan.md](development_plan.md#결정-사항)에 있다.
> 화면 기준: 마이페이지 홈 · 개인정보 수정 · 배송지 관리 · 배송지 추가/수정 모달.
> 프론트(`front-end` develop)의 임시 계약(`src/service/profile/**`)과 필드 이름을 맞췄다. 다른 이름을 쓴 곳은 표에 적었다.

## 0. 공통

| 항목 | 규칙 |
|---|---|
| 경로 | 외부 `/api/v1/profiles/**` (Gateway가 경로 그대로 user-profile-service로 보냄). 내부 `/internal/**` (Gateway 라우트 없음, 버전 없음) |
| 인증 | Gateway가 넣는 `X-Account-Id`(계정 UUID), `X-User-Role`(`MEMBER`/`SELLER`/`MANAGER`). 검증은 common-auth `access-rules` |
| 응답 | `ApiResponses`로 만든 `ResponseEntity<ApiResponse<T>>` |
| 식별자 | 외부에는 UUID만 쓴다. 내부 `Long id`는 노출하지 않는다 |
| 시각 | 시간대 없는 ISO-8601(`LocalDateTime`, Asia/Seoul) |
| 에러 코드 | `^[A-Z]+\d{4}$`. 프로필 `PROFILE`, 배송지 `ADDRESS`, 최근 본 콘텐츠 `RECENTVIEW` |
| 휴대폰 번호 | 요청은 하이픈 있어도·없어도 받고, 숫자만(`01012345678`) 저장한다. 응답도 숫자만 준다 (D-9) |

### 프로필 종류 (구매자 / 판매자)

- 구매자(`MEMBER`)는 `user_profiles`, 판매자(`SELLER`)는 `seller_profiles`에 저장한다. 화면은 같은 마이페이지를 쓴다.
- API 경로와 응답 모양은 둘이 같다. 서버가 `X-User-Role`로 테이블을 고른다 (D-2). 응답의 `role`로 화면 배지("유저 롤")를 그린다.
- `MANAGER`는 프로필이 없다. 마이페이지 API를 부르면 `403 PROFILE4030`. 모르는 역할 값도 `403 PROFILE4030`이다.
- `X-User-Role`이 없으면(서비스 직접 호출) `MEMBER`로 본다.
- 닉네임은 두 테이블을 합쳐 하나만 쓸 수 있다 (D-1).

---

## 1. 내 프로필

### 1-1. 내 프로필 조회 `GET /api/v1/profiles/me` (기존, 응답 확장)

마이페이지 홈 프로필 카드, 개인정보 수정 화면.

응답 `200`

| 필드 | 타입 | 설명 |
|---|---|---|
| `accountUuid` | String | 계정 UUID |
| `role` | String | **추가.** `MEMBER` / `SELLER` |
| `nickname` | String | 닉네임 |
| `displayName` | String | 표시 이름 (헤더 이름 칩) |
| `imageUrl` | String? | **추가.** 프로필 사진 주소. 없으면 null (화면은 닉네임 첫 글자). 사진 저장소(U-07) 전까지 항상 null |
| `imageRef` | String? | 저장된 이미지 키. 하위 호환용, 프론트 전환 후 제거 |
| `contact` | String? | 휴대폰 번호(숫자만). 홈 화면 마스킹은 프론트가 한다 |
| `updatedAt` | String | **추가.** 마지막 정보 변경 시각 |

- 로그인 아이디, 이메일, 가입일, 소셜 연동은 auth-service 데이터다. user-service는 주지 않는다 (AU-3 `GET /api/v1/auth/me`).

### 1-2. 내 프로필 수정 `PATCH /api/v1/profiles/me` (기존, 부분 수정으로 변경)

개인정보 수정의 "수정사항 저장하기".

요청 — 보낸 필드만 바꾼다. 빠진 필드(null)는 그대로 둔다.

| 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `nickname` | String | - | 한글·영문·숫자·`_` 2~20자 |
| `displayName` | String | - | 1~50자 |

응답 `200` 1-1과 같음

| 오류 | 경우 |
|---|---|
| `400 PROFILE4003` | 닉네임 형식 오류 |
| `400 PROFILE4004` | 표시 이름 형식 오류 |
| `403 PROFILE4030` | `MANAGER`, 모르는 역할 |
| `404 PROFILE4040` | 이 역할의 프로필이 없음. 수정으로 프로필을 만들지 않는다 (개설은 내부 API) |
| `409 PROFILE4090` | 닉네임 중복 (중복 확인 후 저장 사이에 선점된 경우 포함) |

- 같은 계정의 동시 수정은 프로필 행 `SELECT … FOR UPDATE`로 줄 세운다. 다른 필드를 동시에 고쳐도 둘 다 남는다.
- 사진과 휴대폰 번호는 화면에서 따로 저장하므로 1-4, 1-5로 뺀다. 전환 기간에는 `imageRef`·`contact`도 받되, 보내지 않으면 그대로 두고 빈 문자열이면 지운다.

### 1-3. 닉네임 사용 가능 확인 `GET /api/v1/profiles/nicknames/availability?nickname={nickname}`

"중복 확인" 버튼.

응답 `200`

| 필드 | 타입 | 설명 |
|---|---|---|
| `nickname` | String | 정규화(앞뒤 공백 제거)한 닉네임 |
| `available` | boolean | 쓸 수 있으면 true. 내 현재 닉네임이면 true |

| 오류 | 경우 |
|---|---|
| `400 PROFILE4003` | 형식 오류 (확인 전에 형식부터 본다). `nickname`이 없어도 같다 |
| `403 PROFILE4030` | `MANAGER`, 모르는 역할 |

- 확인 결과는 예약이 아니다. 저장할 때 다시 검사하고, 그 사이 선점되면 `409 PROFILE4090`.

### 1-4. 프로필 사진

live-service `media`와 같은 방식이다 (D-6). 업로드 URL 발급 → 클라이언트가 S3에 직접 PUT → 완료 요청 순서다.

#### 1-4-1. 업로드 URL 발급 `POST /api/v1/profiles/me/image/upload-url`

| 요청 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `originalFileName` | String | ✅ | 확장자만 쓴다 |
| `contentType` | String | ✅ | `image/jpeg`, `image/png` |
| `fileSize` | long | ✅ | 1 ~ 10,485,760 (10MB) |

응답 `201`

| 필드 | 타입 | 설명 |
|---|---|---|
| `uploadId` | String | 업로드 티켓 UUID. 완료 요청에 쓴다 |
| `uploadUrl` | String | S3 presigned PUT URL (5분 유효) |
| `imageKey` | String | `profiles/{accountUuid}/{uuid}.{ext}` |
| `expiresIn` | long | 유효 시간(초) |
| `requiredHeaders` | Object | PUT 때 그대로 보낼 헤더 (`Content-Type`) |

#### 1-4-2. 업로드 완료 `POST /api/v1/profiles/me/image/uploads/{uploadId}/complete`

S3 PUT이 끝난 뒤 부른다. 서버가 S3 객체의 크기·Content-Type이 발급 때 값과 같은지 확인하고 프로필 사진으로 바꾼다. 이미 완료한 티켓이면 같은 결과를 돌려준다.

응답 `200` 1-1과 같음

#### 1-4-3. 기본 이미지로 변경 `DELETE /api/v1/profiles/me/image`

응답 `200` 1-1과 같음 (`imageUrl` = null)

| 오류 | 경우 |
|---|---|
| `400 PROFILE4005` | 형식이 JPG·PNG가 아님 |
| `400 PROFILE4008` | 10MB 초과 |
| `403 PROFILE4031` | 다른 계정의 업로드 티켓 |
| `404 PROFILE4041` | 없는 업로드 티켓 |
| `409 PROFILE4092` | S3에 객체가 없거나 크기·형식이 발급 때와 다름 |
| `410 PROFILE4100` | 업로드 티켓 만료 (5분) |
| `502 PROFILE5020` | 스토리지 오류 |

- 1:1 비율은 프론트가 자른다. 서버는 형식과 크기만 본다.
- `imageUrl`은 저장한 키로 만든 S3 주소다. 버킷이 공개 읽기가 아니면 presigned GET으로 바꾼다 (INFRA-1).

### 1-5. 휴대폰 번호 변경 `PUT /api/v1/profiles/me/contact`

"번호 저장". 본인인증이 준비되지 않아 입력한 번호를 바로 저장한다.

| 요청 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `contact` | String | ✅ | `01[016789]` + 7~8자리. 하이픈 허용, 숫자만 저장 |

응답 `200` 1-1과 같음

| 오류 | 경우 |
|---|---|
| `400 PROFILE4006` | 형식 오류, 빈 값 |
| `403 PROFILE4030` | `MANAGER`, 모르는 역할 |
| `404 PROFILE4040` | 이 역할의 프로필이 없음 |

- 수정(1-2)과 같은 프로필 행 잠금을 쓴다. 저장하면 `PROFILE_UPDATED` 이벤트를 남긴다.
- 형식 검사는 이 API로 쓸 때만 한다. 기존에 저장된 휴대폰이 아닌 값은 읽을 때 그대로 주고, 전환 기간 1-2의 `contact`도 지금처럼 받는다.
- 본인인증이 생기면 인증 완료 토큰을 받는 방식으로 바꾼다. 지금 만들지 않는다.

### 1-6. 개인정보 수정 화면 중 auth-service가 맡는 것

user-service에 만들지 않는다. 경로는 auth-service 담당과 확정한다 ([development_plan.md 타 팀 요청](development_plan.md#타-팀-요청)).

| 화면 | 상태 | auth-service API |
|---|---|---|
| 로그인 아이디 · 계정 생성일 · 현재 이메일 | 없음 | AU-3 `GET /api/v1/auth/me` |
| 이메일 변경 (8자리 보안 코드) | 없음 | AU-4 `POST /api/v1/auth/email/change-code`, `POST /api/v1/auth/email/change-code/verify` |
| 비밀번호 변경 | **있음** | `PATCH /api/v1/auth/password` (3종류 이상 조합 규칙 일치 확인 AU-5) |
| 회원 탈퇴 신청 | 없음 | AU-2 탈퇴 API + 탈퇴 이벤트. user-service는 이벤트를 받아 프로필·배송지·최근 본 콘텐츠를 지운다 (U-14) |
| 탈퇴 안내 마일리지 | 없음 | 마일리지를 가진 서비스가 없다 (D-10) |

### 1-7. 프로필 개설 (내부, auth-service) `POST /internal/profiles`

auth-service가 회원가입 때 부른다. Gateway 라우트에 없다.

| 요청 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `accountUuid` | String | ✅ | 계정 UUID |
| `accountRole` | String | - | `MEMBER`(구매자) / `SELLER`(판매자). 없으면 `MEMBER` (auth 전환 기간, AU-6) |
| `nickname` | String | ✅ | 1-2와 같음 |
| `displayName` | String | ✅ | 1-2와 같음 |
| `contact` | String | - | 소셜 가입은 보내지 않음 |

응답 `200` 1-1과 같음. 같은 계정으로 다시 부르면 있는 프로필을 그대로 준다.

| 오류 | 경우 |
|---|---|
| `400 PROFILE4007` | `MANAGER`, 모르는 역할 (프로필을 만들지 않음) |
| `409 PROFILE4090` | 닉네임 중복 |

- 역할 없이 열린 기존 판매자 가입분은 구매자 테이블에 있다. `SELLER`로 프로필을 찾을 때(조회·수정·번호 변경·개설 재요청) 판매자 프로필이 없고 같은 계정의 구매자 프로필이 있으면 판매자 테이블로 옮긴다. 계정은 역할이 하나라 그 행을 다른 데서 쓸 일이 없다. 동시에 들어와도 구매자 행 잠금으로 한 번만 옮긴다.

---

## 2. 배송지

화면 규칙
- 계정당 최대 **3개**.
- 첫 배송지는 자동으로 기본(대표) 배송지가 된다. 기본 배송지는 항상 1개다.
- 기본 배송지는 바로 삭제할 수 없다. 다른 배송지를 기본으로 바꾼 뒤 삭제한다. 그래서 1개만 남은 배송지는 지울 수 없다 (D-5).
- 구매자·판매자 모두 계정 단위(`account_uuid`)로 같은 규칙을 쓴다.

### 배송지 응답 `AddressResponse`

| 필드 | 타입 | 설명 |
|---|---|---|
| `addressId` | String | 배송지 UUID |
| `kind` | String | `HOME`(집) / `OFFICE`(회사) / `ETC`(기타). 칩 아이콘 |
| `label` | String | 배송지 이름 (1~10자) |
| `recipientName` | String | 수령인 (1~20자) |
| `phone` | String | 수령인 휴대폰 번호 (숫자만) |
| `zipCode` | String | 우편번호 5자리 |
| `address1` | String | 기본 주소 (주소 검색 결과, 1~200자) |
| `address2` | String | 상세 주소 (0~100자) |
| `deliveryMemo` | String? | 배송 요청사항 (0~50자) |
| `isDefault` | boolean | 기본 배송지 여부 |
| `updatedAt` | String | 마지막 수정 시각 |

- `deliveryMemo`는 프론트 드롭다운 문구를 그대로 저장한다. 직접 입력도 같은 칸이다 (D-8). 기본값 "문 앞 부재 시 경비실 위탁"은 프론트가 채운다.

### 2-1. 내 배송지 목록 `GET /api/v1/profiles/me/addresses`

응답 `200` `AddressResponse[]`. 기본 배송지가 먼저, 나머지는 등록 순. 등록 현황 `n/3`은 배열 길이로 그린다.

### 2-2. 배송지 추가 `POST /api/v1/profiles/me/addresses`

요청 `AddressRequest` — `AddressResponse`에서 `addressId`, `updatedAt`을 뺀 것. `isDefault`는 선택(기본 false).

응답 `201` `AddressResponse`

- 첫 배송지면 `isDefault`와 상관없이 기본이 된다.
- `isDefault=true`면 기존 기본을 해제하고 새 배송지를 기본으로 한다.

| 오류 | 경우 |
|---|---|
| `400 ADDRESS4000` | 필드 형식 오류 (`errors`는 비어 있다. 틀린 필드명은 서버 로그에만 남는다) |
| `409 ADDRESS4090` | 이미 3개 |

### 2-3. 배송지 수정 `PATCH /api/v1/profiles/me/addresses/{addressId}`

요청 `AddressRequest` (전체 값). 응답 `200` `AddressResponse`

- 기본 배송지에서 `isDefault=false`를 보내도 해제하지 않는다 (기본은 항상 1개). 해제하려면 다른 배송지를 기본으로 바꾼다.
- `isDefault=true`면 2-5와 같다.

| 오류 | 경우 |
|---|---|
| `400 ADDRESS4000` | 필드 형식 오류 |
| `404 ADDRESS4040` | 없는 배송지, 다른 사람의 배송지 |

### 2-4. 배송지 삭제 `DELETE /api/v1/profiles/me/addresses/{addressId}`

응답 `200` (data null)

| 오류 | 경우 |
|---|---|
| `404 ADDRESS4040` | 없는 배송지, 다른 사람의 배송지 |
| `409 ADDRESS4091` | 기본 배송지 |

### 2-5. 기본 배송지 변경 `PUT /api/v1/profiles/me/addresses/{addressId}/default`

응답 `200` `AddressResponse`. 이미 기본이면 그대로 200.

| 오류 | 경우 |
|---|---|
| `404 ADDRESS4040` | 없는 배송지, 다른 사람의 배송지 |

### 공통 오류

| 오류 | 경우 |
|---|---|
| `403 PROFILE4030` | `X-User-Role`이 `MANAGER` |
| `404 PROFILE4040` | 프로필이 아직 없는 계정 (계정 잠금 대상 행이 없음) |

### 동시성

- 개수 제한(3개)과 기본 1개 규칙은 같은 계정 요청이 동시에 와도 지켜야 한다. 계정 단위 잠금으로 직렬화한다 (D-3).
- 기본 1개는 DB에서도 한 번 더 막는다 (D-4).

---

## 3. 배송지 내부 API (order-service, 팀 요청 US-1)

Gateway 라우트에 넣지 않는다. order-service가 Feign으로 부른다. 경로·필드는 order-service `AddressClient`/`AddressInfo` 계약을 따른다.

### 3-1. 배송지 조회 `GET /internal/users/{accountUuid}/addresses/{addressUuid}`
### 3-2. 기본 배송지 조회 `GET /internal/users/{accountUuid}/addresses/default`

응답 `200` `InternalAddressResponse`

| 필드 | 타입 | order `AddressInfo` |
|---|---|---|
| `addressUuid` | String | `addressUuid` |
| `addressAlias` | String | `addressAlias` (= `label`) |
| `receiverName` | String | `receiverName` (= `recipientName`) |
| `receiverPhone` | String | `receiverPhone` (= `phone`) |
| `zipCode` | String | `zipCode` |
| `address` | String | `address` (= `address1`) |
| `addressDetail` | String | `addressDetail` (= `address2`) |
| `deliveryMemo` | String? | 없음 (order가 필요하면 추가) |

| 오류 | 경우 |
|---|---|
| `400 PROFILE4002` | 계정 uuid 형식 아님 |
| `404 ADDRESS4040` | 없는 배송지, 다른 계정의 배송지(3-1), 기본 배송지 없음(3-2) |

- 읽기 전용이라 계정 잠금을 잡지 않는다. 프로필이 없는 계정도 배송지가 없으므로 `404 ADDRESS4040`이다.

- 다른 계정의 배송지는 없는 배송지와 같게 404로 숨긴다 (order `AddressClient` 주석과 같은 뜻).
- `receiverPhone` 형식(숫자만 vs `010-1234-5678`)은 order 담당과 맞춘다 (D-9).

---

## 4. 마이페이지 홈 요약

### 4-1. 요약 카드 `GET /api/v1/profiles/me/dashboard/summary` (기존, #34)

응답 `200`

| 필드 | 타입 | 설명 |
|---|---|---|
| `subscribedShopCount` | int | 구독 쇼핑몰 수 (`shop.events`) |
| `inProgressOrderCount` | int | 진행중 주문 (배송 준비 + 배송 중) |
| `readyForShippingCount` | int | 배송 준비 |
| `inDeliveryCount` | int | 배송 중 |

카드별 데이터 출처 (D-7)

| 카드 | 출처 | 상태 |
|---|---|---|
| 진행중 주문 | 4-1 (`order.events` 읽기 모델) | 있음 |
| 구독 쇼핑몰 | 4-1 (`shop.events` 읽기 모델) | 있음 |
| 구독 쇼핑몰 "LIVE 방송중 N곳" | live 시작·종료 이벤트 필요 (LV-1) | 이벤트 없음. 오기 전까지 표시하지 않음 |
| 보유 쿠폰팩 · 임박 | coupon-service `GET /api/v1/coupons/me` 프론트 직접 호출 | 있음 |
| 미확인 알림 | notification-service 프론트 직접 호출 | notification 담당 확인 |

- 카드마다 따로 불러 한 카드가 실패해도("주문 정보를 불러오지 못했어요") 나머지는 보인다.

### 4-2. 구독 쇼핑몰 내역 & 피드

shop-service `GET /api/v1/shop/subscriptions/me`를 프론트가 직접 부른다. user-service는 만들지 않는다. "ON AIR만 보기"는 live 상태가 필요하다 (LV-1 이후 live-service 또는 shop-service 응답에 방송 여부 추가 요청).

---

## 5. 최근 본 콘텐츠 (숏폼 & 상품)

Redis ZSET에 계정별로 최근 N개를 둔다 (D-11). DB에 저장하지 않는다.

### 최근 본 콘텐츠 응답 `RecentViewResponse`

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | String | `{type}:{contentUuid}` |
| `type` | String | `SHORTFORM` / `PRODUCT` |
| `contentUuid` | String | 숏폼·상품 UUID |
| `title` | String | 제목 (기록할 때 받은 값) |
| `thumbnailUrl` | String? | 썸네일 |
| `durationSec` | Integer? | 숏폼 길이(초) |
| `price` | Long? | 상품 가격 (기록 시점 값) |
| `viewedAt` | String | 마지막 조회 시각 |

- `href`는 프론트가 `type`·`contentUuid`로 만든다. 숏폼 조회수(`viewCount`)는 바뀌는 값이라 저장하지 않는다.

### 5-1. 기록 `POST /api/v1/profiles/me/recent-views`

숏폼 재생·상품 상세 진입 때 프론트가 부른다. 같은 콘텐츠면 시각만 갱신한다.

| 요청 필드 | 타입 | 필수 | 규칙 |
|---|---|---|---|
| `type` | String | ✅ | `SHORTFORM` / `PRODUCT` |
| `contentUuid` | String | ✅ | UUID |
| `title` | String | ✅ | 1~100자 |
| `thumbnailUrl` | String | - | 500자 이하 |
| `durationSec` | Integer | - | 0 이상 |
| `price` | Long | - | 0 이상 |

응답 `200` (data null)

### 5-2. 목록 `GET /api/v1/profiles/me/recent-views`

응답 `200` `{ items: RecentViewResponse[], totalCount }`. 최신순. "기록 N개 보관중"은 `totalCount`.

### 5-3. 한 건 삭제 `DELETE /api/v1/profiles/me/recent-views/{id}`
### 5-4. 전체 삭제 `DELETE /api/v1/profiles/me/recent-views`

응답 `200` (data null). 없는 기록을 지워도 200.

| 오류 | 경우 |
|---|---|
| `400 RECENTVIEW4000` | 형식 오류 |

- 제목·썸네일은 클라이언트가 보낸 표시용 값이다. 가격·재고 판단에 쓰지 않는다.

---

## 6. 에러 코드 (추가분)

| 코드 | HTTP | 메시지 |
|---|---|---|
| `PROFILE4007` | 400 | 프로필을 만들 수 없는 계정 역할입니다. (개설 요청의 MANAGER·모르는 역할) |
| `PROFILE4030` | 403 | 마이페이지를 쓸 수 없는 계정입니다. (MANAGER) |
| `ADDRESS4000` | 400 | 배송지 입력값이 올바르지 않습니다. |
| `ADDRESS4040` | 404 | 배송지를 찾을 수 없습니다. |
| `ADDRESS4090` | 409 | 배송지는 최대 3개까지 등록할 수 있습니다. |
| `ADDRESS4091` | 409 | 기본 배송지는 삭제할 수 없습니다. 다른 배송지를 기본으로 바꿔 주세요. |
| `ADDRESS4092` | 409 | 배송지를 저장하지 못했습니다. 다시 시도해 주세요. (동시 저장 충돌) |
| `PROFILE4008` | 400 | 프로필 사진은 10MB 이하여야 합니다. |
| `PROFILE4031` | 403 | 본인이 발급한 업로드가 아닙니다. |
| `PROFILE4041` | 404 | 업로드를 찾을 수 없습니다. |
| `PROFILE4092` | 409 | 업로드한 파일이 요청한 파일과 다릅니다. |
| `PROFILE4100` | 410 | 업로드 시간이 지났습니다. 다시 시도해 주세요. |
| `PROFILE5020` | 502 | 이미지 저장소에 연결할 수 없습니다. |
| `RECENTVIEW4000` | 400 | 최근 본 콘텐츠 입력값이 올바르지 않습니다. |

- 프론트 mock은 `USER4091`·`USER4092`·`USER4041`을 쓴다. 이 문서 코드로 바꿔 달라고 프론트에 전달한다.

## 7. common-auth 경로 규칙 (추가분)

```yaml
access-rules:
  - paths: /internal/**
    access: permit-all
  - paths: /api/v1/profiles/**
    access: authenticated
```

- 배송지·최근 본 콘텐츠도 `/api/v1/profiles/**` 아래라 규칙 추가가 없다. `MANAGER` 거절은 서비스에서 한다 (`PROFILE4030`).
