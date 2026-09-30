# AGENTS.md

ShaderLink는 리소스팩의 GLSL/JSON으로 렌더 패스를 정의하는 Fabric **클라이언트** 모드입니다.
작업 전 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)와 [docs/STATUS.md](docs/STATUS.md)를 먼저 읽습니다.

## 문서 우선순위

문서가 이미 계약을 정의하고 있으므로 코드를 읽기 전에 해당 문서를 확인합니다.

| 질문 | 문서 |
| --- | --- |
| 모듈 경계, 로딩·렌더 흐름, 유지보수 함정 | `docs/ARCHITECTURE.md` |
| JSON 스키마, 렌더 상태 기본값, ITEM 선택자, uniform/include | `docs/PIPELINES.md` |
| 어느 버전에서 어떤 타입이 등록되는가, 빌드 명령 | `docs/VERSIONS.md` |
| Iris/Sodium 활성 시 타입별 실행 정책, 인게임 검증 절차 | `docs/COMPATIBILITY.md` |
| 무엇이 실제로 검증되었고 다음 과제가 무엇인가 | `docs/STATUS.md` |
| Sampler0/아틀라스 UV, MAP, LINE 세부 | `docs/ATLAS.md`, `docs/MAPS.md`, `docs/LINES.md` |

## 모듈 구조

- `api` — 공개 계약(Pipeline, RenderPass, RenderState, ShaderResource, Uniform). Minecraft/OpenGL 타입을 노출하지 않습니다.
- `common` — JSON 검증, `moj_import` 전처리, GLSL 바인딩 분석, 준비·컴파일 조율, pipeline 단위 리로드 격리. 여기도 Minecraft에 의존하지 않으므로 순수 JUnit으로 테스트합니다.
- `fabric` (Gradle 이름은 `:fabric-26.2`) — 26.2 진입점이자 **공용 Fabric 소스의 원본**. 렌더 훅, Mixin, GPU 연동, OpenGL 재생.
- `fabric-26.1`, `fabric-1.21.11` — 별도 어댑터가 아니라 `../fabric/src/main/java`를 sourceSet으로 공유하고 exclude 목록으로 버전 전용 클래스를 걸러냅니다.
- `example` — 개발 실행 환경 + 예제 리소스팩.

### 공용 소스 변경 시 반드시 확인할 것

`fabric/src/main/java` 아래 파일을 **추가하거나 이름을 바꾸면** `fabric-26.1/build.gradle.kts`와
`fabric-1.21.11/build.gradle.kts`의 `java.exclude(...)` 목록에 걸리는지 확인해야 합니다.
목록은 `render/Item*.java` 같은 와일드카드를 사용하므로, 새 파일 이름이 우연히 패턴에 걸려
26.2에서만 컴파일되거나 반대로 구버전에 끌려 들어가 컴파일이 깨질 수 있습니다.
공용 파일을 건드린 변경은 세 버전 모듈을 모두 컴파일해 확인합니다.

## 빌드와 검증

개발 JDK는 25입니다. `api`/`common`/`fabric-1.21.11`은 Java 21 릴리스로 컴파일됩니다.

```powershell
.\gradlew.bat test
.\gradlew.bat :fabric-1.21.11:compileJava :fabric-26.1:compileJava :fabric-26.2:compileJava
.\gradlew.bat :fabric-26.2:build
.\gradlew.bat :fabric-26.1:build -Pminecraft26Version=26.1.2
.\gradlew.bat buildSupportedVersions
```

`-Pminecraft26Version`은 `26.1`, `26.1.1`, `26.1.2` 중 하나이며 생략 시 `26.1.2`입니다.
26.2 산출물은 `fabric/build/libs/`에 생성됩니다(모듈 디렉터리 이름이 Gradle 프로젝트 이름과 다릅니다).

인게임 확인은 예제 클라이언트로 합니다. `iris` 프로필에는 Sodium이 포함됩니다.

```powershell
.\gradlew.bat :example:runClient
.\gradlew.bat "-Pshaderlink.compat=sodium" :example:runClient
.\gradlew.bat "-Pshaderlink.compat=iris" :example:runClient
```

## 작업 규칙

- **검증 수준을 구분해서 보고합니다.** 빌드 성공 ≠ 테스트 통과 ≠ 인게임 확인.
  `docs/STATUS.md`의 용어(구현됨 / 자동 검증 / 인게임 확인 / 확인 대기)를 그대로 사용하고,
  사람이 화면으로 확인하지 않은 항목을 완료로 옮기지 않습니다.
- 렌더 동작을 바꾸면 `docs/STATUS.md`의 해당 행과, 계약이 바뀌었으면 `docs/PIPELINES.md`·
  `docs/COMPATIBILITY.md`를 같이 갱신합니다.
- 커밋 메시지는 아래 커밋 규칙을 따릅니다.
- 기능 추가와 구조 변경은 실제 사용·검증 근거를 바탕으로 합니다. Vulkan, NeoForge,
  미지원 geometry 확장은 현재 범위 밖입니다.
- 문서는 한국어로 작성하며, 보장할 수 없는 호환성을 단정하지 않습니다.

## 커밋 규칙

- 형식은 `<type>: <제목>`이며 한국어로 씁니다. type은 `feat`, `fix`, `refactor`, `docs`, `test`, `build`, `chore` 중에서 고릅니다.
- 제목은 무엇을 하는지 평서형 `~한다.`로 끝맺습니다. 예: `feat: AGENTS.md에 커밋 규칙을 정의한다.`
- 제목은 한 줄로 짧게 쓰고, 이유나 맥락이 필요하면 한 줄을 비운 뒤 본문에 적습니다. 본문도 `~한다` 평서형으로 씁니다.
- 특수문자는 ASCII 범위 안에서만 씁니다. 화살표, 가운뎃점, 말줄임표, 전각 기호, 이모지를 넣지 않습니다.
- 작성자를 드러내는 정보를 넣지 않습니다. `Co-Authored-By`, `Signed-off-by` 같은 트레일러, AI 도구나 모델 이름, 생성 도구 링크를 붙이지 않습니다.
- 디버깅용 로그와 임시 코드는 제거한 뒤 커밋합니다.
- 한 커밋에는 한 가지 목적만 담습니다. 관련 없는 변경이 작업 트리에 섞여 있으면 필요한 부분만 스테이징합니다.

## 렌더 코드 함정 (상세는 ARCHITECTURE.md)

- RenderType 전환은 이전 `BufferBuilder`를 종료시킵니다. 전환 전에 얻은 consumer를 이후에도 유효하다고 가정하지 않습니다.
- 지연 재생(post-composite replay)에는 그 제출의 pose, projection, texture, uniform 수명이 보존돼야 합니다.
- 원본을 `replace`로 없앤 뒤 커스텀 렌더가 실패하면 대상이 화면에서 사라집니다. 타입별 fallback을 확인합니다.
- depth 규약이 버전마다 다릅니다. 26.2는 reversed depth(가까울수록 큼, clear=0, geometry 기본 `greater_equal`),
  1.21.11은 `less_equal`이며 백엔드가 `not_equal`/`greater_equal`/`never`를 거부합니다.
- Iris depth 취득에는 reflection이, 1.21.11에는 Iris bypass가 있습니다. Iris 내부 변경은 재검증 대상입니다.
