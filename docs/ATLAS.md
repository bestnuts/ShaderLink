# Atlas Texture Contract

## 목적

Minecraft Core Shader와 같은 정규화 UV 및 전체 텍스처 크기 계약 유지...

## 기본 계약

향후 `entity`, `block`, `item`, `particle` geometry pass는 원본 텍스처를 `Sampler0`, 원본 정규화 UV를 `texCoord0`으로 제공...

`textureSize(Sampler0, 0)`은 현재 바인딩된 텍스처 또는 아틀라스 전체 크기...

블록 아틀라스에서는 UV가 특정 스프라이트 내부로 격리되지 않으며 다른 스프라이트 영역 접근 허용...

엔티티의 개별 텍스처도 같은 계산 규칙 사용...

## 공용 Include

```glsl
#moj_import <shaderlink:atlas.glsl>

ivec2 texel = shaderlink_atlas_texel(Sampler0, texCoord0);
vec4 current = shaderlink_atlas_fetch(Sampler0, texel);
vec4 neighbor = shaderlink_atlas_fetch_offset(Sampler0, texCoord0, ivec2(1, 0));
vec4 arbitrary = shaderlink_atlas_fetch(Sampler0, ivec2(32, 16));
```

좌표 변환과 `texelFetch`는 mip level `0` 기준이며 필터링 없이 정확한 texel 접근...

좌표는 아틀라스 전체 경계에서만 제한하고 스프라이트 경계는 제한하지 않음...

## 마커 픽셀

```glsl
bool enabled = shaderlink_atlas_marker(
    Sampler0,
    ivec2(0, 0),
    vec4(1.0, 0.0, 1.0, 1.0),
    0.01
);
```

색 공간과 텍스처 포맷 차이를 고려해 정확한 `==` 대신 tolerance 기반 비교...

## 현재 범위

screen-space pass의 `Sampler0`는 framebuffer color이므로 엔티티나 블록 원본 텍스처가 아님...

`entity` geometry pass는 26.2 SubmitNode를 재제출하며 원본 `Sampler0`와 `texCoord0` 접근 지원...

현재 entity prototype은 `Sampler0`, `DynamicTransforms`, `Projection` 중심이며 사용자 uniform block과 추가 sampler는 후속 확장...

`block` geometry pass는 바닐라 `ChunkSectionsToRender`의 기존 청크 buffer를 원본 layer group render pass 안에서 재사용하며 blocks atlas를 `Sampler0`으로 제공...

block prototype은 `SOLID`, `CUTOUT`, `TRANSLUCENT` 레이어를 처리하며 반투명 draw는 바닐라와 같은 역순 정렬 사용...

블록은 전체 atlas를 공유하므로 엔티티 텍스처처럼 각 sprite의 `(0, 0)`을 전역 좌표로 바로 찾을 수 없음...

현재 texel 검사, 알려진 atlas 좌표, 별도 sprite 경계 정보가 필요한 marker 계약을 구분해서 사용...

## 다음 구현

sprite 경계 정보 계약 -> 사용자 uniform block 연결 -> renderer 호환성 검증...
