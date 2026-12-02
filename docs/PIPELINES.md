# 파이프라인 작성법

버전별 실행 가능 타입은 [VERSIONS](VERSIONS.md), Iris 활성 조건은 [COMPATIBILITY](COMPATIBILITY.md)를 먼저 확인합니다.

## 리소스 경로

```text
assets/<namespace>/shaderlink/pipelines/<name>.json
assets/<namespace>/shaderlink/shaders/core/<name>.vsh
assets/<namespace>/shaderlink/shaders/core/<name>.fsh
assets/<namespace>/shaders/include/<name>.glsl
```

예를 들어 `example:shaderlink/shaders/core/item.vsh`는 `assets/example/shaderlink/shaders/core/item.vsh`를 가리킵니다. namespace 뒤에 있는 `shaderlink/`는 실제 폴더입니다.

전용 셰이더는 바닐라 ShaderManager의 검색과 충돌하지 않도록 `shaderlink/shaders/`에 둡니다. 기존 `shaders/` 경로도 읽을 수 있지만 바닐라가 함께 처리할 수 있습니다.

## 최소 JSON

```json
{
  "passes": [
    {
      "name": "color_grade",
      "type": "fullscreen",
      "vertex": "example:shaderlink/shaders/core/fullscreen.vsh",
      "fragment": "example:shaderlink/shaders/core/color_grade.fsh",
      "blend": "opaque",
      "priority": 0
    }
  ]
}
```

| 필드 | 계약 |
| --- | --- |
| name, type, vertex, fragment | 필수 |
| blend | opaque 기본값. alpha, add, multiply, screen |
| priority | 정수, 기본 0. 낮은 값 먼저 실행 |
| stage | world-stage 타입의 지원 단계만 지정 가능 |
| state | 렌더 상태. 아래 기본값 참조 |
| selectors, mode | ITEM, ENTITY(26.3), PARTICLE(26.3). 아래 대체 규칙 참조 |

알 수 없는 필드는 오류입니다. 같은 실행 대상에서 priority, pipeline ID, JSON 패스 인덱스 순으로 정렬합니다.

## 실행 대상

| 타입 | 의미 |
| --- | --- |
| fullscreen | 화면 후처리 |
| terrain | 지형 렌더 단계의 화면 처리 |
| sky, stars, clouds | 각 월드 단계의 화면 처리 |
| entity | 모델 제출 기반 geometry |
| block | 청크 geometry |
| item | baked quad 기반 아이템 geometry |
| particle | quad particle |
| gui, gui_textured | 지원되는 GUI 색상/텍스처 요소 |
| text | GUI 및 월드 글리프와 지원 변형 |
| line | [블록 선택 윤곽선](LINES.md) |
| map | [지도 바탕과 장식](MAPS.md) |

terrain은 블록 정점을 수정하는 타입이 아닙니다. 기본 stage는 `after_opaque_terrain`이며 `after_translucent_terrain`도 선택 가능합니다. sky/stars/clouds도 해당 단계의 화면을 입력으로 처리합니다.

GUI 전용 화면 효과와 모든 종류의 엔티티 부속 렌더가 자동 포함되지는 않습니다. 대상 타입 이름보다 실제 지원 경로를 기준으로 사용합니다.

## 렌더 상태

```json
{
  "depth_test": "greater_equal",
  "depth_write": false,
  "cull": false,
  "color_write": "rgba"
}
```

이 객체를 pass의 `state`에 넣습니다.

- Geometry 기본값: 위 객체와 동일합니다. 1.21.11에서는 depth_test를 `less_equal`로 명시합니다.
- Screen-space 기본값: depth_test=always, depth_write=false, cull=false.
- World-stage 기본 color_write는 rgb, fullscreen은 rgba입니다.
- color_write: none, rgb, rgba.
- depth_test: always, less, less_equal, equal, not_equal, greater_equal, greater, never. [버전별 제한](VERSIONS.md)이 있습니다.
- block_layers: block 전용. solid, cutout, translucent 중 선택하며 생략 시 모두 포함합니다. 빈 배열은 오류입니다.

## ITEM 선택과 대체

```json
{
  "passes": [
    {
      "name": "waypoint",
      "type": "item",
      "vertex": "example:shaderlink/shaders/core/item.vsh",
      "fragment": "example:shaderlink/shaders/core/item.fsh",
      "mode": "replace",
      "selectors": [
        {"type": "texture_marker", "rgb": [0, 0, 0], "alpha": [17, 20]},
        {"type": "position_y_below", "value": -1000.0}
      ],
      "state": {"depth_test": "less_equal"}
    }
  ]
}
```

예제 depth는 1.21.11 기준이며, 26.2에는 greater_equal을 사용합니다. 마커 값은 실제 리소스팩에 맞춰 지정합니다.

selectors 배열은 기존처럼 OR 조건입니다. 객체로 `all`(AND), `any`(OR)를 사용하면 조건을 묶고 중첩할 수 있습니다. 생략하면 필터가 없으며, 명시적인 빈 배열과 빈 그룹은 오류입니다. 중첩은 최대 16단계입니다.

```json
"selectors": {
  "any": [
    {"all": [
      {"type": "texture_marker", "rgb": [0, 0, 0], "alpha": [17, 20]},
      {"type": "vertex_color", "red": [189, 255], "blue": [0]}
    ]},
    {"type": "position_y_below", "value": -1000.0}
  ]
}
```

위 조건은 `(마커 일치 AND 색상 일치) OR Y < -1000`입니다. 그룹은 같은 quad를 대상으로 평가합니다. 서로 다른 quad가 각각 만족한 조건을 합쳐 AND로 처리하지 않습니다. 단일 조건 객체도 사용할 수 있습니다.

- vertex_color: 조명 계산 전 아이템의 정점 Color/tint를 검사합니다. red/green/blue의 `[값]`은 정확히 일치, `[최솟값, 최댓값]`은 양끝을 포함하는 범위입니다. 생략한 채널은 제한하지 않으며 최소 한 채널은 필요합니다. 범위는 0~255 정수이며 alpha는 검사하지 않습니다.
- `vertex_color`는 염색 컴포넌트 유무를 검사하는 `dyed_color`가 아닙니다. 염색 외의 tint도 포함하고, tint가 없는 일반 아이템의 흰색도 조건에 따라 일치합니다. 26.2는 quad 정점 중 하나의 Color가 모든 채널 조건을 만족하면 일치하고, 1.21.11은 해당 quad의 tint layer 색상을 사용합니다. GLSL에서 나중에 변경한 색이나 화면 최종 색은 검사하지 않습니다.

- texture_marker: 각 quad의 네 UV 꼭짓점에 대응하는 스프라이트 픽셀을 검사합니다. 이미지의 애니메이션 프레임 배치에도 같은 위치를 검사합니다. RGB와 alpha 범위는 0~255 기준입니다. 텍스처 전체 검색이나 고정 좌상단 검사 기능이 아닙니다. 결과는 선택자·quad 기준으로 캐시하고 리로드 시 지웁니다.
- position_y_below: pose 변환 후 정점 중 하나라도 지정 Y보다 작으면 일치합니다. 월드 절대 높이나 아이템 ID 필터가 아닙니다.
- position_y_above: pose 변환 후 정점 중 하나라도 지정 Y보다 크면 일치합니다. 좌표계와 주의점은 position_y_below와 같습니다.

mode 기본값은 overlay입니다. 원본을 유지하고 커스텀 패스를 추가합니다. replace는 선택된 원본을 생략하고 커스텀 렌더를 사용합니다.

| 버전 | 실제 선택/대체 단위 |
| --- | --- |
| 26.2 | quad별 선택. 일치하는 replace 패스가 원본 생략을 요청 |
| 1.21.11 | ItemSubmit의 quad 중 하나가 일치하면 해당 제출 전체 선택 |

1.21.11은 선택자가 있는 패스를 사전 처리하여 원본을 제거합니다. 선택자 없는 replace는 26.2와 같은 대체 동작을 하지 않습니다. 버전 공통 팩은 replace에 선택자를 명시하고, 한 제출에 일반 모델과 특수 모델이 섞인 경우를 검증합니다.

26.3의 직접 제출 경로(셰이더팩 OFF이면서 world item 배치를 쓰지 않을 때, Vulkan 포함)는 한 아이템 제출의 커스텀 쿼드를 모았다가 원본 쿼드 뒤에 RenderType별로 한 번에 씁니다. 쿼드마다 RenderType을 바꾸면 draw가 쿼드 수만큼 늘어나기 때문입니다. 따라서 한 아이템 안에서 커스텀 쿼드는 원본보다 나중에 그려지며, 반투명 replace에서는 아이템 내부의 그리기 순서가 원본과 다를 수 있습니다.

GLSL의 discard는 이미 제출된 원본 draw를 취소하지 않습니다. overlay에서 중복을 없애려면 원본 선택·대체가 필요합니다. 반대로 replace 이후 discard한 픽셀은 원본으로 복원되지 않습니다.

원본을 대체한 아이템은 Iris 셰이더팩의 재질 효과를 자동으로 물려받지 않습니다. 일반 아이템의 원본 경로를 보존하려면 선택자가 그 아이템과 일치하지 않아야 하며, 다른 무필터 overlay 패스도 확인해야 합니다. glint/outline까지 동일하게 대체하는 보장은 없습니다.

## GLSL, Uniform과 텍스처

sampler와 uniform block은 셰이더 선언 및 moj_import 전처리 결과에서 분석합니다. JSON에 uniform_blocks를 별도로 작성하지 않습니다.

ShaderLink는 각 변형을 컴파일할 때 쓰는 매크로로 `#if`/`#ifdef`/`#ifndef`/`#elif`/`#else`를 평가하고, 확실히 비활성인 분기의 선언을 바인딩 검사와 파이프라인 레이아웃에서 제외합니다. 셰이더팩 활성 시의 OpenGL 재생 경로는 매크로 없이 평가합니다.

| 버전 | 변형 매크로 |
| --- | --- |
| 26.3 | BLOCK 멀티드로우의 `MULTIDRAW_TERRAIN`, TEXT의 `IS_GUI`, `IS_GRAYSCALE`, `IS_SEE_THROUGH` |
| 26.2 | TEXT의 `IS_GUI`, `IS_GRAYSCALE`, `IS_BACKGROUND`, `IS_SEE_THROUGH` |
| 1.21.11 | 1인칭 ITEM의 `IS_FIRST_PERSON_ITEM` |
| 26.1 계열 | 없음 |

표에 없는 타입과 변형은 매크로 없이 컴파일합니다.

- 26.3에서 기기에 따라 Minecraft가 추가하는 `RENDERPEARL_*`과 `VULKAN`, 그리고 모든 버전에서 `GL_`과 `__`로 시작하는 이름은 값을 알 수 없는 것으로 보고 양쪽 분기를 모두 남깁니다.
- 함수형 매크로, 실수 비교처럼 평가하지 못하는 조건도 양쪽 분기를 남깁니다.
- 선언 문법 오류(예: sampler 배열)는 분기와 관계없이 로드 오류입니다.

```glsl
#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>
```

월드 시간·날씨, 플레이어 상태, 카메라 시점 등을 제공하며 정확한 필드는 배포 모드의 include 파일을 기준으로 합니다. 기존 Minecraft include는 대상 버전과 정점 형식에 맞춰 사용합니다. 선언한 모든 sampler가 해당 원본 렌더에 존재하는 것은 아닙니다.

geometry의 Sampler0은 원본 텍스처입니다. screen-space의 Sampler0은 입력 color입니다. [ATLAS](ATLAS.md)에 좌표 규칙이 있습니다.

화면 처리의 DepthSampler는 해당 단계의 depth 입력입니다. depth가 없는 대상에서 요구하면 실행이 비활성화될 수 있습니다. 26.2 기본 depth는 far/clear=0이고 가까울수록 큽니다.

```glsl
#moj_import <shaderlink:depth.glsl>

float depth = shaderlink_depth(texCoord);
bool geometry = shaderlink_has_geometry(depth);
vec3 position = shaderlink_view_position(texCoord, depth);
float distance = shaderlink_view_distance(texCoord, depth);
```

## 26.3 셰이더 규약

26.3은 셰이더를 Vulkan 1.2용 SPIR-V로 컴파일합니다. 26.2 이전 문법으로 작성한 셰이더는 그대로는 컴파일되지 않으므로 ShaderLink가 컴파일 직전에 다음을 자동으로 맞춥니다. 원본 파일은 바뀌지 않습니다.

- 전역 `in`/`out` 선언에 `layout(location = N)`을 붙입니다. 정점 입력은 정점 형식의 원소 순서를 따르고, 정점 셰이더의 `out`과 프래그먼트 셰이더의 `in`은 이름이 같으면 같은 location을 받습니다. 프래그먼트 출력은 선언 순서대로 0부터 받습니다.
- 작성자가 명시한 location은 그대로 두고, 그 번호는 다른 선언에 배정하지 않습니다.
- `#version` 330 등 410 미만이면 `#extension GL_ARB_separate_shader_objects : require`를 추가합니다.
- `gl_VertexID`, `gl_InstanceID`를 `gl_VertexIndex`, `gl_InstanceIndex`로 바꿉니다.
- `sampler`는 Vulkan GLSL의 타입 예약어입니다. 식별자로 쓰인 `sampler`는 `shaderlink_sampler`로 바꿉니다. 뒤에 이름이 오는 타입 선언(`uniform sampler s;`)은 그대로 둡니다.
- 줄 번호는 유지되므로 컴파일 오류의 위치는 원본 기준입니다.

자동 변환이 다루지 않는 경우:

- 여러 줄에 걸친 `in`/`out` 선언과 인터페이스 블록(`out Block { ... } name;`)에는 location을 직접 적어야 합니다.
- `uniform` 블록 멤버 순서는 버전마다 다릅니다. 바닐라 블록은 복사하지 말고 `#moj_import <minecraft:dynamictransforms.glsl>`처럼 가져옵니다. 26.3에서 `DynamicTransforms`와 `Globals`의 순서가 바뀌었습니다.
- 26.3 코어 셰이더의 OIT와 GLINT 분기는 해당 매크로가 정의되지 않으므로 바인딩 검사에서 제외됩니다. 다만 바닐라 코어 셰이더 파일을 패스 셰이더로 그대로 지정하는 방식은 검증되지 않았습니다.

`#moj_import`와 함께 `#include <namespace:path>`도 같은 규칙으로 전개합니다. 26.3 바닐라 포함 파일은 서로를 `#include`로 가져옵니다.

같은 파일은 한 번만 전개하고 이후의 포함은 주석으로 바꿉니다. 처음 포함이 `#if`/`#ifdef`/`#ifndef` 블록 안에 있었다면 그 전개가 컴파일 시 비활성일 수 있으므로, 이후의 포함마다 다시 전개하고 `SHADERLINK_INCLUDE_<번호>` 가드로 감쌉니다. 실제로 활성인 첫 전개만 남습니다. 조건 밖에서 한 번 전개된 뒤의 포함은 그대로 주석으로 바꿉니다. 이 이름의 매크로를 팩에서 정의하지 않습니다.

### BLOCK

26.3은 `ModelViewMat`과 `TextureSize`를 `ChunkSection`에서 `TerrainUniform`으로 옮겼습니다. 또한 청크를 멀티드로우로 그릴 때는 청크 위치를 유니폼이 아닌 인스턴스 정점 속성으로 넘깁니다. ShaderLink는 BLOCK 패스를 일반 변형과 `MULTIDRAW_TERRAIN` 변형으로 컴파일하므로, 바닐라 `terrain.vsh`와 같은 구조로 작성합니다.

```glsl
#moj_import <minecraft:terrainglobals.glsl>
#ifndef MULTIDRAW_TERRAIN
#moj_import <minecraft:chunksection.glsl>
#endif

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
#ifdef MULTIDRAW_TERRAIN
in ivec3 ChunkPosition;
in float ChunkVisibility;
#endif
```

`ChunkPosition`과 `ChunkVisibility`는 정점 형식 뒤에 이어지므로 location 4, 5를 받습니다. 예제의 `block.vsh`가 이 구조입니다.

### TEXT

26.3은 텍스트 배경을 텍스트 RenderType의 효과 글리프로 그립니다. 배경도 일반 텍스트 변형으로 처리되며 `IS_BACKGROUND`는 정의되지 않습니다. 배경 정점에는 UV가 있으므로 `Sampler0`을 샘플링하면 배경색이 나옵니다. 이름표도 텍스트 렌더러를 거치므로 TEXT 패스가 적용됩니다.

### PARTICLE

26.3의 PARTICLE 패스는 `selectors`와 `mode`를 받습니다. 선택자는 파티클 정점 색을 검사하는 `vertex_color`와 `all`/`any` 그룹만 쓸 수 있고, alpha는 검사하지 않습니다. 선택자가 있으면 일치하는 파티클만 그리고, 없으면 모든 파티클을 그립니다.

`mode: "replace"`는 일치하는 파티클을 Minecraft의 파티클 그리기에서 뺍니다. 셰이더팩이 켜져 있으면 Iris가 파티클을 자체 프로그램으로 그리므로 바닐라 코어 셰이더를 덮어써도 적용되지 않습니다. 마커처럼 원본을 숨겨야 하는 파티클은 replace로 지정합니다.

```json
"mode": "replace",
"selectors": [{"type": "vertex_color", "red": [254]}]
```

26.2에서 PARTICLE에 선택자나 mode를 쓰면 로드 오류입니다.

### ENTITY

26.3의 ENTITY 패스는 `selectors`와 `mode`를 받습니다. 모델은 정점이 만들어지기 전에 제출되므로 선택자는 모델 단위로 판정합니다.

- `position_y_below`, `position_y_above`: pose를 적용한 모델 원점의 y를 비교합니다. ITEM처럼 정점마다 보지 않습니다. 원점에서 멀리 떨어진 부분은 판정에 들어가지 않습니다.
- `vertex_color`: 모델을 제출할 때의 색(tint)을 검사합니다. 텍스처 색이 아닙니다.
- `all`/`any` 그룹을 쓸 수 있고, `texture_marker`는 로드 오류입니다.

선택자가 있으면 일치하는 모델에만 패스를 적용합니다. `mode: "replace"`는 일치하는 모델을 Minecraft에 제출하지 않습니다. 셰이더팩이 켜져 있으면 합성 뒤 재생으로 그리며, 셰이더팩의 그림자 패스에서는 원본을 그대로 둡니다. replace가 아닌 패스는 지금처럼 원본 뒤에 추가로 그립니다.

item display 엔티티에 올린 플레이어 머리처럼 엔티티 렌더러 안에서 제출되는 특수 모델도 같은 경로를 거칩니다.

```json
"mode": "replace",
"selectors": {"any": [
  {"type": "position_y_below", "value": -512.0},
  {"type": "position_y_above", "value": 512.0}
]}
```

26.2와 1.21.11에서 ENTITY에 선택자나 mode를 쓰면 로드 오류입니다.

### 반투명과 OIT

26.3은 반투명 지형과 텍스트에 순서 무관 반투명(OIT)을 도입했습니다. ShaderLink가 만든 RenderType은 OIT 파이프라인을 갖지 않으므로 일반 경로로 그려집니다. OIT로 그려지는 반투명 지형 레이어에는 BLOCK 패스가 적용되지 않을 수 있습니다. 반투명 파티클이 OIT 단계로 그려질 때도 PARTICLE 패스는 적용되지 않습니다.

`minecraft:oit.glsl`의 OIT 샘플러는 `#ifdef OIT` 안에 선언되므로 ShaderLink 패스 셰이더가 이 파일을 포함해도 바인딩 검사에서 제외됩니다. ShaderLink가 만든 RenderType은 OIT 단계로 그려지지 않으므로 OIT 분기는 실행되지 않습니다.

## 리로드와 외부 모드

F3+T에서 JSON 읽기, include/바인딩 분석, GPU 컴파일 후 성공한 pipeline만 교체합니다. 실패 시 이전 정상 pipeline을 유지할 수 있으므로 로그를 함께 확인합니다.

외부 모드는 `shaderlink` 진입점에서 `ShaderRuntimeInitializer`를 구현하여 pipeline과 uniform provider를 등록합니다. 리소스팩과 코드 등록은 공통 정의 모델을 사용합니다.
