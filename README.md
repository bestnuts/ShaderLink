# ShaderLink

Minecraft 리소스팩의 GLSL과 JSON으로 렌더 패스를 정의하는 Fabric 클라이언트 모드입니다. 코어 셰이더와 유사한 작성 방식을 제공하며, 일부 렌더 대상은 Iris 합성 이후 별도 재생합니다.

바닐라 코어 셰이더의 무수정 호환이나 모든 외부 셰이더팩의 동일한 표현을 보장하지 않습니다. Minecraft 버전과 셰이더팩 활성 여부에 따라 실행 가능한 타입이 다릅니다.

## 시작하기

1. [버전별 지원 범위](docs/VERSIONS.md)에서 사용할 Minecraft 버전과 기능을 확인합니다.
2. [파이프라인 작성법](docs/PIPELINES.md)에 따라 리소스팩에 JSON과 셰이더를 추가합니다.
3. 게임에서 팩을 활성화하고 F3+T로 리로드합니다.
4. [호환성 검증](docs/COMPATIBILITY.md)에 따라 로그와 화면을 함께 확인합니다.

## 문서

| 문서 | 내용 |
| --- | --- |
| [아키텍처](docs/ARCHITECTURE.md) | 현재 모듈 경계, 로딩과 렌더 흐름, 유지보수 지점 |
| [파이프라인](docs/PIPELINES.md) | JSON, 렌더 상태, ITEM 선택자, uniform |
| [텍스처와 UV](docs/ATLAS.md) | Sampler0, 아틀라스 좌표, 마커 검사 |
| [지도](docs/MAPS.md) | MAP 대상과 원본 대체 |
| [윤곽선](docs/LINES.md) | LINE 대상과 후처리 재생 |
| [버전](docs/VERSIONS.md) | 빌드 명령과 버전별 기능 |
| [호환성](docs/COMPATIBILITY.md) | Iris 제약, 테스트 절차, 과거 검증 기록 |
| [현재 상태와 다음 과제](docs/STATUS.md) | 구현과 실측을 구분한 인수인계 |

## 빌드

개발 빌드는 JDK 25를 사용합니다. 실행에 필요한 Java 버전은 배포 대상마다 다릅니다.

```powershell
.\gradlew.bat :fabric-26.3:build
.\gradlew.bat buildSupportedVersions
```

26.3 결과물은 `fabric/build/libs/`, 26.2 결과물은 `fabric-26.2/build/libs/`에 생성됩니다. `example`의 리소스팩은 작성 예제이며, 다른 Minecraft 버전으로 옮길 때 include와 depth 설정을 확인해야 합니다.
