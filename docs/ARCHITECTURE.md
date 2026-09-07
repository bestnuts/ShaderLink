# 현재 아키텍처

이 문서는 초기 구상이나 장래 약속이 아니라 현재 코드의 책임과 경계를 설명합니다. 기능별 검증 수준은 [STATUS](STATUS.md), 버전별 차이는 [VERSIONS](VERSIONS.md)를 기준으로 합니다.

## 목적과 경계

ShaderLink는 리소스팩의 셰이더를 로드하고 적절한 렌더 시점에 실행하는 클라이언트 런타임입니다. 서버가 리소스팩을 배포해도 클라이언트에는 모드 설치가 필요합니다. 별도의 서버 태그 동기화 시스템은 현재 사용 계약에 포함하지 않습니다.

화면 처리와 모델 재생은 서로 다른 기능입니다. 완성된 화면만으로 원본 모델 정점을 복원할 수 없으므로 geometry 패스는 원본 제출 데이터나 버퍼를 별도로 사용합니다. 동일한 uniform 이름만 제공한다고 임의의 코어 셰이더가 그대로 호환되는 것은 아닙니다.

## 모듈

| 모듈/경로 | 책임 |
| --- | --- |
| `api` | Pipeline, RenderPass, RenderState, ShaderResource, Uniform 및 외부 초기화 계약 |
| `common` | JSON 검증, include 전처리, GLSL 바인딩 분석, 준비·컴파일 조율, 레지스트리와 리로드 격리 |
| `fabric` / Gradle `:fabric-26.2` | 26.2 진입점, 렌더 훅, Minecraft GPU 연동, OpenGL 재생 |
| `fabric-1.21.11` | 레거시 렌더 제출·리로드·매핑 차이 |
| `fabric-26.1` | 26.1 계열의 화면 처리와 월드 단계 연동 |
| `example` | 개발 실행 환경과 예제 리소스 |

버전 모듈은 sourceSets로 다른 모듈의 소스를 공유하고 제외 목록으로 버전 전용 클래스를 분리합니다. 완전히 독립된 어댑터 구조가 아니므로 공용 Fabric 파일 추가·변경 시 각 버전의 컴파일 포함 범위를 확인해야 합니다.

`api`와 `common`은 Minecraft 및 OpenGL 구현을 직접 노출하지 않습니다. 실제 GPU 컴파일은 Fabric 백엔드가 수행하며, common의 전처리·바인딩 분석은 GPU 문법 검증을 대신하지 않습니다.

## 로딩 흐름

```text
리소스팩 JSON / 외부 API 등록
→ 정의와 지원 타입 검증
→ 셰이더 읽기·moj_import 전처리·바인딩 분석
→ 버전별 GPU 컴파일
→ 성공한 pipeline 교체
→ 렌더러의 패스 목록·캐시 갱신
```

`PipelineRuntimeReloader`는 pipeline 단위로 실패를 격리합니다. 실패한 변경은 가능한 경우 이전 정상 버전을 유지합니다. 따라서 리로드 실패 후 화면이 유지되어도 새 코드가 적용됐다는 뜻은 아닙니다.

`RenderPassScheduler`는 priority 오름차순, pipeline ID, 패스 인덱스 순으로 정렬합니다. 이 순서는 같은 실행 대상 안의 순서이며 Minecraft 전체 렌더 순서를 자유롭게 재배치하는 render graph API는 아닙니다.

## 렌더 흐름

- Screen-space: 현재 color/depth를 입력으로 전체 화면 패스를 실행합니다. terrain, sky, stars, clouds도 해당 단계의 화면 처리입니다.
- Geometry: 모델, quad, shape 또는 청크 버퍼를 사용합니다. 원본 유지·대체 여부는 타입과 선택자에 따라 다릅니다.
- UI: GUI와 글리프 제출 경로에 연결하여 원본 scissor와 변환 등의 상태를 사용합니다.
- Iris 활성: 26.2의 entity, world item, LINE은 지원되는 데이터를 캡처해 합성 이후 재생합니다. fullscreen은 별도 화면 처리 경로를 사용합니다.

`PostCompositeGeometryRenderer`는 geometry 메모리 수명, ITEM 배치, depth 선택과 실행 실패 격리를 관리합니다. `OpenGlGeometryReplayDevice`는 GPU 업로드와 draw, 상태 복원을 담당합니다. LINE은 복제된 끝점과 별도 삼각형 인덱스를 사용합니다.

## 유지보수 시 주의점

- RenderType 전환은 이전 BufferBuilder를 종료할 수 있습니다. 전환 전에 얻은 consumer를 이후에도 유효하다고 가정하지 않습니다.
- 지연 재생에는 해당 제출의 pose, projection, texture, uniform 수명이 보존되어야 합니다.
- 원본을 없앤 뒤 커스텀 렌더가 실패하면 대상이 사라질 수 있습니다. 타입별 fallback을 검증해야 합니다.
- 원본 Iris 렌더를 대체한 모델에는 원본 셰이더팩의 재질·반사 효과가 자동 승계되지 않습니다.
- 현재 Iris depth 취득에는 reflection과 호환 Mixin이 있으며, 1.21.11에는 Iris bypass 연동이 있습니다. “Iris 내부 구현에 전혀 의존하지 않는다”는 보장은 성립하지 않습니다.
- OpenGL 재생 경로가 존재하므로 Vulkan 대응은 백엔드 이름 교체만으로 끝나지 않습니다. Vulkan은 현재 지원·검증 범위 밖입니다.
