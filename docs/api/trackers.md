# Models, trackers and lifecycle

[API index](README.md) · [Platform adapters](setup.md#adapt-native-values)

## Find a renderer

`BetterModel.model("demon_knight")` searches the general model catalog (`models/`). `BetterModel.limb("steve")` searches the player catalog (`players/`). A model appears in its catalog only if the module is enabled and the file loads successfully.

Pass the registered key without the file extension. Both lookups return `Optional<ModelRenderer>`. The `modelOrNull` and `limbOrNull` variants return `null` on a miss.

```java
var renderer = BetterModel.modelOrNull("demon_knight");
if (renderer == null) return;
var tracker = renderer.getOrCreate(target);
tracker.update(TrackerUpdateAction.tint(0x0026FF));
```

In these examples, `target` is a `PlatformEntity`. Access it only where the platform permits. Look up renderers and trackers again after a reload. BetterModel rebuilds the catalogs, and a tracker you kept may have closed.

## Attach or replace

An entity's registry uses the renderer's `name()` as the key. General and player models with the same ID share a key on that entity.

| Call | If the key exists | If the key is absent |
| --- | --- | --- |
| `renderer.getOrCreate(target, modifier, init)` | Returns the existing tracker. Skips `init` and ignores new creation settings, including a supplied profile. | Creates and initializes a tracker. |
| `renderer.create(target, modifier, init)` | Builds a new tracker. When registered, it replaces and closes the previous tracker. | Creates and initializes a tracker. |

To apply the tint every time, update the tracker after the lookup as in the first example. If you own the key and want a new tracker, set the tint before spawn in the initializer.

```java
var knight = BetterModel.model("demon_knight")
    .map(renderer -> renderer.create(
        target,
        TrackerModifier.builder().damageTint(false).build(),
        tracker -> tracker.update(TrackerUpdateAction.tint(0x0026FF))
    ));
```

The initializer runs during construction, before `CreateEntityTrackerEvent` and before the registry stores the new tracker. Use the callback argument. Looking up the same key inside the callback can still return the previous tracker.

Renderer factories return a non-null tracker. If you close it during initialization, the factory can return a closed, unregistered tracker. Serialize concurrent changes to the same key.

## Find an existing tracker

```java
BetterModel.registry(target.uuid())
    .map(registry -> registry.tracker("demon_knight"))
    .ifPresent(tracker -> tracker.animate("attack_pose"));
```

- `registry(uuid)` only finds active registries. `registry(target)` can also create a registry from saved entity data. Initial loading requires a region-safe context and may wait until spawn. Both lookups return an empty optional if no registry is available. Use `registryOrNull` for the nullable equivalents.
- `registry.tracker(key)` returns `null` on a miss. Calling `tracker(null)` delegates to `first()`, which returns the first tracker in key order or `null` if the registry is empty. In the example, `Optional.map` turns a null result into an empty optional.
- `BetterModel.player(uuid)` looks up a player channel, which can be absent even when you have an entity reference.

## Spawn a location preview

Creating a dummy at `PlatformLocation origin` leaves it without viewers. Spawn it explicitly for a `PlatformPlayer viewer` and keep the result for cleanup.

```java
var preview = BetterModel.model("demon_knight")
    .map(renderer -> renderer.create(origin));
preview.ifPresent(dummy -> dummy.spawn(viewer));
```

On a dummy, `spawn(viewer)` returns void. A missing channel or a cancelled spawn can prevent the model from appearing. Check `isSpawned(viewer)` to confirm the spawn.

Move the preview with `dummy.location(nextLocation)` and call `preview.ifPresent(DummyTracker::close)` when it ends. Dummies have no entity registry and do not save automatically. See [skin previews](players.md#preview-a-skin).

## Choose a lifetime

| Intent | Operation |
| --- | --- |
| Temporarily hide a spawned model | `tracker.hide(viewer)` and `tracker.show(viewer)`. These can be cancelled. |
| Remove one viewer | `tracker.remove(viewer)` leaves the tracker available to other viewers. |
| Clear the current audience | `tracker.despawn()` removes hitboxes and sends removal packets. An entity tracker closes with `DESPAWN` if its source is dead. |
| End one instance | `tracker.close()` uses `REMOVE`. To remove by key and save remaining eligible entries, use `registry.remove(key)`. |
| End all instances on the entity | `registry.close()` uses `REMOVE`. This affects other owners too. |

```java
BetterModel.registry(target.uuid()).ifPresent(EntityTrackerRegistry::close);
```

Closing is idempotent. The first call marks the tracker closed, runs close handlers, stops the scheduler and despawns the pipeline. `CloseTrackerEvent` fires before cleanup finishes. When the last tracker closes, its registry closes with the same reason.

Release your resources in `handleCloseEvent((closed, reason) -> ...)`. Cancel any work you scheduled separately.

## Persistence and reload

BetterModel added [TrackerCloseReason](../../api/src/main/java/kr/toxicity/model/api/tracker/TrackerCloseReason.java) in 3.7.0. Only the registry exposes a public overload that takes a reason. On a tracker, `tracker.close(reason)` is protected.

| Registry close reason | `shouldBeSave()` | Effect on the entity's saved data |
| --- | --- | --- |
| `REMOVE` | `false` | Requests that the engine clear the stored data. This is the default when closing a registry. |
| `DESPAWN` | `true` | Leaves existing saved data in place. |
| `PLUGIN_DISABLE` | `true` | Leaves existing saved data in place during shutdown. |

Closing with a reason that preserves saved data does not write a new snapshot. The registry calls `save()` when it adds a tracker. Call `registry.save()` again after changing persistent settings.

If any trackers qualify, the registry serializes them and writes the result immediately on a tick thread. On other threads it requests an entity task. An empty save leaves the previous data untouched.

Closing one tracker directly while others remain does not rewrite the saved data. For example, if you close the last general model while player limbs remain, its saved entry can persist.

Only `GENERAL` entity trackers pass `canBeSaved()`. [TrackerData](../../api/src/main/java/kr/toxicity/model/api/tracker/TrackerData.java) stores the ID, scaler, rotator, modifier, body rotation settings, hide options and marked viewer IDs. It omits active animations and temporary tint or texture changes.

On reload, the registry closes old trackers and recreates eligible ones if their model IDs still exist. Reapply temporary state to the new instances.

## Collection ownership

| Result | Contract |
| --- | --- |
| `BetterModel.models()`, `limbs()`, `modelKeys()`, `limbKeys()` | Unmodifiable live views. Copy the collection if you need a record of which models were present before a reload. |
| `registry.trackers()` | Unmodifiable live view of the trackers in this registry. |
| `EntityTrackerRegistry.registries()` | Unmodifiable snapshot of current registries. Objects in the snapshot can still close. |
| `tracker.bones()` | Unmodifiable collection of mutable runtime bones. |
| `renderer.textures()`, `animations()`, `rendererGroups()` | Treat as shared model data. The record does not promise defensive copies of all inputs. Copy before editing. |

See [EntityTrackerRegistry](../../api/src/main/java/kr/toxicity/model/api/tracker/EntityTrackerRegistry.java), [EntityTracker](../../api/src/main/java/kr/toxicity/model/api/tracker/EntityTracker.java) and [Tracker](../../api/src/main/java/kr/toxicity/model/api/tracker/Tracker.java) for the lifecycle.

---

[Previous](setup.md) · [API index](README.md) · [Next](animation.md)
