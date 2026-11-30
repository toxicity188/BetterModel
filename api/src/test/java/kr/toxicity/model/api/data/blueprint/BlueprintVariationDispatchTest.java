/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonNull;
import it.unimi.dsi.fastutil.ints.IntList;
import kr.toxicity.model.api.data.blueprint.BlueprintVariationDispatch.VarianceJson;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BlueprintVariationDispatchTest {
    private final VarianceJson sword = new VarianceJson("weapon", "sword", _ -> JsonNull.INSTANCE);
    private final VarianceJson axe = new VarianceJson("weapon", "axe", _ -> JsonNull.INSTANCE);

    @Test
    void groupsByPrefixAndSortsSiblingThresholds() {
        var models = new LinkedHashMap<IntList, Collection<VarianceJson>>();
        models.put(IntList.of(200, 1), List.of(axe));
        models.put(IntList.of(100, 2), List.of(axe));
        models.put(IntList.of(100, 1), List.of(sword, axe));
        models.put(IntList.of(100, 3), List.of());
        models.put(IntList.of(300, 1), List.of());

        var dispatch = BlueprintVariationDispatch.parse(2, models);
        assertEquals(new BlueprintVariationDispatch.Range(0, 0, List.of(
            new BlueprintVariationDispatch.Range(1, 100, List.of(
                new BlueprintVariationDispatch.Value(1, List.of(sword, axe)),
                new BlueprintVariationDispatch.Value(2, List.of(axe)))),
            new BlueprintVariationDispatch.Range(1, 200, List.of(
                new BlueprintVariationDispatch.Value(1, List.of(axe))))
        )), dispatch);
        assertEquals(List.of(sword, axe, axe, axe), dispatch.jsons().toList());
    }

    @Test
    void handlesEmptyDimensionsAndRejectsInvalidSizes() {
        assertEquals(new BlueprintVariationDispatch.Value(0, List.of(sword)),
            BlueprintVariationDispatch.parse(0, Map.of(IntList.of(), List.of(sword))));
        assertEquals(new BlueprintVariationDispatch.Range(0, 0, List.of()),
            BlueprintVariationDispatch.parse(2, Map.of()));
        assertThrows(IllegalArgumentException.class, () -> BlueprintVariationDispatch.parse(-1, Map.of()));
        assertThrows(IllegalArgumentException.class,
            () -> BlueprintVariationDispatch.parse(1, Map.of(IntList.of(1, 2), List.of(sword))));
    }
}
