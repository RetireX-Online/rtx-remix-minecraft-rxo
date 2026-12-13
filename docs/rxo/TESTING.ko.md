# RXO용 RTX Remix 검토자 시험 안내 (rxo.3)

이 문서는 비공개 저장소 `RetireX-Online/rtx-remix-minecraft-rxo`에 접근할 수 있는 **검토자**용입니다. 릴리스에 올린 빌드를 받아 각자 PC에서 RXO 서버(`cybox.kr`)에 접속해 보고, 결과를 Issues에 남기는 방법을 적었습니다.

설치 자체는 [INSTALL.ko.md](INSTALL.ko.md)를 따릅니다. 여기에는 시험할 때 더 볼 것만 적습니다.

## 이번 빌드(rxo.3)에서 바뀐 것

rxo.3은 rxo.2에 **시야 범위 상한 80**을 더한 빌드입니다. 자바 시야 범위를 최대(110)로 두면 카트와 캐릭터가 베드락판의 절반 크기로 보였습니다. 자바 '보통'(70)이 베드락판 기본 시야와 거의 같은 크기입니다. 효과가 없던 구름 거리 상한(32청크)은 뺐습니다. 아래는 rxo.2에서 바뀐 내용입니다.

12/13 운영자 PC(RTX 3070 8 GB, FHD 전체 화면)에서 rxo.1은 아주 많이 끊겼고, 뉴암스테르담 트랙에 들어간 지 11초 뒤 "RTX Remix Runtime has encountered a GPU Crash" 창과 함께 꺼졌습니다. 로그를 분석한 결과 그래픽 메모리(VRAM) 초과로 봅니다.

| 바뀐 것 | 내용 |
|---|---|
| 옵션 상한 | 렌더·시뮬레이션 거리 12청크, 개체 거리 100%, 시야 범위 80(rxo.3), 이방성 필터링 끔. 게임을 켤 때와 서버에 접속할 때마다 맞춥니다. 더 낮은 값은 그대로 둡니다. |
| 텍스처 묶음 절감 | 이방성 필터링이 꺼지면 아이템 아틀라스가 16384×16384에서 16384×8192로, 블록 아틀라스가 1/8로 줄어듭니다. 서버 리소스팩의 큰 아틀라스는 모든 칸이 같은 반사·금속 층을 상수로 바꾸고, 발광 층은 절반 크기로 올립니다. |
| NVIDIA 진단 기본 끔 | 첫 실행 때 NVIDIA 런타임의 충돌 보고·사용 통계 동의를 **꺼짐**으로 미리 저장합니다. 이미 본인이 고른 값은 바꾸지 않습니다. |

## 1. 받기

1. 저장소의 **Releases**에서 최신 `v0.1.1-rxo.3`를 엽니다.
   - https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/releases
2. Assets에서 두 파일을 받습니다.
   - `rxo-rtx-remix-0.1.1-rxo.3-mc26.3-fabric-win64.jar`
   - `SHA256SUMS.txt`
3. 받은 jar가 온전한지 확인합니다. PowerShell에서:

   ```powershell
   Get-FileHash "$env:USERPROFILE\Downloads\rxo-rtx-remix-0.1.1-rxo.3-mc26.3-fabric-win64.jar" -Algorithm SHA256
   ```

   나온 값이 `SHA256SUMS.txt`의 값과 같아야 합니다.
4. GitHub CLI를 쓴다면 이렇게 받아도 됩니다.

   ```powershell
   gh release download v0.1.1-rxo.3 -R RetireX-Online/rtx-remix-minecraft-rxo
   ```

5. 나머지 파일(NVIDIA 공식 파일, Fabric 설치 프로그램, Fabric API)은 [INSTALL.ko.md](INSTALL.ko.md)의 "받을 파일"대로 각 공식 사이트에서 받습니다. RXO는 NVIDIA 파일을 나눠 주지 않습니다.

## 2. 설치

[INSTALL.ko.md](INSTALL.ko.md)의 1~5단계를 그대로 따릅니다. 시험할 때는 아래를 권합니다.

- 런처 프로필의 **게임 디렉터리**를 따로 지정합니다(예: `%APPDATA%\.minecraft-rxo-rtx`). 평소 마인크래프트 설정과 섞이지 않고, 시험이 끝나면 폴더째 지울 수 있습니다.
- JVM 인수는 `-Xmx6G`로 둡니다.
- 해상도는 **FHD(1920×1080)**로 시험합니다. 4K는 FHD 결과를 먼저 남긴 뒤 선택으로 시험합니다.
- 시험 중에는 **게임 창을 앞에** 두세요. 다른 창을 보고 있으면 모드가 fps를 10으로 제한해 끊겨 보입니다.
- NVIDIA 오버레이, OBS, 하드웨어 가속을 쓰는 브라우저처럼 그래픽 메모리를 쓰는 프로그램은 닫고 시험합니다.
- 이전 빌드(rxo.1·rxo.2)를 쓰던 폴더라면 `mods`에서 그 jar를 빼고 rxo.3 jar를 넣습니다. NVIDIA 런타임은 다시 복사하지 않습니다.

## 3. 켜자마자 확인할 것

게임 폴더의 `logs\latest.log`에서 아래 줄을 찾습니다.

| 찾을 줄 | 뜻 |
|---|---|
| `RXO: NVIDIA crash reporting / usage tracking defaults: SEEDED` | 처음 켠 PC에서 진단 동의를 꺼짐으로 저장했습니다. |
| `… defaults: KEPT` | 이미 고른 값이 있어 그대로 두었습니다. 아래 5절로 값이 꺼짐인지 확인하세요. |
| `RXO option limits (start): …` | 상한을 넘던 설정을 줄였습니다. 줄인 값이 함께 찍힙니다. 이미 상한 안이면 이 줄은 없습니다. |

NVIDIA **First Use Guide** 창이 뜨면 진단 체크박스 두 개가 **꺼져 있는지** 봅니다. 켜져 있으면 끄고, 그 사실을 보고에 적어 주세요.

## 4. 시험 흐름

1. **멀티플레이**에서 `cybox.kr`에 접속하고 서버 리소스팩을 받습니다.
2. 리소스팩을 적용한 뒤 `latest.log`에 아래와 비슷한 줄이 있는지 봅니다.

   ```
   Created entity atlas textures for minecraft:textures/atlas/items.png (16384x8192, … LabPBR=true, roughness=constant …, metallic=constant …, emissive=1/2 size)
   ```

   `16384x16384`가 보이면 이방성 필터링이 아직 켜진 것입니다. 보고에 꼭 적어 주세요.
3. 로비에서 1분쯤 돌아다닙니다.
4. 카트를 타고 레이스를 합니다. **뉴암스테르담 트랙**을 꼭 한 번 끝까지 달립니다(rxo.1이 꺼진 곳).
5. 가능하면 레이스를 3판 합니다.

시험하는 동안 볼 것:

- **GPU 충돌**: "GPU Crash" 창이 뜨는지. 뜨면 보고서는 **보내지 않기**를 고릅니다.
- **그래픽 메모리**: 작업 관리자 → 성능 → GPU → **전용 GPU 메모리**의 최고값. 8 GB 카드라면 7 GB 아래가 목표입니다.
- **끊김**: 로비와 주행 중 체감. `F3` 화면 왼쪽 위의 fps 숫자를 적어 주면 더 좋습니다.
- **화면**: 카트 램프가 여전히 빛나는지(발광 층을 절반 크기로 바꿨습니다), 구름이 보이는지, 이상한 색이나 깜빡임이 있는지.

## 5. 진단 데이터가 꺼져 있는지 직접 보기

PowerShell에서:

```powershell
Select-String -Path "$env:LOCALAPPDATA\NVIDIA\RTXRemix\user_settings\*.conf" -Pattern "allow"
```

`allowCrashReporting = False`와 `allowUsageTracking = False`가 보이면 꺼져 있습니다. 다른 RTX Remix 게임을 쓰는 PC라면 파일이 여러 개일 수 있습니다.

## 6. 보고하기

저장소 **Issues**에 새 이슈를 엽니다. https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues

아래 내용을 적어 주세요.

```
빌드: rxo-rtx-remix-0.1.1-rxo.3 (SHA-256 앞 8자리: ________)
그래픽카드 / VRAM / 드라이버: ________
해상도 / 전체 화면 여부: ________
램 / -Xmx: ________
GPU Crash 창: 없음 / 있음 (언제: ________)
전용 GPU 메모리 최고값: ________
체감 fps (로비 / 주행): ________ / ________
First Use Guide 진단 체크박스: 꺼져 있음 / 켜져 있었음
아이템 아틀라스 크기(로그): ________
화면 문제: ________
```

첨부할 파일:

- `logs\latest.log`
- `rtx-remix\logs\remix-dxvk.log`
- 게임이 튕겼다면 `crash-reports\` 폴더의 보고서

주의:

- `crash\` 폴더의 `.dmp` 파일은 **올리지 마세요**. 로그인 정보가 들어 있을 수 있습니다.
- `latest.log` 앞부분의 `Setting user:` 줄에는 마인크래프트 이름이 있습니다. 비공개 저장소라도 남기고 싶지 않으면 그 줄을 지우고 올리세요.

## 7. 소스로 직접 빌드하기 (선택)

- JDK 25가 필요합니다.
- 빌드: `gradlew rxoThin -PmcVersion=26.3 -Ploader=fabric -Parch=win64`
  - 결과: `versions/26.3/fabric/build/rxo-thin/rxo-rtx-remix-<버전>-mc26.3-fabric-win64.jar`
  - NVIDIA 파일이 jar에 들어가면 빌드가 실패합니다(`verifyRxoThinWin64`).
- 시험: `gradlew :versions:26.3:fabric:test -PmcVersion=26.3 -Ploader=fabric -Parch=win64`
- 이번 변경의 시험: `RemixDiagnosticsDefaultsTest`, `RxoOptionLimitsTest`, `AtlasLayerBudgetTest`
- 바뀐 파일 전체 목록: [RXO-MODIFICATIONS.txt](../../versions/26.3/fabric/src/main/resources/RXO-MODIFICATIONS.txt)

## 8. 시험이 끝나면

- [INSTALL.ko.md](INSTALL.ko.md)의 "지우기"를 따릅니다. 시험용 게임 디렉터리를 따로 썼다면 그 폴더와 런처 프로필을 지우면 됩니다.
- 이 빌드는 비공식입니다. 문제를 NVIDIA에 보고하지 마세요.
