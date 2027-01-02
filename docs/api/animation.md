# Animation

[API index](README.md) · [Find a tracker](trackers.md#find-an-existing-tracker)

## Inspect a clip without spawning it

```java
var duration = BetterModel.limb("steve")
    .flatMap(renderer -> renderer.animation("roll"))
    .map(BlueprintAnimation::second);
```

Keep the `Optional<Float>` to distinguish a missing clip from one with zero duration. `second()` returns the clip's original length in seconds, before any speed adjustment. The `length()` alias is deprecated in 3.9.0.

| Value | Unit and meaning |
| --- | --- |
| `Timed.second()` | Source time or interval, in seconds. Replaces `time()`. |
| `Timed.tick()` | Whole Minecraft ticks at 20 ticks per second. |
| `Timed.tickTime()` | Duration in seconds after rounding to whole ticks. For example, 0.08 seconds rounds to 2 ticks, or 0.1 seconds. |
| `AnimationModifier.start` and `end` | Transition lengths in ticks. Defaults are 1 and 0. |
| `speed` | Playback multiplier. The default is 1. A speed of 2 halves ordinary intervals before rounding. |

BetterModel rounds each frame interval separately with `Math.round(intervalTicks / speed)`. Speed leaves the start and end transitions unchanged. Even with a zero delay, each state tick advances at most one frame. You can't predict exactly when the callback will run from the clip length alone. See [AnimationStateHandlerTest](../../api/src/test/java/kr/toxicity/model/api/animation/AnimationStateHandlerTest.java).

## Play once and handle removal

Several bones on a `Tracker tracker` can finish the same clip. To report only the first one, guard the callback with an atomic flag.

```java
var reported = new AtomicBoolean();
boolean started = tracker.animate("attack_pose", AnimationModifier.DEFAULT_WITH_PLAY_ONCE, () -> {
    if (reported.compareAndSet(false, true)) {
        System.out.println("First attack track finished");
    }
});
if (!started) return;
```

`animate(name)` uses the clip's default loop mode and returns `false` if the clip is missing. A successful call matched a script or bone track. It doesn't guarantee a visible frame.

Each bone iterator can trigger the removal callback when it runs out of frames. A script alone never invokes it. An explicit stop removes the entry directly, and replacing the animation or closing the tracker can also bypass the callback.

Keep cleanup independent of the callback. Avoid modifying the same animation collection inside it. See [scheduling](events.md#choose-a-scheduler).

- `PLAY_ONCE` plays through the frames once. A positive `end` adds a transition toward the frame captured at registration.
- `LOOP` repeats. `HOLD_ON_LAST` keeps the last frame. Explicitly stop either with `tracker.stopAnimation("pose")` when finished.

## Animate for one viewer

Use an adapted `PlatformPlayer viewer`. The viewer must already be able to see the tracker.

```java
if (!tracker.isSpawned(viewer) || tracker.isHide(viewer)) return;
var wave = AnimationModifier.builder()
    .player(viewer)
    .type(AnimationIterator.Type.PLAY_ONCE)
    .start(2)
    .end(3)
    .priority(10)
    .speed(1.5F)
    .build();
boolean accepted = tracker.animate("wave", wave);
```

Pass a null player for global playback. Specifying a player creates bone state for that UUID and gives the viewer a separate stream of transforms. Bones without state for that viewer fall back to the global pose. Per-player playback neither spawns the tracker nor gives the viewer separate server-side hitboxes.

Stop the wave early with `tracker.stopAnimation(BonePredicate.TRUE, "wave", viewer)`. If global and private playback must stay independent, give the clips distinct names. The stop operation also checks the shared script by name and can fall back to global bone state when the viewer has none.

When the viewer's channel is available, the [ticker](../../api/src/main/java/kr/toxicity/model/api/tracker/TrackerAnimationTicker.java) triggers `PlayerPerAnimationStartEvent` on entry to per-player playback and `PlayerPerAnimationEndEvent` on exit. These events don't signal the end of each clip.

## Resolve overlapping poses

Each bone selects the eligible track with the highest numeric priority. The most recently added track wins a tie. Adding a track with the same name replaces the old entry. A predicate can rule out a track the next time the state selects a frame.

When a higher-priority hold ends, a lower-priority loop may restart. Don't assume it will resume at the interrupted frame.

```java
var salute = AnimationModifier.builder()
    .type(AnimationIterator.Type.HOLD_ON_LAST)
    .priority(5)
    .override(true)
    .build();
tracker.animate("salute", salute);
```

To salute while walking, put the salute keyframes on the arm branch. The `override` flag defaults to the clip's setting.

- With `override(true)`, a bone without a track is skipped until an ancestor matches. Descendants of a match can still get empty tracks. Unmatched sibling branches can keep walking.
- With `override(false)`, missing tracks can receive empty iterators throughout the tree and take priority over existing motion.
- In this revision, [BlueprintAnimation](../../api/src/main/java/kr/toxicity/model/api/data/blueprint/BlueprintAnimation.java) suppresses the clip script for per-player playback or effective override. Account for this when using [timeline actions](extensions.md#add-a-timeline-action).

Blockbench's `blend_weight` scales the clip's keyframe values during evaluation. It accepts a number or an expression and defaults to 1. In the [weight test](../../api/src/test/java/kr/toxicity/model/api/data/ModelAssetTest.java), a weight of 0.5 turns a 120-degree X rotation into 60 degrees. The weight doesn't mix competing clips. Transition settings control how the pose interpolates between frames.

`modifier.toBuilder()` resets priority to zero, so set it again when copying a modifier. `mergeNotDefault` preserves the receiving builder's priority.

`tracker.replace(target, replacement, modifier)` keeps the target key and its place in the priority order. Its return value alone doesn't tell you whether the target existed.

See [AnimationModifier](../../api/src/main/java/kr/toxicity/model/api/animation/AnimationModifier.java) and [PriorityMapTest](../../api/src/test/java/kr/toxicity/model/api/util/collection/PriorityMapTest.java).

---

[Previous](trackers.md) · [API index](README.md) · [Next](bones.md)
