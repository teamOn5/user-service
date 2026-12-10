# 유저 프로필 서비스

이 애플리케이션(`user-profile-service`)은 유저 프로필만 소유한다. 닉네임, 표시 이름, 이미지 참조, 연락처가 그 범위다.

로그인, 로그아웃, 비밀번호, JWT, 리프레시 토큰, OTP, 세션, 인증 메일은 이 서비스에 없다. 역할·등급 정본도 없다(계정 쪽 `users.role`이 정본이며 프로필에 복사하지 않는다). 쇼핑몰 정보와 플랫폼 관리자 계정은 다루지 않는다.

계정 uuid는 게이트웨이가 넣는 `X-Account-Id` 헤더만 사용한다. 평문 로그인 아이디로 프로필을 찾지 않는다.

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| GET | `/api/v1/profiles/me` | 내 프로필 조회 |
| PATCH | `/api/v1/profiles/me` | 닉네임, 표시 이름, 이미지 참조, 연락처 수정 |

수정 본문은 `nickname`, `displayName`, `imageRef`, `contact`만 반영한다.

프로필 행 저장과 프로필 아웃박스 기록만 한 트랜잭션이다. 아웃박스 발행, 메일, 계정 서비스 호출은 그 트랜잭션 밖에 둔다. 실패 메시지는 공통 모듈의 `BusinessException`과 `PROFILE` 접두 에러 코드다. 사용자에게는 `errorCode.message()`를 돌려주고, 상세 문자열은 로그에만 남긴다.

스키마는 `src/main/resources/db/cmd_profile.sql`이다.
