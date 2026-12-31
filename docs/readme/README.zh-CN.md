<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- 让 Minecraft Java 版支持基岩版模型的现代引擎 -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · **简体中文** · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(Blockbench 中的效果 / Minecraft 中的效果)</sub>

# ✨ 简介

**BetterModel** 是一款运行在 Minecraft Java 版服务端的引擎，可在游戏运行时渲染 [Blockbench](https://www.blockbench.net/) 模型并播放动画。

- 使用 `item-display` 数据包显示模型。
- 实现了 **Blockbench 的核心元素**，包括 `cubes`、`meshes`、`null objects` 和 `locators`。
- 支持**模型动画**、`Molang` 表达式和 **IK**（反向运动学）绑定。
- 支持**玩家皮肤模型**和**自定义盔甲**。
- **自动生成资源包**，**完全不依赖核心着色器**。
- 支持**实体同步**。
- 提供**可扩展的 API**，方便其他项目接入。

<details>
<summary>游戏截图</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 主要功能与开发重点
BetterModel 的目标是让使用 Paper 或其分支的服务器在大量玩家同时在线时也能稳定播放高质量动画。

- **稳定性优先**：我们谨慎添加新功能，避免引入难以维护或用途有限的功能，重点保证 API 稳定和服务器安全运行。
- **性能优化**：我们力求减少运行时的计算量、内存占用和网络开销。引擎采用异步设计，优化了数据包的处理方式，即使服务器负载很高也能高效运行。
- **面向大型服务器**：为同时在线人数众多的服务器和 MMORPG 内容创作者提供所需的核心功能。
  - **按玩家控制动画**：可以根据玩家的视角，单独设置每位玩家看到的动画。
  - **玩家模型动画**：可以控制玩家模型的 12 个部位，制作精细的动画。

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ 构建信息

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### 构建
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`：构建所有 JAR 文件。\
`./gradlew shadowJar`：构建插件 JAR 文件。\
`./gradlew javadocJar`：构建 Javadoc JAR 文件。\
`./gradlew runServer`：启动装有测试插件的 Paper 测试服务器。

#### 依赖库
- [Kotlin stdlib](https://github.com/JetBrains/kotlin)：现代函数式编程
- [semver4j](https://github.com/semver4j/semver4j)：解析语义化版本号
- [Ordel](https://github.com/toxicity188/ordel)：处理命令
- [Lexel](https://github.com/toxicity188/lexel)：消息本地化
- [adventure](https://github.com/PaperMC/adventure)：文本组件
- [caffeine](https://github.com/ben-manes/caffeine)：基于并发映射的缓存
- [PlayerModel](https://github.com/toxicity188/player-model)：玩家皮肤、披风和装备
- [java-mesh](https://github.com/toxicity188/java-mesh)：渲染网格
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats)：编译并计算 Molang 表达式
- [libby](https://github.com/AlessioDP/libby)：在运行时下载依赖库

#### 已测试的 Bukkit 服务端
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### 已测试的模组服务端
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> 依赖配置、示例和 API 行为请参阅[开发者指南](../api/README.md)。

## 💬 社区
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 赞助
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
