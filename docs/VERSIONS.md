# 버전별 지원과 빌드

아래 표는 코드에 등록된 기능 범위입니다. 빌드 성공이나 타입 등록을 모든 렌더러 조합의 인게임 통과로 해석하지 않습니다.

| Minecraft | 실행 Java | 등록된 타입 |
| --- | --- | --- |
| 1.21.11 | 21 이상 | fullscreen, block, entity, item, line, map |
| 26.1 / 26.1.1 / 26.1.2 | 25 이상 | fullscreen, terrain, sky, stars, clouds |
| 26.2 | 25 이상 | fullscreen, terrain, sky, stars, clouds, entity, block, item, particle, gui, gui_textured, text, line, map |
| 26.3 | 25 이상 | 26.2와 같음 |

26.1 계열에는 ITEM/MAP 등 geometry 실행기가 없습니다. 26.2와 26.3에서도 Iris 활성 시 일부 타입은 실행을 생략합니다. [호환성 표](COMPATIBILITY.md)를 함께 확인합니다.

## 빌드

개발 JDK는 25입니다. 1.21.11 및 api/common은 Java 21 대상으로 컴파일됩니다.

```powershell
.\gradlew.bat :fabric-1.21.11:build
.\gradlew.bat :fabric-26.1:build -Pminecraft26Version=26.1.2
.\gradlew.bat :fabric-26.2:build
.\gradlew.bat :fabric-26.3:build
.\gradlew.bat buildSupportedVersions
```

26.1의 속성은 `26.1`, `26.1.1`, `26.1.2` 중 하나입니다. 생략하면 26.1.2입니다. 전체 빌드는 모든 대상 JAR를 생성합니다.

| 대상 | 결과물 디렉터리 | 소스 트리 |
| --- | --- | --- |
| 1.21.11 | `fabric-1.21.11/build/libs/` | `fabric-26.2` 공유 + 버전 전용 |
| 26.1 계열 | `fabric-26.1/build/libs/` | `fabric-26.2` 공유 + 버전 전용 |
| 26.2 | `fabric-26.2/build/libs/` | `fabric-26.2` |
| 26.3 | `fabric/build/libs/` | `fabric` |

배포 파일 이름은 `shaderlink-<모드 버전>+mc<Minecraft 버전>.jar`입니다. `-sources.jar`는 실행용이 아닙니다. 대상 Minecraft와 일치하는 JAR 및 Fabric API를 사용합니다.

## Depth 이식

26.2와 26.3의 메인 타겟은 reversed depth입니다. 가까운 값이 크고 far/clear는 0입니다. 1.21.11의 일반적인 depth 설정은 `less_equal`입니다.

공용 geometry 기본값은 `greater_equal`이므로 1.21.11 팩은 `state.depth_test`를 명시해야 합니다. 1.21.11 백엔드는 현재 `not_equal`, `greater_equal`, `never`를 거부합니다. JSON에서 인식 가능한 값과 버전별 GPU 지원은 다릅니다.

GLSL include, 정점 형식과 uniform도 버전에 맞춰 확인합니다. 동일한 JSON과 셰이더를 모든 버전에 무수정 배포할 수 있다고 가정하지 않습니다.

## 26.3 변경 요약

26.3은 렌더링 계층이 바뀐 세대 교체입니다. 팩 작성자에게 영향을 주는 내용은 [PIPELINES](PIPELINES.md#263-셰이더-규약)에 정리했습니다.

| 항목 | 26.2 | 26.3 |
| --- | --- | --- |
| GPU 계층 | `com.mojang.blaze3d` | `com.mojang.renderpearl` |
| 셰이더 컴파일 | OpenGL GLSL | Vulkan 1.2용 SPIR-V (GL 백엔드는 다시 변환) |
| 바닐라 포함 지시어 | `#moj_import` | `#include` |
| `DynamicTransforms` 멤버 순서 | ModelViewMat, ColorModulator, ModelOffset, TextureMat | ModelViewMat, TextureMat, ColorModulator, ModelOffset |
| 지형 유니폼 | `ChunkSection`에 ModelViewMat, TextureSize 포함 | `TerrainUniform`으로 분리 |
| 청크 드로우 | 한 가지 | 분리, 간접, 멀티드로우 |
| 반투명 | 정렬 | 지형·텍스트에 OIT 추가 |
| 이름표 | 전용 렌더러 | 텍스트 렌더러로 통합 |
| 텍스트 배경 | 전용 파이프라인 | 텍스트 RenderType의 효과 글리프 |
| Iris / Sodium | 1.11.2 / 0.9.1 | 1.11.7 / 0.9.2 |

26.3에서 제공하지 않는 기능:

- BLOCK 깊이 프리패스. Iris 깊이 캡처에 실패했을 때만 쓰이던 대체 경로이며, Iris가 요구하는 Sodium이 바닐라 청크 경로를 대체하므로 실제 구성에서 채울 데이터가 없었습니다. 캡처 실패 시에는 메인 타겟 깊이를 씁니다.
