# Setup and architecture

[API index](README.md) · [Create a tracker](trackers.md)

## Choose a version

Use Java 25 for this checkout. Match the API version to the BetterModel runtime on your server.

The dependency examples use the published `3.8.0` release. To try 3.9.0 features such as texture variations, use matching builds of the API and runtime. Check [Maven Central](https://central.sonatype.com/artifact/io.github.toxicity188/bettermodel-api) or [GitHub Packages](https://github.com/toxicity188?tab=packages&repo_name=BetterModel) for available versions.

All artifacts use the group ID `io.github.toxicity188`. Choose the dependency your code needs.

| Artifact | Use |
| --- | --- |
| `bettermodel-api` | Shared Java contracts and logic without native adapters. |
| `bettermodel-bukkit-api` | Bukkit adapters and plugin integration. Exposes the shared API. |
| `bettermodel-mod-api` | Mod adapters for mapped Minecraft types. Exposes the shared API. |
| `bettermodel-fabric` | The Fabric distribution. Its [build](../../platform/fabric/build.gradle.kts) also exposes core and mod dependencies. If you only need the adapters, use the mod API. |

Your build must already provide the server API or mapped Minecraft classes, along with the libraries their signatures reference. See the [test plugin build](../../test-plugin/build.gradle.kts) and [version catalog](../../gradle/libs.versions.toml).

Do not shade BetterModel into your plugin. If your plugin requires BetterModel, declare `depend: [BetterModel]` in `plugin.yml`. The Fabric test mod lists `bettermodel` in its loader dependencies.

## Gradle Kotlin DSL

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    compileOnly("io.github.toxicity188:bettermodel-bukkit-api:3.8.0")
}
```

For a mapped mod project, replace the dependency with `compileOnly("io.github.toxicity188:bettermodel-mod-api:3.8.0")`. The full Fabric distribution also uses the Fabric, Nucleoid and RedLance repositories. Check the [project repositories](../../settings.gradle.kts) against your loader setup. You can skip the Fabric repositories for the Bukkit API example.

## Gradle Groovy DSL

```groovy
repositories {
    mavenCentral()
}

dependencies {
    compileOnly 'io.github.toxicity188:bettermodel-bukkit-api:3.8.0'
}
```

## Maven

Add this dependency inside `project/dependencies`. Maven uses Central by default.

```xml
<dependency>
    <groupId>io.github.toxicity188</groupId>
    <artifactId>bettermodel-bukkit-api</artifactId>
    <version>3.8.0</version>
    <scope>provided</scope>
</dependency>
```

## GitHub Packages snapshots

Keep Central for transitive dependencies. Replace the release version with the exact snapshot version published on GitHub Packages. Use `3.9.0-SNAPSHOT` only if it's available. The [publish convention](../../buildSrc/src/main/kotlin/publish-conventions.gradle.kts) strips the trailing CI build number.

Keep your GitHub username and token out of source control. The token needs package read access.

In Kotlin DSL, add the GitHub Packages repository alongside Central.

```kotlin
repositories {
    maven("https://maven.pkg.github.com/toxicity188/bettermodel") {
        credentials {
            username = System.getenv("GITHUB_ACTOR")
            password = System.getenv("GITHUB_TOKEN")
        }
    }
}
```

Groovy DSL uses the same credentials.

```groovy
repositories {
    maven {
        url = uri('https://maven.pkg.github.com/toxicity188/bettermodel')
        credentials {
            username = System.getenv('GITHUB_ACTOR')
            password = System.getenv('GITHUB_TOKEN')
        }
    }
}
```

For Maven, add this entry under `project/repositories`. Configure a matching `server` with ID `bettermodel-github` in your Maven `settings.xml`.

```xml
<repository>
    <id>bettermodel-github</id>
    <url>https://maven.pkg.github.com/toxicity188/bettermodel</url>
    <snapshots>
        <enabled>true</enabled>
    </snapshots>
</repository>
```

## Adapt native values

Wait for BetterModel to initialize before using its static facade. Use `BetterModel.platform()` for shared features and the typed platforms for native overloads.

Java selects the adapter overload from the argument's declared type. To get a `PlatformPlayer`, pass a variable declared as a player.

With Bukkit `Entity entity`, `Player player` and `Location location` in scope, use [BukkitAdapter](../../api/bukkit-api/src/main/java/kr/toxicity/model/api/bukkit/platform/BukkitAdapter.java).

```java
BetterModelBukkit platform = BetterModelBukkit.platform();
PlatformEntity target = BukkitAdapter.adapt(entity);
PlatformPlayer viewer = BukkitAdapter.adapt(player);
PlatformLocation origin = BukkitAdapter.adapt(location);
```

With `net.minecraft.world.entity.Entity entity` and `net.minecraft.server.level.ServerPlayer player`, use [ModAdapter](../../api/mod-api/src/main/java/kr/toxicity/model/api/mod/platform/ModAdapter.java).

```java
BetterModelMod platform = BetterModelMod.platform();
PlatformEntity target = ModAdapter.adapt(entity);
PlatformPlayer viewer = ModAdapter.adapt(player);
PlatformLocation origin = target.location();
```

## From file to world

The diagram comes from the [original API Wiki](https://github.com/toxicity188/BetterModel/wiki/API-example).

![Model import and rendering stages](https://github.com/user-attachments/assets/9ae218ad-8c50-4112-89a1-5c1f3a939713)

1. On reload, the model manager discovers files and accepts additional `ModelAsset` inputs. An [importer](extensions.md#import-a-model) reads each asset and builds a blueprint.
2. The blueprint supplies geometry, textures and animations. The engine generates pack resources and registers a `ModelRenderer` for each loaded model or player limb.
3. A renderer builds a `RenderPipeline` containing a tree of `RenderedBone` instances. Read metadata from the renderer and apply instance changes to the tracker.
4. An `EntityTracker` follows an entity. A `DummyTracker` uses a supplied location. The tracker coordinates animation and packet-based `item_display` updates for viewers. Clients need the corresponding pack assets to see the intended geometry.

See [ModelManagerImpl](../../core/src/main/kotlin/kr/toxicity/model/manager/ModelManagerImpl.kt) for the load path and [ModelRenderer](../../api/src/main/java/kr/toxicity/model/api/data/renderer/ModelRenderer.java) for the public factories.

---

[API index](README.md) · [Next](trackers.md)
