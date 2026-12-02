# 호환성과 검증

타입 등록, 훅 실행, 정상 화면 출력은 서로 다른 검증 단계입니다. observed/executed 로그나 빌드 성공만으로 셰이더팩 호환을 판정하지 않습니다.

## 26.2 / 26.3 실행 정책

| 대상 | 외부 셰이더팩 OFF | 외부 셰이더팩 ON |
| --- | --- | --- |
| fullscreen | 화면 패스 | 독립 합성 후 패스 |
| entity 모델 | 모델 추가 제출. 26.3 replace는 선택된 원본 생략 | geometry 캡처·재생. 26.3 replace는 선택된 원본 생략(그림자 패스 제외) |
| item | 직접 제출 또는 최적화 배치 | GUI 직접 경로, world item 재생 |
| line | outline 대체 | 캡처·재생 구현, 시각 검증 대기 |
| map | 지도 geometry 대체 | 커스텀 생략, 원본 유지 |
| particle | 파티클 그룹에 레이어 추가 | 26.3: 캡처·재생. 26.2: 커스텀 생략 |
| block | 지원 훅에 연결 | 커스텀 생략 |
| terrain, sky, stars, clouds | 월드 단계 화면 처리 | 커스텀 생략 |
| gui, gui_textured, text | 지원 UI/글리프 경로 | 지원 경로 유지 |

Sodium이 청크 경로를 교체하면 바닐라 청크 훅 기반 BLOCK 캡처가 없을 수 있습니다. 모든 geometry를 지원한다고 해석하지 않습니다. entity 부속 요소와 foil도 모델 재생에 자동 포함되지 않습니다.

이 표를 1.21.11이나 26.1에 그대로 적용하지 않습니다. [VERSIONS](VERSIONS.md), [MAP](MAPS.md), [LINE](LINES.md)을 함께 참고합니다.

## 26.3 Vulkan 백엔드

26.3은 그래픽 API 옵션(`options.txt`의 `preferredGraphicsBackend`, 시작 인자 `--graphicsBackend`)으로 Vulkan을 고를 수 있습니다. 기본값은 OpenGL을 먼저 시도하고 실패하면 Vulkan을 씁니다. Vulkan은 지원 대상이지만 아직 인게임에서 확인하지 않았습니다. 현재는 OpenGL을 직접 호출하는 경로를 끄는 안전장치가 있습니다.

- 백엔드는 `DeviceInfo.backendName()`으로 판정하고, OpenGL이 아니면 시작 후 처음 그릴 때 한 번 로그를 남깁니다.
- world item 최적화 배치(Sodium 또는 Iris 설치 시)와 합성 후 재생, post-composite fullscreen을 쓰지 않습니다. world item은 직접 제출합니다.
- 나머지 경로는 Minecraft GPU API(renderpearl)로 그리므로 백엔드와 무관하게 구현되어 있지만, Vulkan에서 실행해 확인하지 않았습니다. 화면 좌표의 Y 방향, 텍스처 원점, 깊이 규약이 OpenGL과 같게 보이는지도 확인 대기입니다.
- Iris 1.11.7은 Vulkan에서 셰이더팩을 지원하지 않습니다. Sodium 0.9.2는 Vulkan을 지원합니다.

Vulkan 확인 절차:

```powershell
.\gradlew.bat "-Pshaderlink.graphics=vulkan" :example:runClient
.\gradlew.bat "-Pshaderlink.graphics=vulkan" "-Pshaderlink.compat=sodium" :example:runClient
```

1. 로그에서 `ShaderLink is running on the Vulkan graphics backend` 한 줄과 GPU 검증 오류 유무를 봅니다.
2. 아래 "재현 가능한 확인 절차"의 3~7을 같은 순서로 수행합니다. 같은 장면을 OpenGL로도 찍어 비교합니다.
3. fullscreen 패스와 `gl_Position`을 직접 계산하는 셰이더에서 상하 반전이 없는지, geometry 패스의 가림이 OpenGL과 같은지 봅니다.
4. Sodium 프로필에서 replace 아이템이 직접 제출로 보이는지 확인합니다. OpenGL에서는 같은 아이템이 배치 경로를 탑니다.
5. iris 프로필은 `options.txt`의 `preferredGraphicsBackend`를 `"vulkan"`으로 바꾼 뒤 셰이더팩 화면이 비활성인지와 크래시가 없는지만 봅니다.

## 유지보수 경계

26.3에서 합성 후 재생(entity, item, line, particle)은 Minecraft가 후처리 효과를 적용하기 전에 그립니다. `end_of_frame` 같은 후처리가 메인 타겟에서 재생 결과를 읽을 수 있습니다.

셰이더팩 합성 뒤 재생한 모델은 원래 셰이더팩의 재질·반사·그림자 처리를 자동 승계하지 않습니다. 일반 아이템을 보존하려면 ITEM 선택자를 좁혀야 합니다.

현재 Iris 연동에는 공개 상태 조회뿐 아니라 depth 취득용 reflection과 1.21.11 bypass가 존재합니다. Iris 내부 구조 변경은 재검증 대상입니다. Vulkan에서는 Iris 셰이더팩을 쓸 수 없으므로 이 연동은 OpenGL에서만 동작합니다.

Iris 1.11.7(26.3)에서는 reflection 대상 9곳(`IrisApi` 상태 조회, `Iris.getPipelineManager().getPipelineNullable()`, `renderTargets`, `depthSourceFb`, `getDepthTexture()`, `GlFramebuffer.getId()`)이 모두 같은 이름과 타입으로 남아 있고, `depthSourceFb`가 메인 깊이를 붙이는 경로도 그대로임을 바이트코드로 확인했습니다. 캡처 깊이는 26.2와 달리 reversed입니다. Iris 1.11.7이 역방향 깊이를 되돌리지 않고 셰이더팩 내부의 깊이 읽기만 뒤집기 때문이며, 인게임에서 깊이 버퍼를 읽어 확인했습니다.

Iris 1.11.7은 `TEXT_GRAYSCALE_POLYGON_OFFSET`에 셰이더팩 프로그램을 매핑하지 않습니다. 이 파이프라인은 TTF 글꼴처럼 grayscale 글리프를 표지판 같은 표면 위에 그릴 때 쓰이며, 바닐라에는 TTF 글꼴이 없으므로 TTF 글꼴을 넣은 리소스팩에서만 나타납니다. 매핑이 없으면 Iris가 `Missing program minecraft:pipeline/text_grayscale_polygon_offset in override list`를 기록하고 바닐라 프로그램으로 그립니다. 26.3의 `IrisPipelineFixes`는 클라이언트 시작 시 매핑이 없을 때만 `TEXT_GRAYSCALE`의 매핑을 복사합니다. reflection 대상은 `IrisPipelines`의 private static 필드 `coreShaderMap`(존재 확인용)과 public static 메서드 `copyPipeline(RenderPipeline, RenderPipeline)`이며, 바이트코드로 이름과 시그니처를 확인했습니다. 실패하면 경고만 남기고 Iris 동작을 바꾸지 않습니다. Iris가 이 매핑을 직접 추가하면 이 보정은 아무것도 하지 않습니다.

## 재현 가능한 확인 절차

26.3 예제 실행 프로필 (Iris 1.11.7, Sodium 0.9.2):

```powershell
.\gradlew.bat :example:runClient
.\gradlew.bat "-Pshaderlink.compat=sodium" :example:runClient
.\gradlew.bat "-Pshaderlink.compat=iris" :example:runClient
```

Iris 프로필은 Sodium도 포함합니다. 셰이더팩 OFF와 ON은 각각 확인합니다. 다른 버전은 해당 배포 JAR와 일치하는 Fabric API로 별도 실행합니다.

1. Minecraft, 모드 JAR/커밋, Iris/Sodium, 셰이더팩, 리팩과 팩 우선순위를 기록합니다.
2. 시작 → 팩 로딩 → 월드 진입 → 대상 렌더를 확인합니다.
3. ITEM은 GUI, ground, fixed, 양손 1인칭, 3인칭을 구분합니다.
4. MAP/LINE은 원본 중복, 가림, 화면 이동과 두께를 확인합니다.
5. F3+T와 창 크기 변경, 셰이더팩 전환을 확인합니다.
6. 의도적인 JSON/GLSL 오류 후 이전 정상 pipeline 유지 여부를 확인합니다.
7. 로그의 준비/컴파일/실행 실패와 GPU 오류를 화면 결과와 함께 판정합니다.

리팩 로딩 성공은 모든 pass 실행 성공을 뜻하지 않습니다. skipped는 정책상 생략일 수 있고, 이전 버전 유지 로그는 새로운 셰이더가 반영되지 않았다는 뜻일 수 있습니다.

## 성능 비교

같은 월드·시점·해상도·렌더 거리·모델 수·셰이더팩 설정을 유지합니다. 워밍업 후 프레임 시간 중앙값과 상위 지연, CPU/GPU 소요, draw 수를 비교합니다. 모델이 없는 장면과 200개 이상 element를 가진 모델 장면을 분리합니다. 평균 FPS만으로 버퍼 업로드와 반복 캡처 비용을 판단하지 않습니다.

## 과거 기록

이전 문서에는 26.2 Vanilla/Sodium/Iris OFF 프로필 통과와 BSL 10.1.3 환경의 제한된 재생 통과가 기록되어 있습니다. BSL 위 피해량 비례 smoke는 사용자 시각 확인이 있었고 geometry 훅 실행 기록도 있었습니다.

그 결과는 현재 ITEM 선택자·LINE 변경본이나 모든 버전에 대한 재검증 결과가 아닙니다. 최근 수정의 검증 수준은 [STATUS](STATUS.md)에 따로 기록합니다.
