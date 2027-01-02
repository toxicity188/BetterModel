# Events, scheduling and threading

[API index](README.md) · [Reload extensions](extensions.md)

## Subscribe and unsubscribe

The shared bus uses `ModelEventApplication owner` to check whether your integration is active. Subscribe while `isEnabled()` returns true and keep the returned `ModelEventListener`.

```java
var listener = BetterModel.eventBus().subscribe(owner, CloseTrackerEvent.class, event -> {
    System.out.println(event.tracker().name() + " closed with " + event.reason());
});
```

Call `listener.unregister()` during teardown, outside event dispatch. If the owner is disabled when you subscribe, you get `ModelEventListener.NONE`.

The bus checks owners again during dispatch. If a handler throws, the bus can drop all of that owner's listeners for the event class. Avoid registering or unregistering listeners on the same bus inside a handler. The bus holds a read lock while the handler runs.

On Bukkit, `BetterModelBukkit.platform().eventBus()` also accepts a `Plugin plugin`. This example filters animation updates for one model using a thread-safe `Set<UUID> allowed`.

```java
var filter = BetterModelBukkit.platform().eventBus()
    .subscribe(plugin, CreateEntityTrackerEvent.class, event -> {
        var model = event.tracker();
        if (!model.name().equals("demon_knight")) return;
        model.getPipeline().addViewFilter(channel -> allowed.contains(channel.uuid()));
    });
```

In 3.9.0, pass a channel predicate to `addViewFilter`. The older `viewFilter(Predicate<PlatformPlayer>)` overload is deprecated for removal. The ticker combines filters with logical AND and checks them as it processes viewers. Read cached data in the predicate to avoid native player calls.

Unregistering the listener stops it from adding filters to new trackers. Existing trackers keep their filters.

A view filter alone can't guarantee that a model stays hidden. To control who receives the initial spawn, use `EntityTracker.spawnCondition` or cancel `ModelSpawnAtPlayerEvent`. For an already spawned model, call `hide(viewer)`. Check gameplay permissions separately.

## Dispatch and cancellation

- Subscribe to the exact event class used by the caller. A subscription to `ModelEvent.class` is not a wildcard. Avoid relying on listener order.
- `BetterModel.eventBus().call(event)` returns `SUCCESS`, `FAIL` or `NO_EVENT_HANDLER`. The shorthand `event.call()` returns the result's `triggered()` flag. It returns true on success or when there are no handlers, and false if a handler cancels a cancellable event.
- The bus may never invoke the supplier passed to `call(eventClass, supplier)`. Keep required side effects out of it.
- On Bukkit, the bridge exposes `BetterModelBukkitEvent`. Its `as(EventType.class)` method can return null. The bridge marks the event asynchronous when dispatch runs off the Bukkit primary thread.
- The bus runs handlers in the caller's context. It doesn't automatically switch to the main thread. Cancel an event before returning from the handler. Scheduled work runs too late to cancel it.

## Where handlers run

| Event | Execution context |
| --- | --- |
| `CreateEntityTrackerEvent`, `CreateDummyTrackerEvent` | Called during construction after the initializer. A new entity tracker may not yet be in its registry. |
| `CloseTrackerEvent` | Runs on the thread that closes the tracker, before scheduler shutdown and pipeline despawn. Animation work can trigger a close. |
| `PlayerPerAnimationStartEvent`, `PlayerPerAnimationEndEvent` | Fire when the first state for a viewer is added or the last one is removed, provided the player channel is available. |
| `PluginStartReloadEvent`, `ModelAssetsEvent`, `ModelImportedEvent`, `PluginEndReloadEvent` | Reload processing. Finish collection changes during the callback. File imports can run in parallel. |
| `CreatePlayerSkinEvent` | Profile completion on a cache miss. A future continuation can run inline or on a worker. |
| `AnimationSignalEvent` | The built-in signal script dispatches once per player in the pipeline. Do not assume the player owns the model. |

See the [shared bus](../../core/src/main/kotlin/kr/toxicity/model/BetterModelEventBusImpl.kt) and [Bukkit bridge](../../core/bukkit-core/src/main/kotlin/kr/toxicity/model/bukkit/BukkitModelEventBusImpl.kt).

## Choose a scheduler

**World or entity access.** Use `PlatformEntity.task` or `PlatformLocation.task` to request the appropriate platform context. Their `taskLater` overloads take delays in ticks. Scheduling can return `null`. When the task runs, check the target and tracker again, especially after movement, disconnect or reload.

```java
var task = target.taskLater(20, () -> {
    if (tracker.isClosed()) return;
    tracker.update(TrackerUpdateAction.previousTint());
});
if (task == null) return;
```

By default, an entity delegates scheduling to its location. That location won't follow the entity if it moves. Paper uses the region scheduler, Bukkit schedules a server task and Fabric queues synchronized work for level ticks. Follow the platform's entity ownership rules.

**Background work.** For an independent thread-safe `Runnable work`, use the platform scheduler. Retain its `ModelTask` and call `cancel()` when finished.

```java
var background = BetterModel.platform().scheduler().asyncTaskTimer(1, 20, work);
```

`asyncTaskLater` and `asyncTaskTimer` accept ticks. Paper and Fabric convert asynchronous delays to milliseconds using 50 ms per tick. Server tick progress and wall time can diverge.

**Tracker work.** Queue work for the next tracker tick with `tracker.task(work)` or register a recurring handler with `tracker.tick(handler)`. For a longer interval, pass a positive period in tracker frames to `tracker.schedule(20, handler)`. The deprecated two-argument `tick` overload delegates to this method. Frame zero can run immediately.

On the first spawn, the tracker ticks once inline. A scheduled executor then targets 50 ms intervals. Playback calls can also advance animation inline. Calling `pause(true)` pauses animation and scripts while other tick handlers can still run.

With no viewers, the scheduler normally stops. Queued work may have to wait until ticking resumes. Never rely on the tracker queue for server-thread access or as your only cleanup path.

See [Tracker](../../api/src/main/java/kr/toxicity/model/api/tracker/Tracker.java), [ModelScheduler](../../api/src/main/java/kr/toxicity/model/api/scheduler/ModelScheduler.java) and [PlatformRegionHolder](../../api/src/main/java/kr/toxicity/model/api/platform/PlatformRegionHolder.java).

---

[Previous](players.md) · [API index](README.md) · [Next](extensions.md)
