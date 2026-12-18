/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.event.hitbox;

import kr.toxicity.model.api.nms.HitBox;

/**
 * Triggered when a hitbox is removed.
 *
 * @param hitBox removed hitbox
 * @since 2.1.0
 */
public record HitBoxRemoveEvent(HitBox hitBox) implements HitBoxEvent {

    /**
     * Returns the removed hitbox.
     *
     * @return removed hitbox
     * @since 2.1.0
     */
    @Override
    public HitBox getHitBox() {
        return hitBox;
    }
}
