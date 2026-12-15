/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.platform;

import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Defines the display context for an item model.
 * <pre>{@code
 * var contexts = Set.of(PlatformItemTransform.FIXED, PlatformItemTransform.HEAD);
 * }</pre>
 *
 * @since 2.0.0
 */
public enum PlatformItemTransform {
    // Platform adapters use the ordinal as Minecraft's item display context ID.
    /**
     * No specific transform. This context has no entry in the model's display object.
     * @since 2.0.0
     */
    NONE,
    /**
     * Displayed in the left hand in third-person view.
     * @since 2.0.0
     */
    THIRDPERSON_LEFTHAND,
    /**
     * Displayed in the right hand in third-person view.
     * @since 2.0.0
     */
    THIRDPERSON_RIGHTHAND,
    /**
     * Displayed in the left hand in first-person view.
     * @since 2.0.0
     */
    FIRSTPERSON_LEFTHAND,
    /**
     * Displayed in the right hand in first-person view.
     * @since 2.0.0
     */
    FIRSTPERSON_RIGHTHAND,
    /**
     * Displayed on the head (e.g., helmet).
     * @since 2.0.0
     */
    HEAD,
    /**
     * Displayed in a GUI slot.
     * @since 2.0.0
     */
    GUI,
    /**
     * Displayed on the ground as an item entity.
     * @since 2.0.0
     */
    GROUND,
    /**
     * Displayed in an item frame.
     * @since 2.0.0
     */
    FIXED,
    /**
     * Displayed on a shelf since Minecraft 1.21.9.
     * @since 3.9.0
     */
    ON_SHELF;

    private final @NotNull String key = name().toLowerCase(Locale.ROOT);

    /**
     * Selects model display transforms by their Minecraft keys, excluding {@link #NONE}.
     * <pre>{@code
     * var contexts = PlatformItemTransform.from("fixed"::equals);
     * }</pre>
     *
     * @param enabled tests whether a display key is enabled
     * @return a new set of enabled transforms
     * @since 3.9.0
     */
    public static @NotNull Set<PlatformItemTransform> from(@NotNull Predicate<String> enabled) {
        var contexts = EnumSet.noneOf(PlatformItemTransform.class);
        for (var context : values()) {
            if (context != NONE && enabled.test(context.key)) contexts.add(context);
        }
        return contexts;
    }

    /**
     * Returns the serialized Minecraft context name. Only transforms other than
     * {@link #NONE} can appear under the item model's {@code display} object.
     * <pre>{@code
     * String key = PlatformItemTransform.FIRSTPERSON_LEFTHAND.key();
     * }</pre>
     *
     * @return the lowercase context name
     * @since 3.9.0
     */
    public @NotNull String key() {
        return key;
    }
}
