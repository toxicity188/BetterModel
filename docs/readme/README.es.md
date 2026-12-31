<div align="center">

![](https://github.com/user-attachments/assets/89e191ba-ed4f-44ab-bb98-634cfe568dca)

# BetterModel
*- Motor moderno de modelos de Bedrock para Minecraft Java Edition -*

[![](https://img.shields.io/maven-central/v/io.github.toxicity188/bettermodel-api?style=flat-square&logo=sonatype)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)
[![](https://img.shields.io/github/actions/workflow/status/toxicity188/BetterModel/publish.yml?style=flat-square)](https://modrinth.com/plugin/bettermodel/versions)
[![](https://img.shields.io/github/issues/toxicity188/BetterModel?style=flat-square&logo=github)](https://github.com/toxicity188/BetterModel/issues)
[![](https://img.shields.io/bstats/servers/24237?style=flat-square)](https://bstats.org/plugin/bukkit/BetterModel/24237)
[![](https://www.codefactor.io/repository/github/toxicity188/bettermodel/badge?style=flat-square)](https://www.codefactor.io/repository/github/toxicity188/bettermodel)

* * *

[English](../../README.md) · [한국어](README.ko.md) · [日本語](README.ja.md) · [简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md) · [Deutsch](README.de.md) · [Français](README.fr.md) · **Español** · [Português (Brasil)](README.pt-BR.md) · [Русский](README.ru.md)

</div>

* * *
![](https://github.com/user-attachments/assets/5a6c1a8c-6fe2-4a67-a10e-e63e40825d35)
![](https://github.com/user-attachments/assets/ff515577-6a72-48ba-9943-81f00dddb375)

* * *
<sub>(En Blockbench / En Minecraft)</sub>

# ✨ Introducción

**BetterModel** es un motor para servidores de Minecraft Java Edition. Renderiza y anima modelos de [Blockbench](https://www.blockbench.net/) en tiempo de ejecución.

- Usa el paquete `item-display` para mostrar los modelos.
- Implementa los **elementos básicos de Blockbench**, entre ellos `cubes`, `meshes`, `null objects` y `locators`.
- Admite **animaciones de modelos**, expresiones de `Molang` y rigging con **IK** (cinemática inversa).
- Permite usar **modelos con skins de jugadores** y **armaduras personalizadas**.
- **Genera paquetes de recursos automáticamente**, **sin depender de los shaders internos** de Minecraft (core shaders).
- Permite **sincronizar los modelos con las entidades**.
- Ofrece una **API extensible** para integrar BetterModel en otros proyectos.

<details>
<summary>Capturas del juego</summary>

![](https://github.com/user-attachments/assets/b4e69aef-a446-4ac3-b84e-eb42fe4f069d)\
![](https://github.com/user-attachments/assets/94aee9ed-9c2f-4975-92c4-3ea84ae31d24)\
![](https://github.com/user-attachments/assets/eb2d64ef-7b6e-4306-8c31-d92d0266dbac)\
![](https://github.com/user-attachments/assets/034dd64c-6889-4a01-961d-e69679b1c71b)
</details>

## 🚀 Funciones principales y prioridades
El objetivo de BetterModel es reproducir animaciones de alta calidad de forma estable incluso en servidores basados en Paper con muchos jugadores conectados.

- **Estabilidad ante todo**: elegimos con cuidado qué funciones añadir. Para que la API se mantenga estable y el servidor funcione de forma segura, evitamos las funciones difíciles de mantener o de uso limitado.
- **Rendimiento**: buscamos reducir al mínimo los cálculos en tiempo de ejecución, el consumo de memoria y la carga de red. El motor trabaja de forma asíncrona y optimiza el procesamiento de paquetes para funcionar con eficiencia incluso cuando el servidor está muy ocupado.
- **Grandes servidores**: BetterModel incluye las funciones necesarias para gestionar servidores con muchos jugadores conectados a la vez y crear contenido para MMORPG.
  - **Animaciones por jugador**: se pueden controlar por separado las animaciones que ve cada jugador según su perspectiva.
  - **Animación del modelo del jugador**: al animar las 12 partes del modelo del jugador se pueden crear movimientos detallados.

## 📚 Wiki
[![](https://img.shields.io/badge/GitHub%20Wiki-181717?logo=github&logoColor=white)](https://github.com/toxicity188/BetterModel/wiki)
[![](https://deepwiki.com/badge.svg)](https://deepwiki.com/toxicity188/BetterModel)

## 🛠️ Información de compilación

[![](https://img.shields.io/badge/minecraft-1.21.4%7E26.3.x-8FCA5C)](https://www.minecraft.net/en-us/download/server)
[![](https://img.shields.io/badge/java-25%7E-ED8B00)](https://adoptium.net/)

#### Compilación
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/built-with/gradle_vector.svg)](https://gradle.org/)

`./gradlew build`: Genera todos los archivos JAR.\
`./gradlew shadowJar`: Genera el JAR del plugin.\
`./gradlew javadocJar`: Genera el JAR de Javadoc.\
`./gradlew runServer`: Inicia un servidor de prueba de Paper con el plugin de prueba.

#### Bibliotecas
- [Kotlin stdlib](https://github.com/JetBrains/kotlin): programación funcional moderna
- [semver4j](https://github.com/semver4j/semver4j): análisis de números de versión según el versionado semántico
- [Ordel](https://github.com/toxicity188/ordel): gestión de comandos
- [Lexel](https://github.com/toxicity188/lexel): localización de mensajes
- [adventure](https://github.com/PaperMC/adventure): componentes de texto
- [caffeine](https://github.com/ben-manes/caffeine): caché basada en un mapa concurrente
- [PlayerModel](https://github.com/toxicity188/player-model): skins, capas y equipamiento de los jugadores
- [java-mesh](https://github.com/toxicity188/java-mesh): renderizado de mallas
- [mochafloats](https://github.com/PlayerAnimationLibrary/mochafloats): compilación y evaluación de expresiones de Molang
- [libby](https://github.com/AlessioDP/libby): descarga de bibliotecas en tiempo de ejecución

#### Servidores Bukkit probados
- [Paper](https://papermc.io/downloads/paper)
- [Purpur](https://purpurmc.org/download/purpur)
- [Spigot](https://www.spigotmc.org/)
- [Folia](https://papermc.io/downloads/folia)
- [Leaf](https://www.leafmc.one/download)
- [Canvas](https://canvasmc.io/downloads/canvas)

#### Servidores con mods probados
- [Fabric Loader](https://fabricmc.net/)

## 💻 API

[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/maven-central_vector.svg)](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api)

> [!NOTE]\
> Consulta las dependencias, los ejemplos y el funcionamiento de la API en la [guía de desarrollo](../api/README.md).

## 💬 Comunidad
[![](https://discord.com/api/guilds/1012718460297551943/widget.png?style=banner2)](https://discord.com/invite/rePyFESDbk)

## 💖 Apoyar el proyecto
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/buymeacoffee-singular_vector.svg)](https://buymeacoffee.com/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/ghsponsors-singular_vector.svg)](https://github.com/sponsors/toxicity188)
[![](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/donate/paypal-singular_vector.svg)](https://www.paypal.com/paypalme/toxicity188?country.x=KR&locale.x=en_US)
