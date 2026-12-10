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
