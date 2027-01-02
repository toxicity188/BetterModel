# BetterModel developer guide

These Java 25 examples target the [3.9.0 source tree](../../gradle.properties). Check the [dependency versions](setup.md#choose-a-version) for your server. Most snippets omit imports.

## Start with an entity

Once BetterModel has loaded the model, call this helper from a Bukkit handler that can access the entity. Replace `demon_knight` with a key from `BetterModel.modelKeys()`.

```java
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.tracker.EntityTracker;
import org.bukkit.entity.Entity;

import java.util.Optional;

final class Knight {
    static Optional<EntityTracker> attach(Entity entity) {
        return BetterModel.model("demon_knight")
            .map(renderer -> renderer.getOrCreate(BukkitAdapter.adapt(entity)));
    }
}
```

An empty result means BetterModel couldn't find the renderer. If the call returns a tracker, another plugin may already be using it. Only call `close()` if you're responsible for removing it.

## Contents

| Guide | Topics |
| --- | --- |
| [Setup and architecture](setup.md) | Gradle and Maven dependencies, platform adapters and the path from model file to display. |
| [Models and trackers](trackers.md) | Model lookup, tracker creation and replacement, previews and persistence. |
| [Animation](animation.md) | Per-player playback, timing, priority and blending. |
| [Bones and transforms](bones.md) | Bone selection, rotation, world coordinates and scratch storage. |
| [Visuals and texture variations](visuals.md) | Display updates, named variants and texture slots. |
| [Hitboxes, mounts and nametags](interactions.md) | Hitbox ownership, interaction events, seats and labels. |
| [Player models](players.md) | Player profiles, fallback skins and armor providers. |
| [Events and scheduling](events.md) | Listener lifetime, viewer filters and thread ownership. |
| [Importers, scripts and resource packs](extensions.md) | Custom formats, timeline actions and pack files. |

## API boundaries

[BetterModel](../../api/src/main/java/kr/toxicity/model/api/BetterModel.java) provides static lookups and access to shared services through `BetterModel.platform().manager(ManagerType.class)`. Platform modules supply the native adapters.

Treat `@ApiStatus.Internal` as engine code even if Java lets you call it. Check the enclosing type and package for the annotation too.

Create trackers through renderer factories and leave registry insertion to the engine. Use `ModelAsset.of` to construct assets. In an import listener, read `ModelImportedEvent.renderer()`. The `blueprint()` accessor is internal.

Implementation links explain how this revision works. They offer no compatibility guarantee across releases.

## Working integrations

- [RollTester](../../test-plugin/src/main/java/kr/toxicity/model/test/RollTester.java) and [RollTest](../../platform/fabric/src/testmod/kotlin/kr/toxicity/model/test/RollTest.kt) play a roll on Bukkit and Fabric.
- [FightTester](../../test-plugin/src/main/java/kr/toxicity/model/test/FightTester.java) contributes pack assets and tracks a sword point. Its low-level packet code is specific to the test.
- [MythicMobs mechanics](../../core/bukkit-core/src/main/kotlin/kr/toxicity/model/bukkit/compatibility/mythicmobs/mechanic) translate skill arguments into tracker operations.

[Project README](../../README.md)
