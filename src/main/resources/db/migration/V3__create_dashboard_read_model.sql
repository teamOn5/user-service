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
