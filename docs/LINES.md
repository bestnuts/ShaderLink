# LINE 파이프라인

현재 훅은 블록 선택 outline 제출의 shape를 처리합니다. Minecraft의 모든 선 렌더나 블록 파괴 균열 텍스처를 포괄하는 타입은 아닙니다.

## 계약

정점 입력은 Position, Color, Normal, LineWidth입니다. 기본 LINE 셰이더는 선의 방향과 화면 크기를 이용해 두께를 만듭니다. sampler 없이 DynamicTransforms, Projection, Fog, Globals 및 등록된 사용자 uniform block을 사용할 수 있습니다.

패스가 없으면 원본 outline을 유지합니다. 패스가 있으면 ShaderLink outline으로 대체합니다. 깊이 설정은 1.21.11에서는 less_equal, 26.2에서는 일반적으로 greater_equal을 사용합니다.

## 26.2 Iris 활성

shape의 정점, 색상, 선 두께와 변환을 캡처하고 셰이더팩 합성 이후 기존 geometry replay 엔진으로 재생합니다. LINE 정점 복제와 전용 삼각형 인덱스를 사용합니다.

캡처 성공 시 원본을 생략합니다. 캡처가 불가능하거나 캡처 중 오류가 나면 원본을 제출합니다. 캡처 이후 실제 draw에서 실패한 프레임까지 원본을 복구하는 보장은 없습니다.

## 검증 수준

구현 후 26.2 빌드와 정책·인덱스 회귀 테스트가 통과했습니다. 실제 셰이더팩의 가림, 두께, 투영, 리로드는 인게임 확인 대기입니다.

셰이더팩 ON/OFF, 블록 뒤 가림, 창 크기 변경, F3+T, 기본 outline 중복 여부를 확인합니다. 이 재생 구현은 26.2 대상이며 1.21.11의 LINE Iris 호환을 검증한 결과가 아닙니다.
