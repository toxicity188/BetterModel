/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.animation;

import kr.toxicity.model.api.util.collection.PriorityMap;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * Tracks the previous and current frames of the active animation.
 * The transition callback receives a null previous frame on entry and a null target on exit.
 *
 * @param <T> timed value
 */
@RequiredArgsConstructor
@ApiStatus.Internal
public final class AnimationStateHandler<T extends Timed> {

    private final T initialValue;
    private final BiConsumer<@Nullable T, @Nullable T> setConsumer;

    private final PriorityMap<String, TreeIterator> animators = new PriorityMap<>();

    private volatile boolean forceUpdate;

    @Getter
    private int delayTicks;
    private volatile @Nullable TreeIterator currentIterator = null;
    private volatile @Nullable T beforeKeyframe = null, afterKeyframe = null;

    /**
     * Checks this keyframe has been finished
     * @return finished
     */
    public boolean keyframeFinished() {
        return delayTicks <= 0;
    }

    /**
     * Returns the previous keyframe.
     * @return the frame, or {@code null} if unavailable
     */
    public @Nullable T beforeKeyframe() {
        return beforeKeyframe;
    }

    /**
     * Returns the target keyframe.
     * @return the frame, or {@code null} if unavailable
     */
    public @Nullable T afterKeyframe() {
        return afterKeyframe;
    }

    /**
     * Returns the previous keyframe.
     * @param defaultValue the fallback when no frame is available
     * @return the frame, or {@code defaultValue} if unavailable
     */
    public T beforeKeyframe(T defaultValue) {
        var value = beforeKeyframe;
        return value != null ? value : defaultValue;
    }

    /**
     * Returns the target keyframe.
     * @param defaultValue the fallback when no frame is available
     * @return the frame, or {@code defaultValue} if unavailable
     */
    public T afterKeyframe(T defaultValue) {
        var value = afterKeyframe;
        return value != null ? value : defaultValue;
    }

    /**
     * Gets running animation
     * @return animation
     */
    public @Nullable RunningAnimation runningAnimation() {
        var iterator = currentIterator;
        return iterator != null ? iterator.animation : null;
    }

    /**
     * Advances playback by one 50 ms Minecraft tick.
     * <pre>{@code
     * boolean shifted = state.tick();
     * }</pre>
     *
     * @return whether the active keyframe changed
     */
    public boolean tick() {
        return tick(() -> {});
    }

    /**
     * Advances playback by one 50 ms Minecraft tick.
     * Checks for a keyframe change when the active keyframe ends or an update is requested.
     * <pre>{@code
     * boolean shifted = state.tick(onEmpty);
     * }</pre>
     *
     * @param ifEmpty the callback to run when no animators are registered
     * @return whether the active keyframe changed
     * @throws NullPointerException if the callback is null and no animators are registered
     */
    public boolean tick(Runnable ifEmpty) {
        delayTicks--;
        if (animators.isEmpty()) {
            ifEmpty.run();
            return false;
        }
        return shouldUpdateAnimation() && updateAnimation();
    }

    /**
     * Gets the progress of current keyframe
     * @return progress
     */
    public float progress() {
        var durationTicks = frameTicks();
        return durationTicks == 0 ? 0 : Math.clamp((float) delayTicks / durationTicks, 0F, 1F);
    }

    private boolean shouldUpdateAnimation() {
        return (afterKeyframe != null && keyframeFinished()) || forceUpdate;
    }

    private boolean updateAnimation() {
        synchronized (animators) {
            var iterator = animators.valueIterator();
            while (iterator.hasNext()) {
                var next = iterator.next();
                if (!next.getAsBoolean()) continue;
                var current = currentIterator;
                if (current == null) {
                    if (updateKeyframe(iterator, next)) {
                        currentIterator = next;
                        return setAfterKeyframe(next.next());
                    }
                } else if (current != next) {
                    if (updateKeyframe(iterator, next)) {
                        current.clear();
                        currentIterator = next;
                        return setAfterKeyframe(next.next());
                    }
                } else if (keyframeFinished()) {
                    if (updateKeyframe(iterator, next)) {
                        return setAfterKeyframe(next.next());
                    }
                } else {
                    return false;
                }
            }
        }
        return setAfterKeyframe(null);
    }

    private boolean updateKeyframe(Iterator<TreeIterator> iterator, TreeIterator next) {
        if (!next.hasNext()) {
            next.removeTask.run();
            iterator.remove();
            return false;
        } else {
            return true;
        }
    }

    private boolean setAfterKeyframe(@Nullable T next) {
        if (afterKeyframe == next) return false;
        setConsumer.accept(
            beforeKeyframe = afterKeyframe,
            afterKeyframe = next
        );
        delayTicks = frameTicks();
        return true;
    }

    /**
     * Adds animation
     * @param name name
     * @param iterator iterator
     * @param modifier modifier
     * @param removeTask remove task
     */
    public void addAnimation(String name, AnimationIterator<T> iterator, AnimationModifier modifier, Runnable removeTask) {
        synchronized (animators) {
            animators.put(name, new TreeIterator(name, iterator, modifier, removeTask), modifier.priority());
            forceUpdate = true;
        }
    }

    /**
     * Replaces animation
     * @param name name
     * @param iterator iterator
     * @param modifier modifier
     */
    public void replaceAnimation(String name, AnimationIterator<T> iterator, AnimationModifier modifier) {
        synchronized (animators) {
            animators.replace(name, v -> new TreeIterator(name, iterator, v.modifier.toBuilder()
                .mergeNotDefault(modifier)
                .build(), v.removeTask));
            forceUpdate = true;
        }
    }

    /**
     * Remove animation
     * @param name name
     * @return success
     */
    public boolean stopAnimation(String name) {
        synchronized (animators) {
            if (animators.remove(name) != null) {
                forceUpdate = true;
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the whole tick duration used for the countdown and display interpolation.
     * <pre>{@code
     * int duration = state.frameTicks();
     * }</pre>
     *
     * @return the scheduled duration in ticks, or zero if inactive
     * @since 3.9.0
     */
    public int frameTicks() {
        var current = currentIterator;
        return current != null && afterKeyframe != null ? current.frameTicks : 0;
    }

    private class TreeIterator implements BooleanSupplier {
        private final RunningAnimation animation;
        private final AnimationIterator<T> iterator;
        private final AnimationModifier modifier;
        private final Runnable removeTask;

        private final T previous;

        private boolean started = false;
        private boolean ended = false;

        private int frameTicks;

        public TreeIterator(String name, AnimationIterator<T> iterator, AnimationModifier modifier, Runnable removeTask) {
            animation = new RunningAnimation(name, iterator.type());
            this.iterator = iterator;
            this.modifier = modifier;
            this.removeTask = removeTask;

            previous = afterKeyframe(initialValue);
        }

        @Override
        public boolean getAsBoolean() {
            return modifier.predicateValue();
        }

        public boolean hasNext() {
            return iterator.hasNext() || (modifier.end() > 0 && !ended);
        }

        public T next() {
            if (!started) {
                started = true;
                frameTicks = modifier.start();
                return iterator.next();
            }
            if (!iterator.hasNext()) {
                ended = true;
                frameTicks = modifier.end();
                return previous;
            }
            var nxt = iterator.next();
            var intervalTicks = nxt.tick();
            var speed = modifier.speedValue();
            // Round each interval independently. The iterator still advances at most once per tick.
            frameTicks = speed == 1F ? intervalTicks : Math.round(intervalTicks / speed);
            return nxt;
        }

        public void clear() {
            iterator.clear();
            started = ended = !iterator.hasNext();
        }
    }
}
