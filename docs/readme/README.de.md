<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Moderne Engine für Bedrock-Modelle in Minecraft Java Edition -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · **Deutsch** · [Français](README.fr.md) · [Español](README.es.md) · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(In Blockbench / In Minecraft)</sub>

# ✨ Einführung

**BetterModel** ist eine serverseitige Engine für Minecraft Java Edition. Sie rendert und animiert [Blockbench](https://www.blockbench.net/)-Modelle zur Laufzeit.

- Die Darstellung basiert auf dem `item-display`-Paket.
- Die Engine unterstützt **zentrale Blockbench-Elemente** wie `cubes`, `meshes`, `null objects` und `locators`.
- **Modellanimationen**, `Molang`-Ausdrücke und Rigging mit **IK** (inverser Kinematik) werden unterstützt.
- Auch **Modelle mit Spieler-Skins** und **eigene Rüstungen** lassen sich verwenden.
- BetterModel **erstellt Ressourcenpakete automatisch** und kommt **ganz ohne Core-Shader** aus.
- Modelle lassen sich **mit Entitäten synchronisieren**.
- Über eine **erweiterbare API** lässt sich BetterModel in andere Projekte einbinden.

<details>
<summary>Screenshots aus dem Spiel</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 Funktionen und Schwerpunkte
Mit BetterModel sollen hochwertige Animationen auch auf stark ausgelasteten Servern auf Paper-Basis zuverlässig laufen.

- **Stabilität hat Vorrang**: Wir wählen neue Funktionen mit Bedacht aus. Auf schwer wartbare Funktionen und solche mit wenigen Einsatzmöglichkeiten verzichten wir, damit die API stabil bleibt und der Server sicher läuft.
- **Leistung**: Wir wollen den Rechenaufwand zur Laufzeit, den Speicherbedarf und die Netzwerklast möglichst gering halten. Die Engine arbeitet asynchron und verarbeitet Pakete so effizient, dass sie auch bei hoher Serverlast gut läuft.
- **Für große Server**: BetterModel bietet die wichtigsten Funktionen für Server mit vielen gleichzeitigen Spielern und für die Erstellung von MMORPG-Inhalten.
  - **Animationen pro Spieler**: Welche Animationen ein Spieler sieht, lässt sich individuell an seine Perspektive anpassen.
  - **Animationen für Spielermodelle**: Die 12 Körperteile des Spielermodells lassen sich für detailreiche Bewegungsabläufe animieren.

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ Build-Informationen

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.4.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### Build
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`: Erstellt alle JAR-Dateien.\
`./gradlew shadowJar`: Erstellt die JAR-Datei des Plugins.\
`./gradlew javadocJar`: Erstellt die Javadoc-JAR-Datei.\
`./gradlew runServer`: Startet einen Paper-Testserver mit dem Testplugin.

#### Bibliotheken
- [Kotlin stdlib](https://github.com/JetBrains/kotlin): moderne funktionale Programmierung
- [semver4j](https://github.com/semver4j/semver4j): Parsen semantischer Versionsnummern
- [Ordel](https://github.com/toxicity188/ordel): Befehlsverarbeitung
- [Lexel](https://github.com/toxicity188/lexel): Lokalisierung von Nachrichten
- [adventure](https://github.com/PaperMC/adventure): Textkomponenten
- [caffeine](https://github.com/ben-manes/caffeine): Cache auf Basis einer nebenläufigen Map
- [PlayerModel](https://github.com/toxicity188/player-model): Spieler-Skins, Umhänge und Ausrüstung
- [java-mesh](https://github.com/toxicity188/java-mesh): Rendern von Meshes
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats): Kompilieren und Auswerten von Molang-Ausdrücken
- [libby](https://github.com/AlessioDP/libby): Herunterladen von Bibliotheken zur Laufzeit

#### Getestete Bukkit-Serverplattformen
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### Getestete Mod-Serverplattformen
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> Abhängigkeiten, Beispiele und Hinweise zum Verhalten der API findest du im [Entwicklerhandbuch](../api/README.md).

## 💬 Community
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Projekt unterstützen
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
