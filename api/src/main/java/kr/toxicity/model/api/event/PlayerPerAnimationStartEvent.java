/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.event;

import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.tracker.Tracker;

/**
 * Triggered when a per-player animation sequence starts.
 * <p>
 * This event signifies that a specific animation is beginning to play for only one player.
 * </p>
 *
 * @param tracker the tracker playing the animation
 * @param player the player viewing the animation
 * @since 2.0.0
 */
public record PlayerPerAnimationStartEvent(
    Tracker tracker,
    PlatformPlayer player
) implements ModelEvent {
}
