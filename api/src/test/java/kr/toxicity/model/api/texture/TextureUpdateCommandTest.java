/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.texture;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import it.unimi.dsi.fastutil.ints.IntList;
import kr.toxicity.model.api.tracker.TrackerUpdateAction;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TextureUpdateCommandTest {
    @Test
    void trackerCommandsUpdateEveryTextureSlot() {
        var slots = new FloatArrayList(FloatList.of(-1F, -1F));
        var data = new TextureModelData(slots, IntList.of(1, 3), (_, _) -> false);

        data.update(TrackerUpdateAction.updateTexture(TextureUpdateCommand.SHUFFLE).command());
        assertEquals(0F, slots.getFloat(0));
        assertTrue(FloatList.of(0F, 1F, 2F).contains(slots.getFloat(1)));

        slots.set(1, 2F);
        data.update(TrackerUpdateAction.updateTexture(TextureUpdateCommand.INIT).command());
        assertEquals(FloatList.of(0F, 0F), slots);
    }
}
