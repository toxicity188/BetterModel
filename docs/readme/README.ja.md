<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Minecraft Java Edition で統合版（Bedrock）のモデルを扱うモダンなエンジン -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · **日本語** · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(Blockbench での表示 / Minecraft での表示)</sub>

# ✨ 概要

**BetterModel** は、Minecraft Java Edition のサーバー上で動作するエンジンです。ゲーム中に [Blockbench](https://www.blockbench.net/) のモデルを描画し、アニメーションを再生します。

- `item-display` パケットを使ってモデルを表示します。
- `cubes`、`meshes`、`null objects`、`locators` など、**Blockbench の主要な要素**を扱えます。
- **モデルアニメーション**、`Molang` 式、**IK**（逆運動学）によるリギングに対応しています。
- **プレイヤースキンを使ったモデル**や**カスタム防具**も利用できます。
- **コアシェーダーに一切依存せず**、**リソースパックを自動生成**します。
- **エンティティと同期**できます。
- 他のプロジェクトと連携できる**拡張可能な API** を提供します。

<details>
<summary>ゲーム内のスクリーンショット</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 主な機能と開発方針
BetterModel の目標は、同時接続数の多い Paper 系サーバーでも高品質なアニメーションを安定して再生することです。

- **安定性を優先**：機能の追加は慎重に判断します。保守が難しい機能や用途が限られる機能は避け、API の安定性とサーバーの安全な運用を重視します。
- **パフォーマンスの最適化**：実行時の計算量、メモリ使用量、通信負荷をできる限り抑えます。非同期処理とパケット処理の最適化により、サーバーの負荷が高いときも効率よく動作します。
- **大規模サーバー向けの機能**：大人数が同時にプレイするサーバーの運営や、MMORPG のコンテンツ制作に必要な機能を提供します。
  - **プレイヤーごとのアニメーション**：各プレイヤーの視点に合わせて、表示するアニメーションを個別に制御できます。
  - **プレイヤーモデルのアニメーション**：プレイヤーモデルの 12 部位を使って、細かな動きまで表現できます。

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ ビルド情報

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### ビルド
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`：すべての JAR をビルドします。\
`./gradlew shadowJar`：プラグインの JAR をビルドします。\
`./gradlew javadocJar`：Javadoc の JAR をビルドします。\
`./gradlew runServer`：テスト用プラグインを入れた Paper テストサーバーを起動します。

#### 使用ライブラリ
- [Kotlin stdlib](https://github.com/JetBrains/kotlin)：モダンな関数型プログラミング
- [semver4j](https://github.com/semver4j/semver4j)：セマンティックバージョンの解析
- [cloud](https://github.com/Incendo/cloud-minecraft)：コマンド処理
- [adventure](https://github.com/PaperMC/adventure)：テキストコンポーネント
- [caffeine](https://github.com/ben-manes/caffeine)：並行アクセスに対応したマップベースのキャッシュ
- [PlayerModel](https://github.com/toxicity188/player-model)：プレイヤーのスキン、マント、装備
- [java-mesh](https://github.com/toxicity188/java-mesh)：メッシュの描画
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats)：Molang 式のコンパイルと評価
- [libby](https://github.com/AlessioDP/libby)：実行時にライブラリをダウンロード

#### 動作確認済みの Bukkit 系サーバー
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### 動作確認済みの Mod サーバー
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> API の詳しい仕様は [GitHub Wiki](https://github.com/toxicity188/BetterModel/wiki/API-example) を参照してください。

<details open>
<summary>Gradle (Kotlin)</summary>

#### リリース版
```kotlin
repositories {
    mavenCentral()
    maven("https://repo.redlance.org/public") // For transitive dependency in bettermodel-fabric
    maven("https://maven.nucleoid.xyz/") // For transitive dependency in bettermodel-fabric
}

dependencies {
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:VERSION") // bukkit(spigot, paper, etc) api
    //api("io.github.toxicity188:bettermodel-fabric:VERSION") // mod(fabric)
}
```

#### スナップショット版
```kotlin
repositories {
    maven("https://maven.pkg.github.com/toxicity188/BetterModel") {
        credentials {
            username = YOUR_GITHUB_USERNAME
            password = YOUR_GITHUB_TOKEN
        }
    }
    maven("https://repo.redlance.org/public") // For transitive dependency in bettermodel-fabric
    maven("https://maven.nucleoid.xyz/") // For transitive dependency in bettermodel-fabric
}

dependencies {
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:VERSION-SNAPSHOT") // bukkit(spigot, paper, etc) api
    //api("io.github.toxicity188:bettermodel-fabric:VERSION-SNAPSHOT") // mod(fabric)
}
```
</details>

<details>
<summary>Gradle (Groovy)</summary>

#### リリース版
```groovy
repositories {
    mavenCentral()
    maven 'https://repo.redlance.org/public' // For transitive dependency in bettermodel-fabric
    maven 'https://maven.nucleoid.xyz/' // For transitive dependency in bettermodel-fabric
}

dependencies {
    compileOnly 'io.github.toxicity188:bettermodel-bukkit-api:VERSION' // bukkit(spigot, paper, etc) api
    //api 'io.github.toxicity188:bettermodel-fabric:VERSION' // mod(fabric)
}
```

#### スナップショット版
```groovy
repositories {
    maven {
        url "https://maven.pkg.github.com/toxicity188/BetterModel"
        credentials {
            username = YOUR_GITHUB_USERNAME
            password = YOUR_GITHUB_TOKEN
        }
    }
    maven 'https://repo.redlance.org/public' // For transitive dependency in bettermodel-fabric
    maven 'https://maven.nucleoid.xyz/' // For transitive dependency in bettermodel-fabric
}

dependencies {
    compileOnly 'io.github.toxicity188:bettermodel-bukkit-api:VERSION-SNAPSHOT' // bukkit(spigot, paper, etc) api
    //api 'io.github.toxicity188:bettermodel-fabric:VERSION-SNAPSHOT' // mod(fabric)
}
```
</details>

<details>
<summary>Maven</summary>

#### リリース版
```xml
<repositories>
    <repository>
        <id>central</id>
        <url>https://repo.maven.apache.org/maven2</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>io.github.toxicity188</groupId>
        <artifactId>bettermodel-bukkit-api</artifactId>
        <version>VERSION</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

#### スナップショット版
```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/toxicity188/BetterModel</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>io.github.toxicity188</groupId>
        <artifactId>bettermodel-api</artifactId>
        <version>VERSION-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
    <dependency>
        <groupId>io.github.toxicity188</groupId>
        <artifactId>bettermodel-bukkit-api</artifactId>
        <version>VERSION-SNAPSHOT</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```
</details>

<details>
<summary>コード例</summary>

#### 通常モデルまたはプレイヤーモデルを取得する
```java
BetterModel.model("demon_knight"); //A model file in BetterModel/models (for general model with saving)
BetterModel.limb("steve"); //A model file in BetterModel/players (for player model with no saveing)

BetterModel.modelOrNull("demon_knight"); //general model or null
BetterModel.limbOrNull("steve"); //player model or null
```

#### エンティティ用のモデルを作成する
```java
EntityTracker tracker = BetterModel.model("demon_knight")
    .map(r -> r.getOrCreate(BukkitAdapter.adapt(entity))) //Gets or creates entity tracker by this renderer to some entity.
    .orElse(null);
```
```java
EntityTracker tracker = BetterModel.model("demon_knight")
    .map(r -> r.create(BukkitAdapter.adapt(entity), TrackerModifier.DEFAULT, t -> t.update(TrackerUpdateAction.tint(0x0026FF)))) //Creates entity tracker with pre-spawn task.
    .orElse(null);
```

#### ダミーモデルを作成する
```java
DummyTracker tracker = BetterModel.model("demon_knight")
    .map(r -> r.create(BukkitAdapter.adapt(location))) //Creates some dummy tracker to this location.
    .orElse(null);
```
```java
DummyTracker tracker = BetterModel.limb("steve")
    .map(r -> r.create(BukkitAdapter.adapt(location), ModelProfile.of(BukkitAdapter.adapt(player)))) //Creates some dummy tracker to this location and player's skin profile.
    .orElse(null);
```

#### トラッカーの表示データを更新する
```java
BetterModel.model("demon_knight")
    .map(r -> r.create(BukkitAdapter.adapt(entity), TrackerModifier.DEFAULT, t -> {
        t.update(TrackerUpdateAction.tint(rgb)); //Tint
        t.update(TrackerUpdateAction.enchant(true), bone -> true); //Enchant with predicate
    }))
    .ifPresent(tracker -> tracker.update(TrackerUpdateAction.composite( //Composite
        TrackerUpdateAction.brightness(15, 15)  //Brightness
        TrackerUpdateAction.billboard(Display.Billboard.CENTER) //Billboard
    )));
}
```

</details>

## 💬 コミュニティ
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 開発支援
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
