-- 유저 프로필 데이터베이스(cmd_profile).
-- 닉네임, 표시 이름, 이미지, 연락처만 둔다.
-- 역할·등급 정본은 계정 데이터베이스에 있으므로 이 스키마에 두지 않는다.
-- 비밀 해시, 리프레시 토큰, OTP, 세션 컬럼은 두지 않는다.
-- 계정 uuid는 식별 컬럼만 두고 물리 외래키는 걸지 않는다.

CREATE TABLE user_profiles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  account_uuid CHAR(36) NOT NULL,
  nickname VARCHAR(20) NOT NULL,
  display_name VARCHAR(50) NOT NULL,
  image_ref VARCHAR(255) NULL,
  contact VARCHAR(100) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_profiles_account_uuid (account_uuid),
  UNIQUE KEY uk_user_profiles_nickname (nickname)
) ENGINE=InnoDB;

CREATE TABLE profile_outbox (
  id BIGINT NOT NULL AUTO_INCREMENT,
  event_id CHAR(36) NOT NULL,
  event_type VARCHAR(50) NOT NULL,
  aggregate_id CHAR(36) NOT NULL,
  payload VARCHAR(2000) NOT NULL,
  published TINYINT(1) NOT NULL DEFAULT 0,
  created_at DATETIME(6) NOT NULL,
  published_at DATETIME(6) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_profile_outbox_event_id (event_id)
) ENGINE=InnoDB;

-- 마이페이지 대시보드 읽기 모델.
-- shop.events · order.events 를 구독해 채운다. 숫자를 더하고 빼는 카운터 대신 상태 행을 두고, 조회할 때 센다.
-- 이벤트가 늦게 오거나 순서가 바뀌어도 last_event_at 보다 오래된 이벤트는 반영하지 않는다.

-- 이미 처리한 이벤트. 상태 반영과 같은 트랜잭션에서 넣어 같은 이벤트를 두 번 반영하지 않는다.
CREATE TABLE IF NOT EXISTS dash_processed_event (
  event_id CHAR(36) NOT NULL,
  event_type VARCHAR(50) NOT NULL,
  processed_at DATETIME(6) NOT NULL,
  PRIMARY KEY (event_id),
  KEY idx_dash_processed_event_processed_at (processed_at)
) ENGINE=InnoDB;

-- 쇼핑몰 구독 상태 (ShopSubscribed / ShopUnsubscribed).
-- 해지해도 행을 지우지 않는다. 늦게 온 구독 이벤트가 해지된 구독을 되살리지 않게 하기 위해서다.
CREATE TABLE IF NOT EXISTS dash_subscription (
  account_uuid CHAR(36) NOT NULL,
  shop_uuid CHAR(36) NOT NULL,
  status VARCHAR(20) NOT NULL,
  subscribed_at DATETIME(6) NULL,
  last_event_at DATETIME(6) NOT NULL,
  PRIMARY KEY (account_uuid, shop_uuid),
  KEY idx_dash_subscription_account_status (account_uuid, status)
) ENGINE=InnoDB;

-- 주문의 쇼핑몰별 배송 상태 (OrderPaid / OrderDeliveryUpdated / OrderCanceled).
-- status 는 order-service DeliveryStatus 값을 그대로 둔다. 진행중 = READY_FOR_SHIPPING, IN_DELIVERY.
CREATE TABLE IF NOT EXISTS dash_order_shipment (
  order_uuid CHAR(36) NOT NULL,
  shop_uuid CHAR(36) NOT NULL,
  account_uuid CHAR(36) NOT NULL,
  status VARCHAR(30) NOT NULL,
  last_event_at DATETIME(6) NOT NULL,
  PRIMARY KEY (order_uuid, shop_uuid),
  KEY idx_dash_order_shipment_account_status (account_uuid, status)
) ENGINE=InnoDB;

-- 마이페이지 배송지. 계정당 최대 3개이고 기본 배송지는 항상 1개다.
-- 개수 규칙은 애플리케이션이 계정 단위로 잠가서 지킨다.
-- 기본 배송지 1개는 default_owner 유니크로 DB에서도 막는다. 기본이 아닌 행은 NULL 이라 유니크에 걸리지 않는다.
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

-- 판매자 프로필. 구매자(user_profiles)와 컬럼이 같고, 계정 역할(X-User-Role)로 어느 테이블을 쓸지 고른다.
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

-- 닉네임은 구매자·판매자를 합쳐 하나만 쓸 수 있다. 두 테이블의 유니크로는 막을 수 없어 공용 등록 테이블을 둔다.
CREATE TABLE profile_nicknames (
  nickname VARCHAR(20) NOT NULL,
  account_uuid CHAR(36) NOT NULL,
  created_at DATETIME(6) NOT NULL,
  PRIMARY KEY (nickname),
  UNIQUE KEY uk_profile_nicknames_account_uuid (account_uuid)
) ENGINE=InnoDB;

