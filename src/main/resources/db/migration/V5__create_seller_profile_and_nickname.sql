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

INSERT INTO profile_nicknames (nickname, account_uuid, created_at)
SELECT nickname, account_uuid, created_at FROM user_profiles;
