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

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.4.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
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
- [Ordel](https://github.com/toxicity188/ordel) : gestion des commandes
- [Lexel](https://github.com/toxicity188/lexel) : localisation des messages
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
> Consultez le [guide de développement](../api/README.md) pour les dépendances, les exemples et le fonctionnement de l’API.

## 💬 Communauté
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Soutenir le projet
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
