/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.armor;

import kr.toxicity.model.api.event.ModelEventApplication;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ArmorItemProviderTest {
    @Test
    void factoriesPreserveTheWrappedProvidersLifetime() {
        var enabled = new AtomicBoolean(true);
        var active = new AtomicBoolean(true);
        ModelEventApplication owner = active::get;
        ArmorItemProvider hats = (_, slot) -> slot == EquipmentSlot.HEAD ? ArmorItem.EMPTY : null;
        var provider = ArmorItemProvider.of(enabled::get, hats);
        var owned = ArmorItemProvider.ofApplication(owner, provider);

        assertTrue(hats.isEnabled());
        assertTrue(owned.isEnabled());
        enabled.set(false);
        assertFalse(owned.isEnabled());
        enabled.set(true);
        active.set(false);
        assertTrue(provider.isEnabled());
        assertFalse(owned.isEnabled());
    }
}
