# RXO RTX rxo.7 작동 확인

[설치 안내](INSTALL.ko.md) · [다운로드](https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/releases/tag/v0.1.1-rxo.7)

rxo.7에서는 시리우스로 순간 부스터와 일반 부스터를 각각 사용해 보세요. 오른쪽에 검은 세로선이 생기는지, 중앙 바람 고리와 양쪽 후방광선이 유지되는지 살펴보세요. 같은 트랙에서 같은 수의 카트와 주행하며 끊김을 비교하세요. 설치한 파일이 이번 수정본인지 확인하려면 로그의 버전 끝에 `04814b6`가 있는지 보세요. 이전 파일과 이름은 같습니다.

여럿이 동시에 출발한 뒤 주변 카트와 탑승자가 한 덩어리로 움직이는지 보세요. 직선에서 나란히 달릴 때, 추월과 급정지, 리스폰 직후를 나눠 확인하세요. 같은 밝기에서 타이어와 차체의 반사를 비교하고 페인트를 바꾼 뒤에도 다시 보세요.

기존 v2 팩에서는 로그의 `RXO v2 kart materials restored`가 보정한 재질 수를 알려 줍니다. 이미 수정한 팩이나 제작자가 거칠기를 조정한 재질은 그대로 사용하므로 이 로그가 없어도 정상일 수 있습니다. 비교할 때만 JVM 옵션 `-Drxo.disableKartSmoothing=true`를 사용하면 상대 위치 보정을 끌 수 있습니다.

1. 26.3 전용 프로필에서 시작합니다. `logs/latest.log`에서 `rxo.7`을 찾고 `RXO: diagnostics policy` 옆에 `reports and tracking off, guide hidden`이 표시되는지 확인하세요. 첫 안내창은 자동으로 생략됩니다.
2. `cybox.kr`에서 서버 리소스팩을 허용합니다. 로비가 열린 뒤 `/rtx status`에서 `Renderer Initialized: true`인지 확인합니다. 이 값은 렌더러가 켜졌다는 뜻입니다. 카트나 애니메이션 처리 경로는 별도로 결정됩니다.
3. 로비와 연습 주행에서 카트가 온전히 보이고 양쪽 뒷바퀴가 움직이는지 확인하세요. 시리우스는 부스트 때 광선의 시작 위치와 배기구 위치를 구분해서 살펴보세요.
4. 그래픽 설정에서 Permissions 두 항목이 꺼졌는지 확인합니다. 충돌을 일부러 일으킬 필요는 없습니다.

문제를 [RXO Issues](https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues)에 남길 때는 버전, GPU와 드라이버, 재현 과정, 기대한 결과와 실제 결과를 적어 주세요. 필요한 오류 줄만 복사하고 계정명, 전체 경로, 주소, 토큰을 가리세요. 전체 로그와 덤프는 올리지 마세요.
