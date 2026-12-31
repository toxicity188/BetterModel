<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Современный движок для моделей Bedrock в Minecraft Java Edition -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · **Русский**

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(В Blockbench / В Minecraft)</sub>

# ✨ Введение

**BetterModel** — серверный движок для Minecraft Java Edition. Он отрисовывает и анимирует модели [Blockbench](https://www.blockbench.net/) во время игры.

- Для отображения моделей движок использует пакет `item-display`.
- Реализованы **основные элементы Blockbench**, в том числе `cubes`, `meshes`, `null objects` и `locators`.
- Поддерживаются **анимации моделей**, выражения `Molang` и настройка скелета с помощью **IK** (обратной кинематики).
- Можно использовать **модели со скинами игроков** и **собственную броню**.
- Движок **автоматически создаёт ресурспаки** и **не зависит от базовых шейдеров** Minecraft (core shaders).
- Модели можно **синхронизировать с сущностями**.
- Для интеграции с другими проектами у BetterModel есть **расширяемый API**.

<details>
<summary>Скриншоты из игры</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 Основные возможности и приоритеты
Мы хотим, чтобы на серверах с Paper и его форками качественные анимации воспроизводились без сбоев даже при большом онлайне.

- **Стабильность на первом месте**: мы тщательно отбираем новые функции. Стараемся не добавлять то, что сложно поддерживать или редко нужно. Для нас важнее стабильный API и безопасная работа сервера.
- **Производительность**: мы стремимся свести к минимуму объём вычислений во время работы, расход памяти и сетевой трафик. Асинхронная архитектура и оптимизированная обработка пакетов помогают движку эффективно работать даже при высокой нагрузке на сервер.
- **Крупные серверы**: в BetterModel есть основные инструменты для работы с большим числом игроков онлайн и для создания контента для MMORPG.
  - **Анимации для отдельных игроков**: для каждого игрока можно настроить показ анимаций с учётом его точки обзора.
  - **Анимация модели игрока**: чтобы передать движения в деталях, можно анимировать все 12 частей модели игрока.

## 📚 Вики
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ Информация о сборке

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### Сборка
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`: Собирает все JAR-файлы.\
`./gradlew shadowJar`: Собирает JAR-файл плагина.\
`./gradlew javadocJar`: Собирает JAR-файл с документацией Javadoc.\
`./gradlew runServer`: Запускает тестовый сервер Paper с тестовым плагином.

#### Библиотеки
- [Kotlin stdlib](https://github.com/JetBrains/kotlin): современное функциональное программирование
- [semver4j](https://github.com/semver4j/semver4j): разбор номеров версий по правилам семантического версионирования
- [Ordel](https://github.com/toxicity188/ordel): обработка команд
- [Lexel](https://github.com/toxicity188/lexel): локализация сообщений
- [adventure](https://github.com/PaperMC/adventure): текстовые компоненты
- [caffeine](https://github.com/ben-manes/caffeine): кеш на основе потокобезопасной коллекции Map
- [PlayerModel](https://github.com/toxicity188/player-model): скины, плащи и снаряжение игроков
- [java-mesh](https://github.com/toxicity188/java-mesh): отрисовка полигональных сеток
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats): компиляция и вычисление выражений Molang
- [libby](https://github.com/AlessioDP/libby): загрузка библиотек во время работы

#### Протестированные серверные платформы Bukkit
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### Протестированные серверные платформы для модов
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> Зависимости, примеры и описание работы API см. в [руководстве разработчика](../api/README.md).

## 💬 Сообщество
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Поддержать проект
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
