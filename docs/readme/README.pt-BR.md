<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Motor moderno de modelos do Bedrock para Minecraft Java Edition -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · **Português (Brasil)** · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(No Blockbench / No Minecraft)</sub>

# ✨ Introdução

O **BetterModel** é um motor que roda no servidor de Minecraft Java Edition. Ele renderiza e anima modelos do [Blockbench](https://www.blockbench.net/) em tempo de execução.

- Usa o pacote `item-display` para exibir os modelos.
- Implementa os **principais elementos do Blockbench**, como `cubes`, `meshes`, `null objects` e `locators`.
- Aceita **animações de modelos**, expressões `Molang` e rigging com **IK** (cinemática inversa).
- Permite usar **modelos com skins de jogadores** e **armaduras personalizadas**.
- **Gera pacotes de recursos automaticamente**, **sem depender dos shaders principais** do Minecraft (core shaders).
- Permite **sincronizar os modelos com as entidades**.
- Oferece uma **API extensível** para integrar o BetterModel a outros projetos.

<details>
<summary>Capturas de tela do jogo</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 Principais recursos e prioridades
O objetivo do BetterModel é reproduzir animações de alta qualidade com estabilidade, mesmo em servidores baseados no Paper com muitos jogadores online.

- **Estabilidade em primeiro lugar**: avaliamos com cuidado quais recursos adicionar. Para preservar a estabilidade da API e a segurança do servidor, evitamos recursos difíceis de manter ou com poucas aplicações.
- **Desempenho**: buscamos reduzir ao mínimo o processamento em tempo de execução, o uso de memória e o tráfego de rede. Com uma arquitetura assíncrona e o processamento de pacotes otimizado, o motor continua eficiente mesmo sob alta carga.
- **Servidores de grande porte**: o BetterModel oferece os recursos necessários para administrar servidores com muitos jogadores simultâneos e criar conteúdo para MMORPGs.
  - **Animações por jogador**: você pode controlar o que cada jogador vê, ajustando as animações à perspectiva dele.
  - **Animação do modelo do jogador**: você pode animar as 12 partes do modelo do jogador para criar movimentos detalhados.

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ Informações de compilação

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### Compilação
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`: Gera todos os arquivos JAR.\
`./gradlew shadowJar`: Gera o JAR do plugin.\
`./gradlew javadocJar`: Gera o JAR do Javadoc.\
`./gradlew runServer`: Inicia um servidor de testes Paper com o plugin de teste.

#### Bibliotecas
- [Kotlin stdlib](https://github.com/JetBrains/kotlin): programação funcional moderna
- [semver4j](https://github.com/semver4j/semver4j): análise de números de versão semântica
- [cloud](https://github.com/Incendo/cloud-minecraft): processamento de comandos
- [adventure](https://github.com/PaperMC/adventure): componentes de texto
- [caffeine](https://github.com/ben-manes/caffeine): cache baseado em um mapa com acesso concorrente
- [PlayerModel](https://github.com/toxicity188/player-model): skins, capas e equipamentos dos jogadores
- [java-mesh](https://github.com/toxicity188/java-mesh): renderização de malhas
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats): compilação e avaliação de expressões Molang
- [libby](https://github.com/AlessioDP/libby): download de bibliotecas em tempo de execução

#### Servidores Bukkit testados
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### Servidores com mods testados
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> Veja a especificação detalhada da API na [GitHub Wiki](https://github.com/toxicity188/BetterModel/wiki/API-example).

<details open>
<summary>Gradle (Kotlin)</summary>

#### Versão publicada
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

#### Versão snapshot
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

#### Versão publicada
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

#### Versão snapshot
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

#### Versão publicada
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

#### Versão snapshot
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
<summary>Exemplos de código</summary>

#### Obter um modelo comum ou um modelo de jogador
```java
BetterModel.model("demon_knight"); //A model file in BetterModel/models (for general model with saving)
BetterModel.limb("steve"); //A model file in BetterModel/players (for player model with no saveing)

BetterModel.modelOrNull("demon_knight"); //general model or null
BetterModel.limbOrNull("steve"); //player model or null
```

#### Criar um modelo para uma entidade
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

#### Criar um modelo fictício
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

#### Atualizar os dados de exibição de um tracker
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

## 💬 Comunidade
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Apoie o projeto
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
