# RXO용 RTX Remix 설치 안내 (비공식)

마인크래프트 자바 에디션 26.3 · Fabric · Windows 64비트

## 먼저 읽어 주세요

- 이 모드는 **비공식** 빌드입니다. 리타이어X 온라인(RXO)이 만들었습니다.
- NVIDIA, Mojang, Microsoft가 만들거나 승인하거나 지원하는 제품이 **아닙니다**.
- NVIDIA의 공식 "RTX Remix for Minecraft" v0.1.1은 마인크래프트 1.21.1 전용입니다.
- 이 빌드는 공개된 26.3 이식 작업(NVIDIAGameWorks/rtx-remix-minecraft 풀 리퀘스트 #79)을 바탕으로 RXO가 고친 것입니다.
- RXO가 나눠 주는 파일에는 NVIDIA 런타임이 **들어 있지 않습니다**. 모드 코드(Apache-2.0), RXO가 다시 빌드한 연결 파일 `remixbridge.dll`, 설정 파일만 들어 있습니다.
- NVIDIA 런타임(약 900 MB)은 각자 NVIDIA 공식 GitHub에서 직접 받습니다. 이 런타임에는 NVIDIA의 라이선스 조건이 적용됩니다.
- 문제가 생기면 NVIDIA가 아니라 **RXO에 알려 주세요**: RXO 저장소 Issues(https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues)

## 필요한 것

| 항목 | 조건 |
|---|---|
| 운영체제 | Windows 10 또는 11, 64비트(x64). ARM64 PC는 이 빌드에서 지원하지 않습니다. |
| 그래픽카드 | NVIDIA GeForce RTX 30 시리즈 이상, 그래픽 메모리(VRAM) 8 GB 이상 |
| 화면 해상도 | FHD(1920×1080) 권장. 4K는 선택 사항이며, 8 GB 카드에서는 무거울 수 있습니다. |
| 그래픽 드라이버 | NVIDIA 드라이버 616.92 이상 |
| 시스템 메모리(램) | 16 GB 권장 |
| 마인크래프트 | 자바 에디션 정품(Microsoft 계정), 버전 26.3 |
| Java | Java 25. 공식 마인크래프트 런처는 알맞은 Java를 알아서 씁니다. |
| Fabric Loader | 0.20.1 이상 |
| Fabric API | 26.3용, 0.165.0+26.3 이상 |
| 저장 공간 | 4 GB 이상 여유 권장 (공식 파일 약 1 GB + 복사되는 런타임 약 0.9 GB + 게임과 RXO 리소스팩) |
| 인터넷 | 파일을 받을 때와 서버에 접속할 때 |

## 받을 파일

1. **RXO 모드**: `rxo-rtx-remix-0.1.1-rxo.6-mc26.3-fabric-win64.jar`
   - 받는 곳: https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/releases/tag/v0.1.1-rxo.6
   - 같은 곳의 `SHA256SUMS.txt`로 파일이 온전한지 확인할 수 있습니다.
2. **NVIDIA 공식 파일**: `rtx-remix-renderer-0.1.1-202611060211-7d2ba9f.jar`
   - 받는 곳: https://github.com/NVIDIAGameWorks/rtx-remix-minecraft/releases/tag/v0.1.1
   - 크기: 1,035,282,184 바이트 (약 1 GB)
   - SHA-256: `13e1c2ea214b4156e91afb8d6034bf76f1a14a117cd59ec166e53c3840c5bd30`
   - 릴리스 페이지에는 파일이 여러 개 있습니다. **위 이름과 똑같은 파일 하나만** 받으세요.
   - NVIDIA 설치 프로그램(zip, `install.bat`), Materials 팩, Showcase World는 받지 않아도 됩니다. 1.21.1용입니다.
   - **이 파일은 `mods` 폴더에 넣지 마세요.** 1.21.1용이라 Fabric이 게임 시작을 거부합니다.
   - **다운로드 폴더에 그대로 두세요.** 모드가 첫 실행 때 알아서 찾습니다.
3. **Fabric 설치 프로그램**: https://fabricmc.net/use/installer/
4. **Fabric API** (26.3용 파일): 아래 공식 페이지 중 하나에서 받습니다.
   - Modrinth: https://modrinth.com/mod/fabric-api
   - CurseForge: https://www.curseforge.com/minecraft/mc-mods/fabric-api
   - 파일 이름이 `fabric-api-0.165.0+26.3.jar`처럼 끝이 `+26.3`인 것을 고르세요.

## 설치 순서

### 1단계: 준비

1. NVIDIA 앱에서 그래픽 드라이버를 616.92 이상으로 올립니다.
2. 공식 마인크래프트 런처에서 26.3을 한 번 실행했다가 끕니다. 게임 파일이 준비됩니다.

### 2단계: Fabric 설치

1. 받은 Fabric 설치 프로그램을 실행합니다. (Windows용 `.exe` 또는 `.jar`)
2. **Client** 탭을 고릅니다.
3. **Minecraft Version**에서 `26.3`을 고릅니다.
4. **Loader Version**은 `0.20.1` 또는 더 새 버전을 고릅니다. (RXO 실험실은 0.20.1로 확인했습니다.)
5. **Launch Location**은 기본값 그대로 둡니다.
6. **Create Profile**에 체크하고 **Install**을 누릅니다.
7. 마인크래프트 런처에 `fabric-loader-26.3` 같은 이름의 설치 프로필이 생깁니다.

### 3단계. 모드 넣기

1. 런처 **설치 설정 → Fabric 프로필 → 편집 → 게임 디렉터리**에서 RTX 전용 폴더를 지정하고 저장합니다. 기존 프로필을 쓴다면 구버전 RXO 모드를 먼저 빼세요.
2. 그 폴더의 `mods`에 **26.3용 Fabric API**와 **`rxo-rtx-remix-0.1.1-rxo.6-mc26.3-fabric-win64.jar`** 두 파일을 넣습니다.
3. NVIDIA 원본은 다운로드 폴더 또는 게임 폴더의 `rtx-remix-official`에 둡니다. Iris와 Sodium은 별도 프로필에서 사용하세요.

### 4단계: 메모리 설정

1. 마인크래프트 런처에서 **설치 설정(Installations)** 탭을 엽니다.
2. `fabric-loader-26.3` 프로필의 `…` 버튼 → **편집(Edit)** 을 누릅니다.
3. **추가 옵션(More Options)** 을 엽니다.
4. **JVM 인수(JVM Arguments)** 맨 앞의 `-Xmx2G`를 `-Xmx6G`로 바꿉니다. 나머지는 그대로 둡니다.
5. **저장(Save)** 을 누릅니다.

왜 6 GB인가요?

- RXO 리소스팩은 무겁습니다. 아이템 그림을 모은 아틀라스가 16384×8192 크기입니다. 이 그림 한 장만 압축을 풀면 약 512 MB입니다.
- 런처 기본값 2 GB는 NVIDIA가 1.21.1 바닐라 기준으로 권하는 값입니다. RXO에서는 모자랄 수 있습니다.
- RXO 실험실(12/11)은 6 GB로 문제없이 돌았습니다.
- 램이 32 GB 이상이어도 8 GB보다 크게 줄 필요는 없습니다. Java에 너무 많이 주면 텍스처와 NVIDIA 런타임, Windows가 쓸 메모리가 줄어듭니다.
- 램이 16 GB보다 적은 PC는 권장하지 않습니다.

### 5단계: 첫 실행 (NVIDIA 런타임 복사)

1. NVIDIA 공식 파일이 **다운로드** 폴더에 있는지 확인합니다.
2. 런처에서 `fabric-loader-26.3` 프로필을 고르고 **플레이**를 누릅니다.
3. RXO 모드가 공식 파일을 찾습니다. 찾는 곳은 아래와 같습니다.
   - 다운로드 폴더
   - 바탕화면
   - 게임 폴더 (`.minecraft`)
   - 게임 폴더 안의 `rtx-remix-official` 폴더
4. 찾으면 파일마다 SHA-256 값을 검사합니다. 그다음 손대지 않은 NVIDIA 런타임(약 900 MB, 189개 파일)을 게임 폴더의 `remix-sdk\`와 `textures\`로 복사합니다.
5. 복사는 시간이 걸립니다. 창이 늦게 뜨거나 멈춘 듯 보여도 **끄지 말고 기다리세요**. 하드디스크(HDD)면 더 오래 걸립니다.
6. 파일을 못 찾으면 "RTX Remix - RetireX 비공식 빌드" 창이 뜹니다.
   - **[예]**: 브라우저에서 NVIDIA 공식 다운로드가 시작됩니다. 다운로드가 끝나면 다음 창에서 **[다시 시도]**를 누르세요. 모드가 다시 찾아서 복사합니다.
   - **[아니요]** 또는 **[취소]**: 이번에는 RTX 없이 평소 화면으로 켜집니다. 다음에 게임을 켜면 다시 묻습니다.
   - 공식 파일과 내용이 다른 파일(덜 받았거나 다른 판)을 찾으면 경고 창이 뜹니다. 그 파일을 지우고 다시 받은 뒤 **[다시 시도]**를 누르세요.
7. 복사가 끝나면 다운로드 폴더의 공식 파일은 지워도 됩니다.
8. 나중에 RXO 모드를 새 버전으로 바꿀 때는 공식 파일이 다시 필요하지 않습니다. 단, 게임 폴더의 `remix-sdk\` 폴더를 지우면 다시 필요합니다.

다운로드 폴더 위치를 바꿔 두었다면 모드가 못 찾을 수 있습니다. 그때는 공식 파일을 게임 폴더 안 `rtx-remix-official` 폴더(창에 경로가 나옵니다)로 옮기고 **[다시 시도]**를 누르세요.

### 6단계. 첫 실행과 개인정보 설정

rxo.6은 **RTX를 시작할 때마다** 기존 설정을 포함해 아래 세 항목을 적용합니다. 첫 사용 안내창을 직접 넘길 필요가 없습니다.

| Remix 설정 | 적용값 |
| --- | --- |
| 충돌 보고 `allowCrashReporting` | `False` |
| 사용량 전송 `allowUsageTracking` | `False` |
| 첫 사용 안내 생략 `neverShowFirstUseGuide` | `True` |

설정은 `%LOCALAPPDATA%\NVIDIA\RTXRemix\user_settings` 아래에 Java 실행 파일의 폴더별로 저장됩니다. 같은 Java 설치를 공유하는 다른 Remix 프로필에도 영향을 줄 수 있습니다. 모드를 빼도 이전 값으로 자동 복구되지는 않습니다.

게임 중 **RTX Remix Graphics Settings → Permissions**에서 직접 바꾼 값은 해당 실행에 영향을 줍니다. 다음 실행 때 위 값을 다시 적용합니다. 설정을 확인할 수 없거나 `RTX_AUTOMATION_DISABLE_BLOCKING_DIALOG_BOXES=1`이면 자동 보고에 동의하지 않도록 RTX를 시작하지 않습니다. 이때는 일반 화면으로 실행됩니다.

필수 파일 설치 안내나 실제 오류 알림은 여전히 뜰 수 있습니다. 충돌 후 보고서 전송 여부를 물으면 **보내지 않기**를 선택하세요. 이 설정은 Remix의 진단 항목에만 적용됩니다.

### 7단계: RXO 서버 접속

1. **멀티플레이** → **서버 추가**를 누릅니다.
2. 서버 주소에 `cybox.kr`을 넣습니다. 포트는 기본값(25565)이라 따로 쓰지 않아도 됩니다.
3. 접속할 때 서버 리소스팩을 묻는 창이 뜨면 **예**를 누릅니다. 서버 목록의 **서버 리소스팩** 설정이 "사용 안 함"이면 "묻기"나 "사용"으로 바꿔 주세요.
4. 처음 접속하면 리소스팩을 받고 큰 아틀라스를 만드느라 잠시 멈출 수 있습니다. 기다려 주세요.
5. 서버와 클라이언트가 팩을 확인하면 카트와 지원 애니메이션을 클라이언트에서 처리합니다. 지원하지 않는 항목은 서버가 처리합니다. 주행 판정은 계속 서버가 담당합니다.
6. 채팅에 `/rtx status`를 입력하면 상태를 볼 수 있습니다. `Renderer Initialized: true`면 정상입니다.

## RXO 빌드가 자동으로 맞추는 설정

RTX 화면은 그리는 청크와 개체마다 그래픽카드 부담이 커집니다. 그래서 이 빌드는 게임을 켤 때와 서버에 접속할 때마다 아래 값을 넘지 않게 맞춥니다. 더 낮은 값을 골랐다면 그대로 둡니다.

| 마인크래프트 설정 | 상한 | 이유 |
|---|---|---|
| 렌더 거리 | 12청크 | RXO 서버가 12청크까지 보냅니다. 더 높여도 보이는 것은 같고 부담만 늡니다. |
| 시뮬레이션 거리 | 12청크 | 위와 같습니다. |
| 개체 거리 | 100% | 서버가 개체를 보내는 거리입니다. |
| 시야 범위 | 80 | 시야 범위를 넓히면 카트와 캐릭터가 작게 보입니다. 자바 '보통'(70)이 베드락판 기본 시야와 거의 같은 크기입니다. |
| 텍스처 필터링 | 이방성 필터링이면 "없음"으로 | 이방성 필터링은 텍스처 묶음(아틀라스)을 크게 키워 8 GB 카드의 그래픽 메모리를 넘깁니다. RTX 화면은 텍스처를 따로 처리하므로 보이는 차이가 거의 없습니다. |

- 바꾼 값은 `logs\latest.log`에 `RXO option limits`로 남습니다.
- 이 기능을 끄려면 4단계의 JVM 인수 끝에 `-Drxo.rtx.optionLimits=false`를 덧붙입니다. 끄면 렉과 GPU 충돌이 다시 생길 수 있습니다.
- 서버 리소스팩의 큰 텍스처 묶음에서, 모든 칸이 같은 값인 반사·금속 층은 텍스처 대신 상수로, 발광 층은 절반 크기로 올립니다. 화면 차이는 거의 없고 그래픽 메모리를 1 GB 넘게 아낍니다.

## 알려진 제한

- 이름표 뒤의 반투명 바탕판이 아직 그려지지 않습니다.
- 움직이는 아이템 텍스처가 멈춘 그림으로 보입니다.
- 처음 월드에 들어가면 셰이더를 준비하느라 잠깐 어둡거나 덜 그려져 보일 수 있습니다.
- 렌더링·청크 관련 다른 모드와 함께 쓰면 충돌할 수 있습니다.
- 그래픽 메모리 8 GB 카드에서 4K 해상도는 무겁습니다. FHD를 권장합니다.
- 게임 창이 앞에 있지 않으면 모드가 fps를 10으로 제한합니다. 끊김을 볼 때는 게임 창을 앞에 두세요.

## 문제 해결

**로그 위치** (게임 폴더 기준, 공식 런처 기본값은 `%APPDATA%\.minecraft`)

- 게임 로그: `logs\latest.log`
- NVIDIA 런타임 로그: `rtx-remix\logs\` 폴더 (`remix-dxvk.log`)

| 증상 | 할 일 |
|---|---|
| `latest.log`에 `RTX Remix SDK not found at …` 줄이 있다 | 게임 폴더에 NVIDIA 런타임(`remix-sdk\d3d9.dll`)이 없다는 뜻입니다. 공식 파일을 못 찾았거나 복사가 실패했습니다. 이때 게임은 패스 트레이싱 없이 평소 화면으로 켜집니다. 공식 파일이 다운로드 폴더에 있는지, 이름과 크기(1,035,282,184 바이트)가 맞는지 확인하고 게임을 다시 실행하세요. 그 줄 바로 위의 오류도 함께 보세요. |
| 공식 파일을 골랐는데 받아들이지 않는다 | 다운로드가 덜 됐거나 다른 버전입니다. PowerShell에서 `Get-FileHash "$env:USERPROFILE\Downloads\rtx-remix-renderer-0.1.1-202611060211-7d2ba9f.jar" -Algorithm SHA256`을 실행해 위 SHA-256 값과 같은지 보세요. 다르면 다시 받으세요. |
| 게임이 아예 켜지지 않고 Fabric이 모드 오류를 띄운다 | `mods` 폴더에 NVIDIA 공식 파일을 넣었는지 확인하고 빼세요. Fabric API가 26.3용인지, Fabric Loader가 0.20.1 이상인지 확인하세요. |
| 복사 중 실패한다 (백신) | 백신이 새 DLL·EXE 파일을 검사하느라 잠그면 복사가 실패할 수 있습니다. 검사가 끝날 때까지 기다린 뒤 게임을 다시 실행하세요. 백신이 파일을 격리했다고 알리면 개인정보를 지운 오류 줄만 RXO 저장소 Issues(https://github.com/RetireX-Online/rtx-remix-minecraft-rxo/issues)로 알려 주세요. `remix-sdk.old-…` 폴더가 생기면 잠긴 이전 런타임입니다. 모드가 다음 실행 때 지웁니다. |
| 메모리 부족 (시작 중이나 서버 접속 중 꺼짐, 로그에 `OutOfMemoryError`) | 4단계의 `-Xmx6G`가 들어갔는지 확인하세요. 브라우저 같은 다른 프로그램을 닫으세요. 램이 16 GB보다 적으면 어려울 수 있습니다. |
| 시작하다 꺼지고 `latest.log`에 `NVIDIA driver is below the minimum supported by RTX Remix; closing Minecraft`가 있다 | 드라이버가 너무 오래됐습니다. 616.92 이상으로 올리세요. |
| 첫 실행이 멈춘 것 같다 | 런타임을 복사하는 중입니다. 기다려 주세요. |
| 노트북에서 평소 마인크래프트처럼 보이거나 아주 느리다 | 내장 그래픽이 화면을 그리고 있습니다. Windows 설정 → 디스플레이 → 그래픽에서 `javaw.exe`를 추가하고 **고성능**으로 바꾼 뒤 다시 실행하세요. |
| "RTX Remix Runtime has encountered a GPU Crash" 창이 뜨고 게임이 꺼진다 | 그래픽 메모리가 모자랐을 가능성이 큽니다. 해상도를 FHD로, 텍스처 필터링을 이방성이 아닌 값으로 두세요(이 빌드가 자동으로 맞춥니다). NVIDIA 오버레이, OBS, 하드웨어 가속을 쓰는 브라우저처럼 그래픽 메모리를 쓰는 프로그램을 닫으세요. 창이 보고서를 보낼지 물으면 **보내지 않기**를 고르세요. |
| 많이 끊긴다 | 해상도를 FHD로 두세요. RTX Remix Graphics Settings에서 낮은 품질 단계나 DLSS 성능 쪽 단계를 고르세요. 그래픽 메모리를 쓰는 다른 프로그램을 닫으세요. |

[동작 확인 및 오류 신고](TESTING.ko.md)를 참고하세요. 전체 로그나 메모리 덤프는 올리지 마세요.

## 지우기

게임을 종료하고 전용 프로필의 `mods`에서 RXO JAR만 빼세요. 저장한 월드와 다른 모드, 공유 Remix 설정은 그대로 두세요.

## 라이선스와 출처

- **모드 코드**: Apache License 2.0. 원본은 NVIDIA의 RTX Remix for Minecraft(https://github.com/NVIDIAGameWorks/rtx-remix-minecraft)입니다. 26.3 이식은 공개 풀 리퀘스트 #79를 바탕으로 했습니다. NVIDIA의 저작권 표시와 `NOTICE` 파일, RXO가 바꾼 내용 목록이 모드 파일 안에 들어 있습니다.
- **RXO 수정 소스**: https://github.com/RetireX-Online/rtx-remix-minecraft-rxo
- **NVIDIA RTX Remix 런타임** (`remix-sdk\`의 파일들과 `textures\overcast_thunderstorm_bc6u.dds`): NVIDIA 자체 라이선스 조건이 적용됩니다. RXO는 이 파일을 나눠 주지 않습니다. 각자 NVIDIA 공식 다운로드에서 직접 받고, 모드는 그것을 손대지 않고 복사만 합니다. 이용 조건은 NVIDIA 공식 파일과 NVIDIA 저장소의 안내를 따르세요.
- 이 모드는 NVIDIA, Mojang, Microsoft와 관계없는 비공식 빌드입니다.
- NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT. Minecraft는 Mojang Synergies AB의 상표입니다.
- NVIDIA, GeForce, RTX는 미국과 기타 국가에서 NVIDIA Corporation의 상표 또는 등록 상표입니다.
