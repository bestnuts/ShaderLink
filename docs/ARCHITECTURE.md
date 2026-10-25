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
| `fabric` / Gradle `:fabric-26.3` | 26.3 진입점, 렌더 훅, Minecraft GPU(renderpearl) 연동, OpenGL 재생 |
| `fabric-26.2` | 26.2 진입점, blaze3d 세대 공용 소스의 원본 |
| `fabric-1.21.11` | 레거시 렌더 제출·리로드·매핑 차이 |
| `fabric-26.1` | 26.1 계열의 화면 처리와 월드 단계 연동 |
| `example` | 개발 실행 환경과 예제 리소스 |

26.3에서 GPU 계층이 `com.mojang.renderpearl`로 이동하고 셰이더가 SPIR-V로 컴파일되면서 소스 트리가 두 세대로 나뉘었습니다. 1.21.11과 26.1 모듈은 sourceSets로 `fabric-26.2`의 소스를 공유하고 제외 목록으로 버전 전용 클래스를 분리합니다. 26.3은 `fabric`에 별도 트리를 둡니다. 완전히 독립된 어댑터 구조가 아니므로 공용 파일 추가·변경 시 각 버전의 컴파일 포함 범위를 확인하고, 두 세대에 모두 해당하는 수정은 양쪽 트리에 적용해야 합니다.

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
- Iris 활성: 26.2와 26.3의 entity, world item, LINE은 지원되는 데이터를 캡처해 합성 이후 재생합니다. fullscreen은 별도 화면 처리 경로를 사용합니다.

`PostCompositeGeometryRenderer`는 geometry 메모리 수명, ITEM 배치, depth 선택과 실행 실패 격리를 관리합니다. `OpenGlGeometryReplayDevice`는 GPU 업로드와 draw, 상태 복원을 담당합니다. LINE은 복제된 끝점과 별도 삼각형 인덱스를 사용합니다.

## 유지보수 시 주의점

- RenderType 전환은 이전 BufferBuilder를 종료할 수 있습니다. 전환 전에 얻은 consumer를 이후에도 유효하다고 가정하지 않습니다.
- 지연 재생에는 해당 제출의 pose, projection, texture, uniform 수명이 보존되어야 합니다.
- 원본을 없앤 뒤 커스텀 렌더가 실패하면 대상이 사라질 수 있습니다. 타입별 fallback을 검증해야 합니다.
- 원본 Iris 렌더를 대체한 모델에는 원본 셰이더팩의 재질·반사 효과가 자동 승계되지 않습니다.
- 바인딩은 `PreparedShaderProgram.bindings(env)`로 컴파일 경로의 매크로 환경을 넘겨 조회합니다. 인자 없는 `bindings()`는 모든 분기의 선언이며 식별용으로만 씁니다. 변형이나 define을 추가하면 양쪽 트리의 `MinecraftShaderEnvironments`가 실제 컴파일 매크로와 같은지 확인합니다.
- 현재 Iris depth 취득에는 reflection이 있으며, 1.21.11에는 Iris bypass 연동이 있습니다. “Iris 내부 구현에 전혀 의존하지 않는다”는 보장은 성립하지 않습니다.
- OpenGL 재생 경로가 존재하므로 Vulkan 대응은 백엔드 이름 교체만으로 끝나지 않습니다. 26.3에서 OpenGL이 아닌 백엔드면 `RenderPassExecutionPolicy`와 `AdaptiveFullscreenPassDevice`가 OpenGL 직접 경로를 끕니다. 새 OpenGL 직접 호출을 추가할 때는 같은 조건을 거치게 합니다. Vulkan 실행은 검증되지 않았습니다.

## 26.3 렌더링 계층

- 컴파일된 파이프라인은 Minecraft의 `PipelineCache`가 보관하고, 셰이더 관리자가 리로드마다 교체합니다. ShaderLink 파이프라인은 자체 레지스트리(`ShaderLinkCompiledPipelines`)에 두고 `RenderSystem.getCompiledPipelineNullable`에서 먼저 응답하므로 수명이 ShaderLink 리로드를 따릅니다.
- 셰이더는 Vulkan 1.2용 SPIR-V로 컴파일됩니다. 팩 셰이더는 컴파일 직전에 `SpirvShaderAdapter`가 입출력 location, 확장 선언, 내장 변수 이름을 맞춥니다. Iris 재생 경로는 OpenGL에 직접 컴파일하므로 이 변환을 쓰지 않습니다.
- BLOCK 패스는 청크 드로우 목록을 직접 읽지 않고 Minecraft의 `renderLayers`에 파이프라인을 넘깁니다. 청크 드로우 전략(분리, 간접, 멀티드로우)을 Minecraft가 고르므로 BLOCK 파이프라인은 일반 변형과 `MULTIDRAW_TERRAIN` 변형 두 가지로 컴파일됩니다.
- 다른 RenderType을 복제한 ShaderLink RenderType은 원본의 OIT 파이프라인 세트를 복사하지 않습니다. 복사하면 OIT 단계에서 ShaderLink 셰이더 대신 원본 셰이더가 쓰입니다.
