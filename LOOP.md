# LivePick AI Agent Development Loop (`user-service`)

## 1. 목적

AI Agent가 `user-service`의 개발 규칙(`AGENTS.md`)과 레이어 우선 헥사고날 아키텍처(`domain` ← `application(port)` ← `adapter`)를 지키면서 기능을 분석·구현하고, 빌드·테스트·계약 검증을 반복해 회귀 오류 없는 결과물을 만들도록 한다.

---

## 2. 전체 실행 루프

```text
[1. OBSERVE]
이슈 · 기존 코드 · 명세(docs/profile_api_spec.md) · 백로그 확인
        ↓
[2. PLAN]
이슈 단위 작업 범위 제한 (20파일, ±500줄) 및 구현 계획
        ↓
[3. DESIGN]
port·adapter 책임 · 트랜잭션 경계 · API/Kafka/DDL 정합성 점검
        ↓
[4. IMPLEMENT]
코드 + 단위/API/통합 테스트 구현
        ↓
[5. TEST]
./gradlew clean test build 실행 및 통과 확인
        ↓
[6. VERIFY]
ApiResponse · ErrorCodeValidator · ArchitectureTest · 소유권·동시성·멱등성 검증
        ↓
    문제 발생?
     ↙     ↘
   YES      NO
    ↓        ↓
[7. FIX]  [8. DOCS SYNC & REVIEW]
원인 수정    명세·백로그 동기화 · git diff 검토 · PR 초안 작성
    ↓        ↓
    └──→ 재검증 (TEST → VERIFY)
             ↓
          [COMPLETE]
```

---

## 3. 단계별 실행 규칙

### STEP 1. OBSERVE - 프로젝트 분석
코드를 수정하기 전에 반드시 확인한다.
* `AGENTS.md`, `CLAUDE.md`, `README.md`, `build.gradle`, `application.yaml`
* `docs/development_plan.md`에서 요청받은 항목(U-xx)의 초안·선행 작업·상태. 이슈가 아직 없으면 그 항목 하나만 발행하고 표에 번호를 기록한다.
* `docs/profile_api_spec.md`의 해당 API, `src/main/resources/db/cmd_profile.sql`
* 같은 기능의 기존 코드와 테스트, `ArchitectureTest`
* 현재 Git 브랜치(`develop` 기준 최신화 여부)
* 다른 서비스 계약이 걸리면 그 저장소의 최신 `develop` (예: order-service `AddressClient`, live-service `media`)

규칙:
1. 기존 코드를 충분히 읽기 전에 새 코드를 작성하지 않는다.
2. 문서에 정의되지 않은 비즈니스 정책을 추측해 구현하지 않는다. (먼저 질문)

### STEP 2. PLAN - 구현 계획
* 대상 파일(수정/신규)을 20개 이하, 추가+삭제 500줄 이하로 제한한다. 넘으면 구현 전에 PR stack 분할안을 제시한다.
* 범위를 벗어나는 리팩터링을 섞지 않는다.
* DB 스키마 변경, 다른 서비스와의 계약 변경, 의존성 추가, CI/CD 수정은 사전 승인을 받는다.

### STEP 3. DESIGN - 설계 검증
* `adapter.in.web`: 요청 검증(`@Valid`)·Command 변환·응답 변환만. Swagger 어노테이션은 `docs/{이름}ControllerDocs`
* `application.port.in`: 유스케이스 하나에 인터페이스 하나, 입력은 `Command` record
* `application.service`: `@Transactional` 경계, 잠금·멱등 처리, `port.out`만 사용
* `domain`: 상태 전이와 불변식(배송지 개수·기본 규칙 등), 프레임워크 의존 금지
* `adapter.out`: JPA Entity·리포지토리·영속 어댑터, Redis, S3. 도메인 ↔ 엔티티 변환은 어댑터에서

### STEP 4. IMPLEMENT - 코드 구현
* Java 17, Spring Boot 4.0.9, JPA + Flyway(MySQL `cmd_profile`), Kafka, `common-module`
* 기능별 `ErrorCode`(`^[A-Z]+\d{4}$`)와 `BusinessException`
* 민감 정보(비밀번호, 내부 토큰 키, AWS 키, IP) 하드코딩 금지
* API를 만들면 `http/{이름}.http`와 Swagger 문서 인터페이스를 함께 만든다.

### STEP 5. TEST - 테스트 실행
```bash
./gradlew clean test
./gradlew build
```
* 정상 입력, 경계값, 예외 상황, 소유권(다른 계정 404), 역할(MANAGER 403), 동시성, 이벤트 멱등을 검증한다.
* 실제로 실행해 통과를 확인하지 않은 테스트를 PASS로 보고하지 않는다.

### STEP 6. VERIFY - 계약 검증
* 응답이 `ApiResponse` 형식이고 HTTP 상태와 `status`가 같다.
* 새 에러 코드가 `ErrorCodeValidator`를 통과한다.
* `ArchitectureTest`가 통과하고, 새 쓰기 서비스가 `@Transactional` 규칙에 들어갔다.
* 명세(`profile_api_spec.md`)와 실제 경로·필드·에러 코드가 같다.
* 마이그레이션이 MySQL에서 적용되고 `ddl-auto: validate`를 통과한다 (스키마를 바꾼 경우 로컬 MySQL로 확인).

### STEP 7. FIX
* 원인을 찾아 고친다. 테스트를 지우거나 `@Disabled`로 우회하지 않는다.

### STEP 8. DOCS SYNC & REVIEW
* 명세나 정책이 바뀌었으면 `docs/profile_api_spec.md`, `AGENTS.md`를 같이 고친다.
* `docs/development_plan.md` 표의 상태를 고친다.
* `git diff`로 범위 밖 변경, 디버깅 코드, 주석 흔적을 확인한다.

---

## 4. 완료 보고 형식

```markdown
## 작업 결과 (U-xx, #이슈)
- 변경 요약
- 변경 파일 표 (번호 | 파일 | 상태 | 변경 내용)
- 테스트: 실행한 명령과 결과 (통과 n개 / 실패 n개)
- 확인하지 못한 것, 남은 위험
- 다음 작업 제안
```
