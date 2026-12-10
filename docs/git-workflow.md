# Git · PR · 배포 규칙

Git commit, push, PR 생성, merge는 개발자가 명시적으로 요청할 때만 한다.

## 작업 순서

이슈 생성 → 브랜치 생성 → 작업 → 테스트 → 커밋 → push → PR

- 이슈는 담당자를 요청자로 지정한다.
- PR 대상 브랜치는 `develop`이다. `main`은 운영 배포 브랜치다.

## 이슈

- 개발 계획과 이슈 초안은 [development_plan.md](development_plan.md)의 백로그(U-xx)에 둔다. GitHub 이슈를 미리 한꺼번에 만들지 않는다.
- 개발자가 `U-xx 진행`처럼 요청하면 그 항목 하나만 이슈로 발행한다.
  1. 최신 `develop`과 선행 항목(내부 U-xx, 타 팀 요청 ID) 상태를 확인한다. 타 팀 선행이 안 됐으면 `local` 고정 구현으로 갈지 먼저 묻는다.
  2. 초안과 달라진 범위를 반영해 이슈를 만든다.
  3. 백로그 표의 `이슈` 칸에 번호를 적고 `상태`를 `진행`으로 바꾼다. PR이 머지되면 `완료`로 바꾼다.
- 제목: `[{타입 대문자}] {한글 설명}`. 예: `[FEAT] 배송지 목록·추가·수정·삭제·기본 변경 API`
- 본문: `### summary` / `### changes` / `### background`. background에는 결정 근거, 제외 범위, 선행 작업, PR stack 계획을 적는다.
- 작업 중 이슈 범위 밖의 기능이 필요해지면 백로그에 항목을 추가하고 개발자에게 알린다.
- 이슈·PR·커밋에 AI 작성 표시(`Generated with Claude Code` 등)나 `Co-Authored-By` AI 트레일러를 넣지 않는다.

## 브랜치

`{커밋 타입}/#{이슈번호}-{브랜치명}` 예: `feat/#40-address-api`, `docs/#38-agent-rules`

커밋 타입: `feat`, `fix`, `chore`, `docs`, `refactor`, `test`, `ci`

## 커밋 메시지

한글로 쓰고 형식은 `{타입} : {메시지} (#{이슈번호})`이다. 예: `feat : 배송지 추가 API (#40)`

## 커밋 전 검수

커밋을 요청받으면 아래 순서대로 진행한다.

1. 테스트를 캐시 없이 실행한다: `./gradlew test --rerun-tasks`. 통과한 경우에만 커밋한다. (문서만 바꾼 경우 생략하고 그렇게 보고한다)
2. 변경 파일을 아래 항목으로 검사한다.
   - AI 작성 흔적, 불필요한 이모지, 장식용 주석
   - 장황하거나 코드와 중복되는 주석
   - **TODO / FIXME 주석**
   - 임시 코드, 디버깅 출력문(`System.out.println` 등), 사용하지 않는 import
   - 요청한 작업과 관계없는 변경
   - 비밀 값(토큰, 비밀번호, IP)
3. **TODO / FIXME가 있으면 커밋하기 전에 위치(파일:라인)와 내용을 개발자에게 먼저 보고한다.**
4. **변경 파일을 표로 먼저 보여준다.** 개발자가 확인한 뒤 커밋한다.

   | 번호 | 파일 | 상태 | 변경 내용 |
   |---|---|---|---|
   | 1 | `src/.../AddressController.java` | 추가 | 배송지 API |

## PR

- 제목: `{타입} : {한글 설명} (#{이슈번호})`
- 본문 끝에 `Closes #{이슈번호}`

### 크기 제한

| 항목 | 제한 | 확인 명령 |
|---|---|---|
| 변경 파일 수 | 20개 이하 | `git diff --name-only develop...HEAD` |
| 변경 줄 수 (추가 + 삭제) | 500줄 이하 | `git diff --shortstat develop...HEAD` |

- 작업을 시작할 때 규모를 예상해 보고, 넘을 것 같으면 **구현 전에** 개발자에게 알리고 분할 계획을 제안한다.
- 문서만 바꾸는 PR은 줄 수 제한에서 제외할 수 있다. 이 경우 PR 본문에 적는다.

### PR stack

- 의미 있는 단위로 나눈다. 예: domain·port → service → adapter(web, persistence) → 테스트 보강
- 각 PR은 단독으로 빌드와 테스트가 통과해야 한다.
- 브랜치: `{타입}/#{이슈번호}-{이름}-{순번}`. 첫 PR은 `develop`, 다음 PR부터는 바로 앞 브랜치를 대상으로 한다.
- PR 제목 끝에 순서를 붙인다. 예: `feat : 배송지 API (#40) [1/2]`
- 머지는 아래에서부터 순서대로 한다. 앞 PR이 머지되면 다음 PR의 대상을 `develop`으로 바꾸고 rebase한다.

### 템플릿

```markdown
### summary
### changes
### background (or etc.)
### AI 활용 내역
- **AI 작업:**
- **개발자 작업:**
- **검증 및 리뷰:**
- **토큰 사용량:** (표)

Closes #
```

- 토큰 사용량은 세션 기록(`~/.claude/projects/<프로젝트>/<세션ID>.jsonl`)에서 assistant 메시지의 `usage`를 메시지 id 기준으로 중복 없이 합산한다.

  | 구분 | 토큰 |
  |---|---|
  | 입력 | |
  | 출력 | |
  | 캐시 쓰기 | |
  | 캐시 읽기 | |
  | **합계** | |

## CI/CD

| 워크플로우 | 실행 조건 | 동작 |
|---|---|---|
| `ci.yml` | 작업 브랜치(`feat/**`, `fix/**`, `refactor/**`, `hotfix/**`, `chore/**`, `test/**`) push, `develop`/`main` 대상 PR | 빌드·테스트 |
| `deploy-dev.yml` | `develop` push, 수동 실행 | self-hosted 러너에서 `docker-compose.dev.yml`로 dev 배포 (호스트 `8085`) |
| `deploy-prod.yml` | `main` push | 이미지 빌드·push 후 `docker-compose.prod.yml`로 EC2 배포 (Secrets로 `.env` 작성) |

- `docs/**` 브랜치는 push 시 CI가 돌지 않고, PR을 열 때 실행된다.
- `develop`에 머지되면 dev 배포가 실행된다. 새 환경변수가 필요한 변경은 머지 전에 GitHub Secrets 등록을 개발자에게 알린다.
- 워크플로우·compose 수정은 사전 승인을 받는다. 접속 정보는 GitHub Secrets로만 넣는다.
