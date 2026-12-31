<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Minecraft Java Edition을 위한 최신 베드락 모델 엔진 -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · **한국어** · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(Blockbench에서 본 모습 / Minecraft에서 본 모습)</sub>

# ✨ 소개

**BetterModel**은 Minecraft Java Edition 서버용 엔진입니다. 서버 실행 중에 [Blockbench](https://www.blockbench.net/) 모델을 렌더링하고 애니메이션을 재생합니다.

- `item-display` 패킷을 사용합니다.
- `cubes`, `meshes`, `null objects`, `locators` 등 **Blockbench의 주요 요소**를 구현했습니다.
- **모델 애니메이션**, `Molang` 표현식, **IK**(역운동학) 리깅을 지원합니다.
- **플레이어 스킨 모델**과 **커스텀 갑옷**을 지원합니다.
- **코어 셰이더에 전혀 의존하지 않고** **리소스 팩을 자동으로 생성합니다**.
- **엔티티 동기화**를 지원합니다.
- **확장 가능한 API**로 다른 프로젝트와 연동할 수 있습니다.

<details>
<summary>게임 내 스크린샷</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 주요 기능과 개발 방향
BetterModel은 동시 접속자가 많은 Paper 기반 서버에서도 고품질 애니메이션을 안정적으로 재생하는 것을 목표로 합니다.

- **안정성 우선**: 새 기능은 신중하게 추가합니다. 유지 보수가 어렵거나 쓰임새가 제한적인 기능은 피하고 API의 안정성과 안전한 서버 운영에 집중합니다.
- **성능 최적화**: 실행 중 연산량과 메모리 사용량, 네트워크 부하를 최소화하는 것이 목표입니다. 비동기 처리를 활용하고 패킷 처리를 최적화해 서버 부하가 높을 때도 효율적으로 동작합니다.
- **대규모 서버 지원**: 동시 접속자가 많은 서버 운영과 MMORPG 콘텐츠 제작에 필요한 기능을 제공합니다.
  - **플레이어별 애니메이션**: 각 플레이어의 시점에 맞춰 애니메이션을 개별적으로 제어할 수 있습니다.
  - **플레이어 모델 애니메이션**: 플레이어 모델의 12개 부위를 움직여 정교한 애니메이션을 구현할 수 있습니다.

## 📚 위키
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ 빌드 정보

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### 빌드
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`: 모든 JAR 파일을 빌드합니다.\
`./gradlew shadowJar`: 플러그인 JAR 파일을 빌드합니다.\
`./gradlew javadocJar`: Javadoc JAR 파일을 빌드합니다.\
`./gradlew runServer`: 테스트 플러그인을 적용한 Paper 테스트 서버를 실행합니다.

#### 라이브러리
- [Kotlin stdlib](https://github.com/JetBrains/kotlin): 현대적인 함수형 프로그래밍
- [semver4j](https://github.com/semver4j/semver4j): 시맨틱 버전 파싱
- [Ordel](https://github.com/toxicity188/ordel): 명령어 처리
- [Lexel](https://github.com/toxicity188/lexel): 메시지 현지화
- [adventure](https://github.com/PaperMC/adventure): 텍스트 컴포넌트
- [caffeine](https://github.com/ben-manes/caffeine): 동시 접근을 지원하는 맵 기반 캐시
- [PlayerModel](https://github.com/toxicity188/player-model): 플레이어 스킨, 망토, 장비
- [java-mesh](https://github.com/toxicity188/java-mesh): 메시 렌더링
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats): Molang 표현식 컴파일 및 평가
- [libby](https://github.com/AlessioDP/libby): 런타임 라이브러리 다운로드

#### 테스트한 Bukkit 서버 플랫폼
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### 테스트한 모드 서버 플랫폼
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> 의존성 설정, 사용 예제와 API 동작은 [개발자 문서](../api/README.md)에서 확인하세요.

## 💬 커뮤니티
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 후원
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
