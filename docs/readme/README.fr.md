<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Moteur moderne de modèles Bedrock pour Minecraft Java Edition -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · **Français** · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(Dans Blockbench / Dans Minecraft)</sub>

# ✨ Présentation

**BetterModel** est un moteur côté serveur pour Minecraft Java Edition. Il effectue le rendu et l’animation des modèles [Blockbench](https://www.blockbench.net/) pendant le jeu.

- L’affichage repose sur le paquet `item-display`.
- Le moteur prend en charge les **principaux éléments de Blockbench**, dont `cubes`, `meshes`, `null objects` et `locators`.
- Il gère les **animations de modèles**, les expressions `Molang` et le rigging par **IK** (cinématique inverse).
- Vous pouvez utiliser des **modèles avec les skins des joueurs** et des **armures personnalisées**.
- BetterModel **génère automatiquement les packs de ressources**, **sans dépendre des shaders de base** de Minecraft (core shaders).
- Les modèles peuvent se **synchroniser avec les entités**.
- Une **API extensible** permet d’intégrer BetterModel à d’autres projets.

<details>
<summary>Captures d’écran en jeu</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 Fonctionnalités et priorités
Avec BetterModel, nous voulons que les animations restent stables et de haute qualité, même sur les serveurs Paper et dérivés qui accueillent de nombreux joueurs.

- **Priorité à la stabilité** : nous choisissons avec soin les fonctionnalités à ajouter. Pour que l’API reste stable et que le serveur fonctionne en toute sécurité, nous évitons celles qui sont difficiles à maintenir ou dont l’usage est limité.
- **Performances** : nous cherchons à réduire au minimum les calculs à l’exécution, la mémoire utilisée et le trafic réseau. Grâce à son architecture asynchrone et au traitement optimisé des paquets, le moteur reste efficace même lorsque le serveur est très sollicité.
- **Grands serveurs** : BetterModel fournit les fonctions essentielles pour exploiter des serveurs très fréquentés et créer du contenu pour les MMORPG.
  - **Animations par joueur** : pour chaque joueur, vous pouvez adapter les animations à son point de vue.
  - **Animation du modèle du joueur** : vous pouvez animer les 12 parties du modèle du joueur pour créer des mouvements précis.

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ Informations de compilation

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### Compilation
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build` : Génère tous les fichiers JAR.\
`./gradlew shadowJar` : Génère le JAR du plugin.\
`./gradlew javadocJar` : Génère le JAR de la Javadoc.\
`./gradlew runServer` : Démarre un serveur de test Paper avec le plugin de test.

#### Bibliothèques
- [Kotlin stdlib](https://github.com/JetBrains/kotlin) : programmation fonctionnelle moderne
- [semver4j](https://github.com/semver4j/semver4j) : analyse des numéros de version sémantique
- [cloud](https://github.com/Incendo/cloud-minecraft) : gestion des commandes
- [adventure](https://github.com/PaperMC/adventure) : composants de texte
- [caffeine](https://github.com/ben-manes/caffeine) : cache reposant sur une table associative à accès concurrent
- [PlayerModel](https://github.com/toxicity188/player-model) : skins, capes et équipement des joueurs
- [java-mesh](https://github.com/toxicity188/java-mesh) : rendu des maillages
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats) : compilation et évaluation des expressions Molang
- [libby](https://github.com/AlessioDP/libby) : téléchargement des bibliothèques à l’exécution

#### Serveurs Bukkit testés
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### Serveurs moddés testés
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> Les spécifications détaillées de l’API sont disponibles sur le [GitHub Wiki](https://github.com/toxicity188/BetterModel/wiki/API-example).

<details open>
<summary>Gradle (Kotlin)</summary>

#### Version officielle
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

#### Version snapshot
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

#### Version officielle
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

#### Version snapshot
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

#### Version officielle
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

#### Version snapshot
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
<summary>Exemples de code</summary>

#### Récupérer un modèle général ou un modèle de joueur
```java
BetterModel.model("demon_knight"); //A model file in BetterModel/models (for general model with saving)
BetterModel.limb("steve"); //A model file in BetterModel/players (for player model with no saveing)

BetterModel.modelOrNull("demon_knight"); //general model or null
BetterModel.limbOrNull("steve"); //player model or null
```

#### Créer un modèle pour une entité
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

#### Créer un modèle factice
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

#### Mettre à jour les données d’affichage d’un tracker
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

## 💬 Communauté
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Soutenir le projet
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
