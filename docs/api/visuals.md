# Visual updates and texture variations

[API index](README.md) · [Bone selection](bones.md#choose-a-bone-or-a-branch)

## Update displays on a tracker

Use `TrackerUpdateAction` to update the displays on a `Tracker tracker`. Here the model gets a blue tint, full brightness and a centered billboard. Only the weapon gets the enchantment glint.

```java
tracker.update(TrackerUpdateAction.composite(
    TrackerUpdateAction.tint(0x0026FF),
    TrackerUpdateAction.brightness(15, 15),
    TrackerUpdateAction.billboard(PlatformBillboard.CENTER)
));
tracker.update(TrackerUpdateAction.enchant(true), BonePredicate.name("weapon").notSet());
```

- Brightness takes block light first and sky light second. Use BetterModel's `PlatformBillboard` for the billboard mode. `enchant` controls the item glint and `glow` controls the display outline.
- `previousTint()` restores the previous tint on each bone. Each bone remembers only one value. `togglePart(false)` hides the selected display.
- `composite` runs its actions in order. `perBone` can choose a different action for each visited bone. Return `TrackerUpdateAction.none()` to skip one.

`update` returns void and requests a dirty update if the tree operation reports a change. The lower-level `tryUpdate` returns the traversal result without requesting a flush. Neither guarantees immediate delivery to viewers.

## Select a variation in 3.9.0

Suppose the model declares `skin:summer.png`, `skin:winter.png` and `eyes:blue.png`. The importer strips each extension and splits the name at the first colon. Here, summer and winter belong to the skin group. A plain `body.png` stays in the default namespace and creates no selectable slot. Selectors refer to imported model textures.

```java
var winter = TextureIdentifier.of("skin:winter");
boolean available = tracker.renderer().textures().stream()
    .anyMatch(texture -> texture.namespace().equals(winter.namespace())
        && texture.path().equals(winter.path()));
if (!available) return;
tracker.update(TrackerUpdateAction.texture(winter));
tracker.update(
    TrackerUpdateAction.texture(TextureIdentifier.of("eyes:blue")),
    BonePredicate.name("head").withChildren()
);
```

Compare `namespace()` and `path()` when matching a selector. An imported identifier may include a `parent()` for pack naming, so record equality can fail even when the group and choice match. The `textures()` set also includes unqualified entries. A texture listed here may appear on only some bones.

The [indexer](../../api/src/main/java/kr/toxicity/model/api/texture/TextureIndexer.java) maps a group to a slot and a path to a value. A missing group returns `null` from `index` and a missing path returns `-1` from `Index.value`. Either way, the slot stays unchanged. Each rendered bone stores its own selection, which applies to all viewers of that tracker.

## Shuffle or reset

```java
var coat = BonePredicate.name("coat").withChildren();
tracker.update(TrackerUpdateAction.updateTexture(TextureUpdateCommand.SHUFFLE), coat);
```

`SHUFFLE` picks a random value for every slot on each selected bone. It can pick the same value again. Choose a named variant if the outfit needs to match across bones.

To reset every bone, omit the bone predicate and use the reset command.

```java
tracker.update(TrackerUpdateAction.updateTexture(TextureUpdateCommand.INIT));
```

`INIT` sets every slot to index zero. It doesn't remember the last random choice. Neither command imports images or rebuilds the resource pack.

See [TrackerUpdateAction](../../api/src/main/java/kr/toxicity/model/api/tracker/TrackerUpdateAction.java), [TextureUpdateCommandTest](../../api/src/test/java/kr/toxicity/model/api/texture/TextureUpdateCommandTest.java), [variation dispatch tests](../../api/src/test/java/kr/toxicity/model/api/data/blueprint/BlueprintVariationDispatchTest.java) and the [timeline equivalents](extensions.md#add-a-timeline-action).

---

[Previous](bones.md) · [API index](README.md) · [Next](interactions.md)
