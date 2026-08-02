# ShaderLink Pipeline

## Iris active shader pack

Fullscreen passes execute after the shader pack's final composite through ShaderLink's independent OpenGL device. Entity model vertices and world item quads are captured during submission, preserved in one ordered frame queue, and replayed immediately before fullscreen passes. GUI, textured GUI, text, and GUI item passes remain active. World-stage, block, particle, and non-model entity passes are skipped until their replay implementations are added...

## 목적

기존 렌더러가 완성한 결과 위에서 독립적인 셰이더 패스를 실행하는 구조...

## 리소스 구조

```text
assets/<namespace>/shaderlink/pipelines/<name>.json
assets/<namespace>/shaderlink/shaders/core/<name>.vsh
assets/<namespace>/shaderlink/shaders/core/<name>.fsh
assets/<namespace>/shaders/include/<name>.glsl
```

ShaderLink 전용 vertex/fragment shader는 `shaderlink/shaders/`에 둔다. 이 경로는 바닐라 `ShaderManager`의 `shaders/` 검색 범위와 분리된다. 기존 Core Shader를 재사용하거나 바닐라 호환 리소스팩을 구성할 때는 `assets/<namespace>/shaders/` 경로도 계속 사용할 수 있다.

## Pipeline JSON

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

ITEM passes may replace only models whose baked texture contains one of the declared markers. Selectors use OR matching and scan each sprite once per resource reload.

```json
{
  "name": "waypoint",
  "type": "item",
  "vertex": "example:shaderlink/shaders/core/item.vsh",
  "fragment": "example:shaderlink/shaders/core/item.fsh",
  "mode": "replace",
  "selectors": [
    {"type": "texture_marker", "rgb": [0, 0, 0], "alpha": [17, 20]},
    {"type": "position_y_below", "value": -1000.0}
  ]
}
```

ITEM `mode` is `overlay` by default. `replace` removes the original quad only when one of the selectors matches.

렌더 상태는 pass의 `state`에서 선택적으로 지정하며 생략한 값은 타입별 기본값 사용...

```json
{
  "name": "block_overlay",
  "type": "block",
  "vertex": "example:shaderlink/shaders/core/block.vsh",
  "fragment": "example:shaderlink/shaders/core/block_overlay.fsh",
  "blend": "alpha",
  "state": {
    "depth_test": "greater_equal",
    "depth_write": false,
    "cull": false,
    "color_write": "rgba",
    "block_layers": ["solid", "cutout", "translucent"]
  }
}
```

`depth_test`는 `always`, `less`, `less_equal`, `equal`, `not_equal`, `greater_equal`, `greater`, `never` 지원...

`color_write`는 `none`, `rgb`, `rgba` 지원. `block_layers`는 `block` 타입 전용이며 비어 있을 수 없음...

Geometry 기본값은 `greater_equal`, `depth_write=false`, `cull=false`, `rgba`. Block은 모든 레이어 선택...

World-stage 기본값은 alpha 보존을 위한 `rgb`, fullscreen 기본값은 `rgba`...

현재 depth 상태 변경은 depth attachment를 직접 사용하는 geometry 타입에만 허용...

`terrain`은 `stage`를 생략하면 `after_opaque_terrain`을 사용하며 `after_translucent_terrain`도 선택 가능...

```json
{
  "name": "terrain_grade",
  "type": "terrain",
  "stage": "after_translucent_terrain",
  "vertex": "example:shaderlink/shaders/core/fullscreen.vsh",
  "fragment": "example:shaderlink/shaders/core/terrain_grade.fsh"
}
```

GLSL의 sampler와 uniform block은 선언과 `#moj_import` 결과에서 자동 탐색...

`Sampler0`는 직전 pass의 color, `DepthSampler`는 현재 렌더 단계가 시작된 원본 target의 depth를 제공...

`Sampler0`는 linear, `DepthSampler`는 nearest clamp-to-edge sampler 사용. depth가 없는 target에서 `DepthSampler`를 선언하면 해당 실행 단계 비활성화...

Minecraft 26.2는 reversed depth를 사용하므로 clear/far 값은 `0`, 가까운 geometry일수록 큰 값...

```glsl
#moj_import <shaderlink:depth.glsl>

float depth = shaderlink_depth(texCoord);
bool geometry = shaderlink_has_geometry(depth);
vec3 viewPosition = shaderlink_view_position(texCoord, depth);
float distance = shaderlink_view_distance(texCoord, depth);
```

## 렌더 요소

| 실행 성격 | 타입 | 현재 상태 |
|---|---|---|
| 후처리 | `fullscreen` | 지원 |
| 월드 단계 | `terrain` | 불투명 지형 직후 screen-space pass 지원 |
| 월드 단계 | `sky`, `stars` | 바닐라 sky와 stars 직후 screen-space pass 지원 |
| 월드 단계 | `clouds` | 구름까지 포함된 월드 끝 screen-space pass 지원 |
| 지오메트리 | `entity` | 원본 모델 SubmitNode 재제출 prototype 지원 |
| 지오메트리 | `block` | 바닐라 opaque, cutout, translucent 청크 buffer 재사용 prototype 지원 |
| 지오메트리 | `item` | 모든 item context의 baked quad 재제출 prototype 지원 |
| 지오메트리 | `particle` | quad particle render state 재제출 prototype 지원 |
| UI | `gui` | `core/gui` POSITION_COLOR quad 재제출 prototype 지원 |
| UI | `gui_textured` | POSITION_TEX_COLOR texture quad 재제출 prototype 지원 |
| UI | `text` | GUI/world glyph, grayscale, background, see-through 변형 재제출 prototype 지원 |

알려진 타입은 JSON에서 해석하지만 실행기가 등록되지 않은 타입은 리소스 준비 단계에서 거부...

`entity` pass는 원본 모델, pose, texture binding, UV를 유지하고 ShaderLink RenderPipeline으로 모델 노드를 추가 제출...

`item` pass는 표시 위치와 관계없이 모든 item geometry에 적용하며 원본 baked quad의 pose, projection, atlas texture, atlas UV, tint, light를 유지하고 vertex stream을 ShaderLink RenderPipeline으로 함께 제출...

GUI, 1인칭 손, 3인칭 장착, 머리 장착, ground, fixed 등의 차이는 별도 ShaderLink 타입으로 분리하지 않고 Minecraft가 제공하는 `ProjMat`, pose, output target을 따름...

Item의 원본 glint와 outline은 재작성하지 않고 바닐라 pass에 유지...

`particle` pass는 모든 single-quad particle에 적용하며 원본 layer의 projection, atlas texture, atlas UV, color, light를 유지하고 추출된 particle render state를 ShaderLink RenderPipeline으로 추가 제출...

불투명·반투명, block atlas·item atlas·particle atlas 차이는 별도 ShaderLink 타입으로 분리하지 않고 Minecraft가 선택한 particle layer와 output target을 따름...

`gui` pass는 Minecraft `core/gui`와 동일한 POSITION_COLOR 요소에 적용하며 projection, color, scissor, blur 전후 stratum을 유지...

`gui_textured` pass는 Minecraft `GUI_TEXTURED` 요소에 적용하며 원본 `Sampler0`, projection, color, scissor, blur 전후 stratum을 유지...

동일한 vertex format을 사용하더라도 vignette, crosshair, fire/block screen effect, nausea overlay 등 전용 의미를 가진 pipeline은 대상에서 제외...

GUI pass는 정렬된 원본 요소 직후에 추가되어 item atlas, text, background 사이의 draw 순서를 유지...

`text` pass는 하나의 shader source에서 `IS_GUI`, `IS_GRAYSCALE`, `IS_SEE_THROUGH`, `IS_BACKGROUND` define 조합으로 원본 text pipeline 변형을 자동 생성...

GUI glyph atlas, world glyph atlas와 lightmap은 변형별 원본 binding을 유지하며 polygon offset은 원본 layering transform을 그대로 복제...

`block` pass는 바닐라 `ChunkSectionsToRender.renderGroup()`이 준비한 draw 목록을 원본 opaque 또는 translucent 청크 그룹과 같은 render pass 안에서 이어서 제출...

반투명 청크는 원본 translucent 그룹과 같은 시점에 바닐라와 동일한 draw 역순을 유지하며 해당 output target에 제출...

geometry 추가 pass는 기존 depth test를 따르되 depth를 다시 기록하지 않아 이후 렌더 순서에 영향을 주지 않음...

`entity`, `block`, `item`, `particle` geometry pass에서도 등록된 custom uniform block을 사용 가능...

```glsl
#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>
```

Geometry uniform은 프레임 시작 시 한 번 업로드하고 같은 프레임의 entity, block, screen-space pass가 공유...

등록되지 않은 custom uniform block은 GPU 실행까지 미루지 않고 geometry pipeline 준비 단계에서 거부...

Entity의 원본 `DynamicTransforms`, `Projection`, `Fog`, `Globals`, `Lighting`과 block의 `ChunkSection` 계약은 그대로 유지...

Iris 또는 Sodium이 바닐라 청크 준비 경로를 교체해 캡처가 없으면 block geometry pass를 실행하지 않음...

`terrain`은 지형 vertex를 재생하는 geometry pass가 아니라 `AFTER_OPAQUE_TERRAIN`에서 현재 color target을 처리하는 stage pass...

`sky`, `stars`, `clouds`도 해당 geometry를 재생하지 않고 지정된 시점의 color target을 처리하는 stage pass...

월드 단계 screen-space pass는 기존 RGBA를 먼저 복사하고 RGB만 기록해 이후 월드 합성에 필요한 alpha를 보존...

향후 geometry pass의 `Sampler0`, `texCoord0`은 Core Shader와 같은 원본 텍스처 및 atlas UV 계약을 사용하며 자세한 내용은 `ATLAS.md` 참고...

## 실행기 계약

`RenderPassExecutorRegistry`가 타입별 Strategy를 보관하고 `RenderPassScheduler`가 해당 타입의 패스만 안정적인 순서로 예약...

풀스크린 실행기를 다른 렌더 타입에 잘못 연결할 수 없도록 전용 생성 경로 사용...

## 로딩 흐름

```text
JSON 또는 외부 모드 등록
    -> Pipeline Definition
    -> 지원 타입 검증
    -> GLSL import 및 binding 분석
    -> GPU 컴파일
    -> 타입별 스케줄링
    -> Executor 실행
```

각 pipeline은 JSON 로딩, shader 준비, GPU 컴파일을 별도 staging한 뒤 성공한 항목만 교체...

실패한 pipeline은 이전 정상 definition, prepared source, compiled program을 유지하며 처음 추가된 실패 항목만 건너뜀...

실패 로그는 pipeline ID와 loading, preparation, compilation 단계의 원인 및 pass 정보를 포함...

## 기본 Uniform

```glsl
#moj_import <minecraft:globals.glsl>
#moj_import <shaderlink:world.glsl>
#moj_import <shaderlink:player.glsl>
#moj_import <shaderlink:camera.glsl>
```

월드 시간과 날씨, 플레이어 상태와 정밀 위치, 1인칭 및 3인칭 앞뒤 시점 정보 제공...

## 외부 모드 사용

`shaderlink` 진입점에서 `ShaderRuntimeInitializer`를 구현해 Pipeline과 Uniform Provider 등록...

리소스팩 JSON과 Java 등록은 같은 Definition 모델과 검증 규칙 사용...

## 다음 확장

depth texture 입력 정책 확정 -> sky 및 cloud 단계 연결 -> geometry 캡처와 재생 계약 설계...
