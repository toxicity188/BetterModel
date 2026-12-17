/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.script;

import kr.toxicity.model.api.animation.AnimationIterator;
import kr.toxicity.model.api.animation.AnimationModifier;
import kr.toxicity.model.api.animation.TimedStorage;
import kr.toxicity.model.api.data.raw.ModelAnimation;
import org.jetbrains.annotations.ApiStatus;

import java.util.List;

/**
 * A script data of blueprint.
 * @param name script name
 * @param type type
 * @param second original duration in seconds
 * @param scripts scripts
 */
@ApiStatus.Internal
public record BlueprintScript(
    String name,
    AnimationIterator.Type type,
    float second,
    List<TimeScript> scripts
) {

    /**
     * Creates empty script
     * @param animation animation
     * @return empty script
     */
    public static BlueprintScript fromEmpty(ModelAnimation animation) {
        return new BlueprintScript(
            animation.name(),
            animation.loop(),
            animation.second(),
            List.of(TimeScript.EMPTY, TimeScript.afterSeconds(animation.second(), AnimationScript.EMPTY))
        );
    }

    /**
     * Creates animation iterator of this script
     * @param modifier modifier
     * @return animation iterator
     */
    public AnimationIterator<TimeScript> iterator(AnimationModifier modifier) {
        return modifier.type(type).create(TimedStorage.listOf(scripts));
    }
}
