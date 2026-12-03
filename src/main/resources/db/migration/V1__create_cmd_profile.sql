-- 유저 프로필 데이터베이스(cmd_profile).
-- 닉네임, 표시 이름, 이미지, 등급 표시, 연락처만 둔다.
-- 등급 배정 정본은 계정 데이터베이스에 있으므로 이 스키마에 배정 테이블을 만들지 않는다.
-- 비밀 해시, 리프레시 토큰, OTP, 세션 컬럼은 두지 않는다.
-- 계정 uuid는 식별 컬럼만 두고 물리 외래키는 걸지 않는다.

CREATE TABLE IF NOT EXISTS user_profiles (
  id BIGINT NOT NULL AUTO_INCREMENT,
  account_uuid CHAR(36) NOT NULL,
  nickname VARCHAR(20) NOT NULL,
  display_name VARCHAR(50) NOT NULL,
  image_ref VARCHAR(255) NULL,
  grade_label VARCHAR(50) NULL,
  contact VARCHAR(100) NULL,
  created_at DATETIME(6) NOT NULL,
  updated_at DATETIME(6) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_profiles_account_uuid (account_uuid),
  UNIQUE KEY uk_user_profiles_nickname (nickname)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS profile_outbox (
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
