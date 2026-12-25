# Bones and transforms

[API index](README.md) · [Visual updates](visuals.md)

## Choose a bone or a branch

`tracker.bone("right_hand")` searches the flattened bone tree by parsed name, ignoring case. It returns the first match or `null`. For a lookup by full key, including the tag prefix, use `tracker.bone(BoneName.of("h_head"))`.

`BoneName.of` lowercases the raw name and parses leading tags separated by underscores. For `h_head`, `name()` returns `head` and `rawName()` returns `h_head`. Use `tracker.bone(predicate)` to find the first bone that meets a custom condition.

```java
var weapon = BonePredicate.name("weapon").withChildren();
tracker.update(TrackerUpdateAction.enchant(true), weapon);
var head = tracker.bone(BonePredicate.tag(BoneTags.HEAD));
if (head == null) return;
```

`BonePredicate.name` and `tag` return builders that also work as ordinary predicates. `tag(a, b)` matches either tag. Choose a child policy explicitly for a tree operation.

| Child policy | What happens when the operation succeeds on a parent |
| --- | --- |
| `notSet()` | Test the same condition again on each child. This is also how `tracker.update` wraps a plain predicate. |
| `withChildren()` | Accept the descendant branch. |
| `withoutChildren()` | Skip the descendant branch. |

The child policy depends on whether the operation succeeded on the parent. For example, a bone can match by name but have no display to update. If the update fails, the children still use the original predicate. Flat searches never expand into a subtree.

## Apply a transform

The built-in importer maps 16 model units to one block. The file format determines how it maps the animation axes. For example, a position keyframe of `(8, 0, 0)` becomes `(-0.5, 0, 0)` in Blockbench 5 and `(0.5, 0, 0)` in the legacy format. The [importer's axis mappings](../../api/src/main/java/kr/toxicity/model/api/data/raw/ModelMeta.java) are internal. Runtime positions already include this conversion.

Register each modifier once per instance. Modifiers compose in registration order, so registering one every tick keeps adding it to the chain.

```java
var hand = BonePredicate.name("right_hand").notSet();
var pipeline = tracker.getPipeline();
pipeline.addPositionModifier(hand, offset -> offset.add(0F, 0.125F, 0F));
pipeline.addLocalRotModifier(hand, rotation -> rotation.rotateZ((float) Math.toRadians(15)));
```

The position modifier receives a working offset. The engine multiplies the bone rotation by the local modifier on the right. It applies the rotation registered with `addGlobalRotModifier` on the left of the accumulated rotation. Return the resulting JOML value without retaining the engine's working objects.

JOML rotation methods take radians. `ModelRotation(x, y)` stores pitch and yaw in degrees and exposes `radianX()` and `radianY()`. `worldRotation()` interpolates the bone's raw Euler angles in degrees, separate from the model's pitch and yaw.

## Sample a world point

`rootPosition()` gives the root group's position in model space. Both `worldPosition()` and `hitBoxPosition()` return **offsets from the tracker origin** in blocks. Add the tracker location once to get a world coordinate. For a dummy, use its own origin even if an entity is nearby.

```java
var hand = tracker.bone("right_hand");
if (hand == null) return;
var offset = hand.worldPosition();
PlatformLocation point = tracker.location().add(offset.x, offset.y, offset.z);
```

To sample the tip `0.25` blocks along a bone's local Z axis for a specific viewer, supply a `BonePosition`. Its arguments are the global offset, local offset and nullable state UUID, in that order.

```java
var tip = tracker.bone("sword_point");
if (tip == null) return;
var sample = new BonePosition(new Vector3f(), new Vector3f(0F, 0F, 0.25F), viewer.uuid());
var offset = tip.worldPosition(sample);
```

BetterModel applies the local offset before bone rotation and scale. It adds the global offset afterward, before root translation, model scale, pitch and yaw. A null UUID or missing viewer state selects the global pose. `hitBoxPosition()` uses the group's hitbox offset.

## Reuse scratch storage

[BoneMovement](../../api/src/main/java/kr/toxicity/model/api/bone/BoneMovement.java) is a record, but its vectors and quaternion are mutable. The default constructor creates an identity transform. `set(source)` copies the component values into the receiver. `lerp(to, alpha, dest)` writes to `dest` and returns it. Use a separate destination to preserve both inputs.

When sampling [AnimationProgress](../../api/src/main/java/kr/toxicity/model/api/animation/AnimationProgress.java) keyframes, pass the base pose as `movement` and reuse a separate `dest` in `frame.animate(context, movement, dest)`. The method returns `dest`. To keep a pose, copy it with `new BoneMovement().set(dest)` before evaluating the next frame.

If you sample a bone repeatedly, pass the same scratch object to each call as long as the calls don't overlap.

```java
static float distanceToHitbox(RenderedBone bone, BoneMovement scratch) {
    var pivot = new Vector3f(bone.worldPosition(scratch));
    var center = bone.hitBoxPosition(scratch);
    return pivot.distance(center);
}
```

Both calls overwrite `scratch` and return its position vector. Without the copy, the second call would overwrite the pivot and you'd compare the vector with itself. To avoid allocating a vector, save the first point's coordinates as primitives.

Never share scratch storage across concurrent or nested calls. Overloads without a cache allocate their own movement. Copy other borrowed values such as `rootPosition()` before mutating them.

See [RenderedBone](../../api/src/main/java/kr/toxicity/model/api/bone/RenderedBone.java), [BonePredicate](../../api/src/main/java/kr/toxicity/model/api/util/function/BonePredicate.java) and [RenderPipeline](../../api/src/main/java/kr/toxicity/model/api/data/renderer/RenderPipeline.java).

---

[Previous](animation.md) · [API index](README.md) · [Next](visuals.md)
