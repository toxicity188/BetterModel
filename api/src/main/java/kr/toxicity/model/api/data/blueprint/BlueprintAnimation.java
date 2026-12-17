/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.animation.AnimationProgress;
import kr.toxicity.model.api.animation.TimedStorage;
import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.script.BlueprintScript;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Represents a complete, processed animation for a model.
 * <p>
 * This record contains all the necessary data to play an animation, including keyframes for each bone,
 * loop settings, and associated scripts.
 * </p>
 *
 * @param name the name of the animation
 * @param loop the default loop mode
 * @param second the length of the animation in seconds
 * @param override whether this animation overrides others
 * @param animator a map of animators for each bone (retained by reference)
 * @param script the script associated with this animation, if any
 * @param emptyAnimator a list of empty movements, used as a fallback or for initialization
 * @since 1.15.2
 */
public record BlueprintAnimation(
    String name,
    AnimationIterator.Type loop,
    float second,
    boolean override,
    Map<BoneName, BlueprintAnimator> animator,
    @Nullable BlueprintScript script,
    TimedStorage<AnimationProgress> emptyAnimator
) {

    /**
     * Returns the original animation duration before playback speed is applied.
     *
     * @return the playback duration in seconds
     * @deprecated Use {@link #second()}.
     */
    @Deprecated(since = "3.9.0")
    @Contract(pure = true)
    public float length() {
        return second;
    }

    /**
     * Retrieves the script for this animation, considering the provided modifier.
     * <p>
     * Per-player playback and effective override mode both suppress the script.
     * </p>
     *
     * @param modifier the animation modifier
     * @return the script, or {@code null} if absent or suppressed
     * @since 1.15.2
     */
    @Contract(pure = true)
    public @Nullable BlueprintScript script(AnimationModifier modifier) {
        return modifier.override(override) || modifier.player() != null ? null : script;
    }

    /**
     * Creates an iterator for the empty animation sequence.
     *
     * @param type the loop type
     * @return an animation iterator
     * @since 1.15.2
     */
    public AnimationIterator<AnimationProgress> emptyIterator(AnimationIterator.Type type) {
        return type.create(emptyAnimator);
    }
}
