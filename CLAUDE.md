# user-service

MSA 프로젝트(teamOn5)의 유저 프로필 서버(`user-profile-service`). Java + Spring Boot, 레이어 우선 헥사고날 아키텍처(auth-service와 같은 배치).
구매자·판매자 프로필, 배송지, 최근 본 콘텐츠, 마이페이지 요약 읽기 모델을 담당한다. 로그인·비밀번호·이메일·탈퇴는 auth-service 소유다.

## 상세 문서

작업과 관련된 문서를 먼저 읽는다.

| 문서 | 내용 | 읽어야 할 때 |
|---|---|---|
| [AGENTS.md](AGENTS.md) | 라우팅·인프라, 레이어 우선 헥사고날 패키지 구조, 데이터 소유 경계, 확정 정책, 미결정 정책 | 모든 작업 전 (반드시) |
| [LOOP.md](LOOP.md) | 분석 → 계획 → 설계 → 구현 → 테스트 → 검증 루프, 완료 보고 형식 | 기능 구현을 시작할 때 |
| [docs/development_plan.md](docs/development_plan.md) | 백로그(U-xx), 결정 사항(D-xx), 이슈 초안, 타 팀 요청 | 이슈 발행·작업 시작 요청을 받았을 때 |
| [docs/profile_api_spec.md](docs/profile_api_spec.md) | 마이페이지·내부 API 경로, 요청·응답, 에러 코드 | API 작업 |
| [docs/code-style.md](docs/code-style.md) | 포맷, import, 주석, 테스트 작성 규칙 | 코드나 테스트를 작성·수정할 때 |
| [docs/convention.md](docs/convention.md) | API 경로, 인증 헤더, 에러 코드, 동시성, Kafka, 저장소 | API·예외·통신·저장소 작업 |
| [docs/common-module.md](docs/common-module.md) | common-core/web/monitoring/auth/event 클래스와 규칙 | 공통 모듈 클래스를 쓰거나 설정을 추가할 때 |
| [docs/git-workflow.md](docs/git-workflow.md) | 이슈 발행, 브랜치, 커밋 메시지, 커밋 전 검수, PR 템플릿, CI/CD | 이슈·커밋·push·PR을 요청받았을 때 (반드시) |
| [src/main/resources/db/cmd_profile.sql](src/main/resources/db/cmd_profile.sql) | 누적 스키마 | 엔티티·저장소 작업 |

## 빌드 및 실행

```bash
./gradlew build        # Windows: gradlew.bat build
./gradlew test
./gradlew bootRun --args='--spring.profiles.active=local'
```

- 공통 모듈을 GitHub Packages에서 받는다. `~/.gradle/gradle.properties`의 `githubUsername`, `githubToken`(`read:packages`) 또는 환경변수 `GITHUB_USERNAME`, `GITHUB_TOKEN`이 필요하다. 환경변수가 먼저 쓰이므로 `GITHUB_TOKEN`에 `read:packages`가 없으면 401이 난다. 토큰은 절대 커밋하지 않는다.
- `../common-module` 폴더가 있으면 includeBuild로 로컬 공통 모듈(`0.0.1-SNAPSHOT`)을 쓴다.
- 접속 정보는 환경변수로 받는다: `SPRING_DATASOURCE_*`, `SPRING_KAFKA_BOOTSTRAP_SERVERS`, `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`, `INTERNAL_TOKEN_SECRET`
- `local` 프로필(`application-local.yml`)은 `teamOn5/config/.env`에서 DB 비밀번호를 읽는다.
- 테스트는 `src/test/resources/application.yaml`로 외부 인프라 없이 뜬다 (H2 MySQL 모드, Flyway 끔, `create-drop`, Kafka 리스너 끔).
- CI(`.github/workflows/ci.yml`)는 작업 브랜치 push와 `develop`/`main` 대상 PR마다 빌드·테스트한다.

## 기술 스택

| 항목 | 값 |
|---|---|
| Java | 17 (toolchain) |
| Spring Boot | 4.0.9 |
| Spring Cloud | 2025.1.4 (Eureka Client) |
| 빌드 | Gradle, Groovy DSL |
| Web | webmvc, validation, springdoc-openapi 3.0.3 |
| 저장소 | JPA + Flyway (MySQL `cmd_profile`) |
| 메시징 | spring-boot-starter-kafka, common-event 1.6.0 |
| 공통 | common-core·web 0.1.0, common-monitoring 0.2.0, common-auth 0.3.0 |
| 테스트 | JUnit 5, AssertJ, ArchUnit 1.3.0, H2 |

## 패키지 구조

기본 패키지 `com.teamon5.livepick`. 구조와 레이어 규칙은 [AGENTS.md 2장](AGENTS.md#2-아키텍처--패키지-구조-레이어-우선-헥사고날)을 따른다.

- 최상위는 `domain` / `application(port.in, port.out, service, view)` / `adapter(in.web(docs, dto), in.kafka, in.scheduler, out.persistence …)`다. 기능(프로필·배송지·최근 본 콘텐츠·대시보드)은 클래스 이름으로 구분한다.
- 기능별 최상위 패키지(`profile/`, `address/` …)와 레이어드(`presentation`, `infrastructure`) 패키지를 만들지 않는다.
- 하위 패키지는 실제 코드를 처음 추가하는 이슈에서 만든다. 빈 패키지와 `.gitkeep`을 미리 만들지 않는다.

## 핵심 규칙 요약

- 응답은 `ApiResponses`로 만든 `ResponseEntity<ApiResponse<T>>`, 예외는 `BusinessException` + 기능별 에러 코드(`PROFILE4040` 형식)를 쓴다.
- 외부 경로는 `/api/v1/profiles/**`, 내부 경로는 `/internal/**`다.
- 소유자는 `X-Account-Id`(계정 UUID)로, 프로필 종류는 `X-User-Role`로 판단한다.
- 다른 사람의 리소스는 404로 숨긴다.
- 스키마 변경은 새 Flyway 마이그레이션과 `cmd_profile.sql`을 함께 고친다. 머지된 마이그레이션은 고치지 않는다.
- auth-service 소유 데이터(로그인 아이디, 이메일, 비밀번호, 탈퇴)를 이 서비스에 만들지 않는다.
- [AGENTS.md 4-5](AGENTS.md#4-5-미결정-정책-추측-구현-금지) 미결정 정책은 추측해서 구현하지 않는다.

## 코드 규칙

- 요청하지 않은 기능을 추가하지 않는다. 지금 작업에서 쓰지 않는 파일·클래스·인터페이스를 미리 만들지 않는다.
- 단일 책임 원칙을 따른다. 유스케이스 하나에 `port.in` 인터페이스 하나를 둔다.
- 테스트를 작성하고(JUnit 5 + AssertJ, 메서드명은 한글 + 언더스코어), 기존 테스트가 깨지지 않게 한다.
- 생성·상태 변경 작업은 동시성 테스트를 반드시 추가한다. ([convention.md](docs/convention.md#동시성))
- API를 구현하면 루트의 `http/` 폴더에 Controller 단위 `.http` 파일(정상 요청과 주요 오류 케이스)을 함께 만든다.
- 주석은 **왜**가 필요한 곳에만 쓴다. AI 작성 흔적, 이모지, 장식용 주석을 남기지 않는다.
- TODO / FIXME를 새로 넣지 않는다. 이미 있는 것은 개발자 승인 없이 삭제하거나 수정하지 않는다.

## 도메인 모델 규칙

- VO는 정규식이나 여러 필드가 얽힌 규칙(닉네임, 휴대폰 번호, 우편번호)이 있을 때 만든다. 단순 길이·null 검증은 정적 팩토리에서 하고 `BusinessException`을 던진다.
- 엔티티는 `@Builder` 없이 정적 팩토리로 생성한다. DTO는 record로 쓴다.
- 외부에 노출되는 식별자(API, 이벤트, 타 서비스 호출)는 UUID다. 내부 DB 기본 키(`Long id`)는 밖으로 드러내지 않는다.
- JPA 연관관계를 쓰지 않는다. 같은 서비스 안의 참조도 ID로만 한다.

## 작업 원칙 (Claude)

- 작업을 시작하기 전에 `git fetch`로 최신 `develop`을 확인한다. 작업 브랜치가 뒤처져 있으면 먼저 알린다.
- 이슈는 개발자가 요청한 백로그 항목 하나만 발행한다. ([git-workflow.md](docs/git-workflow.md#이슈))
- 구현 전에 작업 범위와 변경 계획을 간단히 설명한다. 요구사항이 불명확하면 선택지(추천안 먼저)로 질문한다.
- 락 전략, 저장소 선택 같은 기술 결정은 대안을 비교해 개발자에게 묻고 진행한다.
- 명세대로 구현하면 데이터 정합성 문제가 생기는 경우는 그대로 구현하지 말고 먼저 알린다.
- 다른 저장소(order-service, live-service 등)를 참고하라고 하면 구현 방식만 참고한다. 패키지 구조, 이름, 레이어 배치는 이 문서와 AGENTS.md를 따른다.
- 프로젝트나 공통 모듈에 없는 클래스, 메서드, 라이브러리를 쓰지 않는다.
- 실행하지 않은 테스트를 실행했다고 보고하지 않는다. 테스트가 실패하면 삭제하거나 우회하지 않는다.
- 보고·질문은 한국어로 한다.
- **Git commit, push, PR 생성, merge는 개발자가 명시적으로 요청할 때만 한다.**
