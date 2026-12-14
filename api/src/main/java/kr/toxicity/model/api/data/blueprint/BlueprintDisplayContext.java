/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * An item model display transform that can receive a legacy model rotation.
 * <pre>{@code
 * var contexts = Set.of(BlueprintDisplayContext.FIXED, BlueprintDisplayContext.HEAD);
 * }</pre>
 *
 * @since 3.9.0
 */
@RequiredArgsConstructor
public enum BlueprintDisplayContext {
    /**
     * Item frames and fixed item displays.
     */
    FIXED("fixed"),
    /**
     * Items worn on the head.
     */
    HEAD("head"),
    /**
     * Inventory slots.
     */
    GUI("gui"),
    /**
     * Dropped items.
     */
    GROUND("ground"),
    /**
     * First-person left hand.
     */
    FIRST_PERSON_LEFT_HAND("firstperson_lefthand"),
    /**
     * First-person right hand.
     */
    FIRST_PERSON_RIGHT_HAND("firstperson_righthand"),
    /**
     * Third-person left hand.
     */
    THIRD_PERSON_LEFT_HAND("thirdperson_lefthand"),
    /**
     * Third-person right hand.
     */
    THIRD_PERSON_RIGHT_HAND("thirdperson_righthand"),
    /**
     * Items on shelves since Minecraft 1.21.9.
     */
    ON_SHELF("on_shelf");

    private final @NotNull String key;

    /**
     * Selects display contexts by their Minecraft keys.
     * <pre>{@code
     * var contexts = BlueprintDisplayContext.from("fixed"::equals);
     * }</pre>
     *
     * @param enabled tests whether a display key is enabled
     * @return a new set of enabled contexts
     * @since 3.9.0
     */
    public static @NotNull Set<BlueprintDisplayContext> from(@NotNull Predicate<String> enabled) {
        var contexts = EnumSet.noneOf(BlueprintDisplayContext.class);
        for (var context : values()) {
            if (enabled.test(context.key)) contexts.add(context);
        }
        return contexts;
    }

    /**
     * Returns the key under the item model's {@code display} object.
     * <pre>{@code
     * String key = BlueprintDisplayContext.FIRST_PERSON_LEFT_HAND.key();
     * }</pre>
     *
     * @return the Minecraft JSON key
     * @since 3.9.0
     */
    public @NotNull String key() {
        return key;
    }
}
