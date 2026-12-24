# Hitboxes, mounts and nametags

[API index](README.md) · [Tracker lifecycle](trackers.md#choose-a-lifetime)

## Handle a click

An `EntityTracker tracker` schedules default hitbox creation through the entity's task context. The hitboxes may still be missing when the tracker creation event fires.

A bone qualifies for a default hitbox if it meets any of these conditions.

- Its name is `hitbox`.
- It has the `HITBOX` tag (`b` or `ob`).
- It comes from a bounding box.
- Its controller allows mounting.

```java
tracker.listenHitBox(HitBoxInteractAtEvent.class, event -> {
    HitBox box = event.getHitBox();
    PlatformEntity source = box.source();
    if (!source.uuid().equals(tracker.registry().uuid())) return;
    if (box.groupName().name().equals("shield")) {
        event.setCancelled(true);
    }
});
```

Get the `kr.toxicity.model.api.nms.HitBox` from the event. Its source is a `PlatformEntity`. Don't cast a native Bukkit entity to the hitbox interface. `box.registry()` looks up the active registry by source UUID and returns an optional. `box.positionSource()` gives you the bone.

`listenHitBox` covers both current and future hitboxes on the tracker. Local handlers run before the model event bus receives the event. Cancel an interaction or adjust `HitBoxDamagedEvent` before the callback returns so the caller sees the change. Make world changes in the appropriate [execution context](events.md).

## Find or create

- To inspect existing hitboxes, use `tracker.getPipeline().hitboxes()` or, for a single bone, `bone.getHitBox()`. The single-bone lookup can return null.
- `tracker.hitbox(null, predicate)` can create a hitbox on a matching bone and can still return null. The first argument supplies an optional listener for a new hitbox.
- `tracker.createHitBox(listener, predicate)` tries to create hitboxes on matching bones and can replace existing ones. Use `listenHitBox` if you only need the events.
- `tracker.registry().hitBoxes()` and `mountedHitBox()` expose unmodifiable live views across trackers on the entity. The mount map is keyed by rider UUID.

## Mount a passenger

A `p_saddle` bone has the `SEAT` tag and uses the configured default controller. A `sp_saddle` bone has the `SUB_SEAT` tag and uses `MountControllers.NONE`, so its passenger can't steer. Other bones start with `INVALID`.

Once the seat exists, run this on the appropriate entity thread with a `PlatformPlayer viewer` as the rider.

```java
var seat = tracker.bone(BonePredicate.tag(BoneTags.SEAT));
if (seat == null) return;
var box = seat.getHitBox();
if (box == null || !box.mountController().canMount() || box.hasMountDriver()) return;
box.mount(viewer);
```

`mount` returns void. Observe `MountModelEvent` and `DismountModelEvent` or inspect the mount map to track changes. To change movement, assign a controller such as `box.mountController(MountControllers.WALK)` or customize a controller with `modifier().canJump(false).build()`. Use `box.dismount(viewer)` for that rider or `box.dismountAll()` for the whole seat.

## Label a bone

Default nametags display the source entity's custom name. `ptag` sets the always-visible flag, `mtag` clears it and `tag` enables it only for a player source. For a custom label, choose an untagged bone such as `title`.

```java
boolean created = tracker.createNametag(BonePredicate.name("title").notSet(), (bone, label) -> {
    label.component(Component.text("Quartermaster"));
    label.alwaysVisible(true);
});
```

Use Adventure's `Component` for the text. Creation skips bones that already have a nametag. If you need to change the text later, keep the `ModelNametag` only as long as its tracker lives. The tracker sends and removes the label.

See [EntityTracker](../../api/src/main/java/kr/toxicity/model/api/tracker/EntityTracker.java), [HitBox](../../api/src/main/java/kr/toxicity/model/api/nms/HitBox.java), [MountControllers](../../api/src/main/java/kr/toxicity/model/api/mount/MountControllers.java) and [RendererGroup](../../api/src/main/java/kr/toxicity/model/api/data/renderer/RendererGroup.java).

---

[Previous](visuals.md) · [API index](README.md) · [Next](players.md)
