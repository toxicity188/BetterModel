# Player models, skins and armor

[API index](README.md) · [Animation](animation.md)

## Animate a player

Player models in `players/` use the `PLAYER` renderer type. Map each part with [bone tags](../../api/src/main/java/kr/toxicity/model/api/bone/BoneTags.java), for example `ph` for the head, `pra` for the right arm, `prfa` for the right forearm and `cape` for the cape. Despite its name, `BetterModel.limb("steve")` looks up the entire player renderer. Entity saves exclude player model trackers.

To play a temporary roll on a `PlatformPlayer viewer`, call the model manager directly.

```java
var models = BetterModel.platform().manager(ModelManager.class);
boolean accepted = models.animate(viewer, "steve", "roll");
```

The manager plays the clip once by default and returns false if the limb is missing. Otherwise it calls `getOrCreate`, closes the tracker if playback fails and passes `close` as the removal callback. **This can close a tracker you were already using.**

If the model needs to outlive the roll, play the animation on the tracker and manage its lifetime yourself.

```java
var body = BetterModel.limb("steve")
    .map(renderer -> renderer.getOrCreate(viewer));
body.ifPresent(model -> model.animate("roll", AnimationModifier.DEFAULT_WITH_PLAY_ONCE));
```

The model follows the player you attach it to. Use `AnimationModifier.player` to choose who sees the animation during [private playback](animation.md#animate-for-one-viewer).

## Preview a skin

To show a viewer their own skin at `PlatformLocation origin`, pass a profile when creating the dummy.

```java
var profile = ModelProfile.of(viewer);
var preview = BetterModel.limb("steve")
    .map(renderer -> renderer.create(origin, profile));
preview.ifPresent(dummy -> dummy.spawn(viewer));
```

Close the dummy when the preview ends. The profile supplies the player's appearance without copying their inventory or entity behavior.

`ModelProfile.of(PlatformPlayer)` returns a profile directly. `ModelProfile.of(UUID)` and the offline-player overload ask the configured supplier for a `ModelProfile.Uncompleted`. Call its `complete()` method for a future that resolves to a profile. To get the skin itself, use `SkinManager.complete` for a future that resolves to `SkinData`.

```java
var skins = BetterModel.platform().manager(SkinManager.class);
var pending = ModelProfile.of(playerId);
skins.complete(pending).thenAccept(skin -> {
    var resolved = skin.profile();
    System.out.println(resolved.info().id());
});
```

Here `playerId` is a UUID. The manager may return a cached skin or fall back to a default for an unknown profile or missing skin data. A successful future doesn't guarantee a fresh download. A profiled tracker can update its bone items once the skin resolves.

Handle failures in the future chain without blocking on downloads. Schedule platform access on the correct thread and check for a null result from `profile.player()`.

## Supply visual armor

In 3.9.0, you can register an armor provider with `SkinManager`. This provider hides helmets for players whose UUIDs appear in a thread-safe `Set<UUID> allowed`. Its lifetime follows the enabled `ModelEventApplication owner`.

```java
var skins = BetterModel.platform().manager(SkinManager.class);
var provider = ArmorItemProvider.ofApplication(owner, (player, slot) -> {
    if (slot != EquipmentSlot.HEAD || !allowed.contains(player.uuid())) return null;
    return ArmorItem.EMPTY;
});
var registration = skins.addArmorProvider(provider);
```

Use `kr.toxicity.model.api.armor.EquipmentSlot`. To display custom armor, return an `ArmorItem` that references a compiled asset, such as `new ArmorItem(null, "example:hat", null, null)`.

- BetterModel checks providers in registration order and uses the first valid non-null result. Return `null` to try the next provider or fall back to native equipment. Return `ArmorItem.EMPTY` to hide the slot and stop the search. BetterModel logs and skips failed lookups.
- Read thread-safe snapshots. Avoid blocking, accessing unsafe platform state or changing registrations inside the provider. BetterModel caches results per player. When your data changes, call `skins.invalidateArmor(playerId)` to clear that player's cache before the next lookup.
- Keep the registration and call `registration.unregister()` during teardown. Repeated calls have no effect. If a lifetime check finds the provider disabled, BetterModel can remove it permanently.
- Equipment rendering depends on the loaded player model and enabled armor support. Registering a provider alone does not create assets or change the server inventory.

## Contribute an armor asset

With player animation and armor enabled, submit a self-contained BBModel with embedded textures during each `ArmorAssetsEvent`. Here `armorModel` is a prepared byte array.

```java
var listener = BetterModel.eventBus().subscribe(owner, ArmorAssetsEvent.class, event ->
    event.equipment("example:hat", armorModel, false)
);
```

The flag controls whether this asset can overwrite an earlier external registration. Use `vanilla` for files under `assets/`, or register texture variants and trim inputs against the model's bindings. The collector copies its inputs. Modify it only while handling the event synchronously. Keep the listener handle for [cleanup](events.md#subscribe-and-unsubscribe).

See [ModelManager](../../api/src/main/java/kr/toxicity/model/api/manager/ModelManager.java), [SkinManager](../../api/src/main/java/kr/toxicity/model/api/manager/SkinManager.java), [ArmorAssetsEvent](../../api/src/main/java/kr/toxicity/model/api/event/ArmorAssetsEvent.java) and [SkinManagerImpl](../../core/src/main/kotlin/kr/toxicity/model/manager/SkinManagerImpl.kt).

---

[Previous](interactions.md) · [API index](README.md) · [Next](events.md)
