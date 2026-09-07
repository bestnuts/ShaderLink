# 텍스처와 UV

Geometry의 Sampler0은 원본 렌더 타입의 텍스처입니다. 블록·아이템처럼 atlas일 수도 있고, 엔티티의 개별 텍스처나 지도의 동적 텍스처일 수도 있습니다. Screen-space의 Sampler0은 화면 color이므로 구분해야 합니다.

정점 입력 UV0과 이를 전달한 varying은 원본 정규화 좌표를 사용합니다. texCoord0이라는 varying 이름 자체를 런타임이 생성하지는 않으며 vsh/fsh에서 맞춰 선언합니다.

## 전체 텍스처 접근

```glsl
#moj_import <shaderlink:atlas.glsl>

ivec2 texel = shaderlink_atlas_texel(Sampler0, texCoord0);
vec4 current = shaderlink_atlas_fetch(Sampler0, texel);
vec4 neighbor = shaderlink_atlas_fetch_offset(Sampler0, texCoord0, ivec2(1, 0));
vec4 arbitrary = shaderlink_atlas_fetch(Sampler0, ivec2(32, 16));
```

textureSize는 현재 바인딩된 텍스처 전체 크기입니다. 헬퍼는 mip level 0에서 texelFetch하고 전체 텍스처 경계로 clamp합니다. 개별 sprite 경계로 제한하지 않으므로 atlas의 다른 영역도 접근 가능합니다.

Atlas의 (0, 0)은 현재 sprite의 좌상단이 아닙니다. 다른 영역을 읽을 수 있다는 것과 그 영역의 위치가 리로드마다 고정된다는 것은 다릅니다. 리소스팩 구성과 atlas 재배치에 따른 좌표 변화를 고려합니다.

## 마커 검사

```glsl
bool marked = shaderlink_atlas_marker(
    Sampler0,
    ivec2(0, 0),
    vec4(1.0, 0.0, 1.0, 1.0),
    0.01
);
```

위 코드는 전체 텍스처 좌상단을 검사합니다. 원하는 마커 좌표는 셰이더 작성자가 계산합니다. tolerance는 샘플 색상의 오차 허용 범위이며 텍스처 포맷과 색 공간에 따라 확인해야 합니다.

별도 MarkerSampler나 자동 sprite 좌상단 uniform은 제공하지 않습니다. gl_VertexID 기반 꼭짓점 추론은 실제 버텍스·인덱스 배치가 맞을 때만 성립합니다.

JSON의 ITEM texture_marker는 CPU에서 원본 제출을 선택하기 위한 기능입니다. GLSL에서 임의 픽셀을 읽는 기능과 검사 범위가 다릅니다. [선택자 계약](PIPELINES.md#item-선택과-대체)을 확인합니다.
