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
