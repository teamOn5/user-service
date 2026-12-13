-- 프로필의 등급 표시 복사본(grade_label)을 없앤다.
-- 역할·등급 정본은 계정(auth) 쪽 users.role 이며, 화면 표시가 필요하면 그 값을 쓴다.
ALTER TABLE user_profiles DROP COLUMN grade_label;
