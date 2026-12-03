/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.unimi.dsi.fastutil.Function;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import it.unimi.dsi.fastutil.ints.IntList;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.pack.PackObfuscator;
import kr.toxicity.model.api.util.json.JsonObjectBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Selects child models by the custom model data floats on an item. Each nested
 * {@code range_dispatch} reads one texture group's slot. A leaf can therefore select
 * a model with both {@code skin:winter} and {@code eyes:blue} overrides.
 *
 * @since 3.9.0
 */
public sealed interface BlueprintVariationDispatch {

    /**
     * Builds a dispatch tree from selection vectors in group slot order. Children are
     * sorted by threshold and branches without models are omitted.
     *
     * @param size number of texture group slots
     * @param map generated child models for each selection vector
     * @return dispatch tree with root threshold zero
     * @throws IllegalArgumentException if size is negative or a key has a different length
     * @since 3.9.0
     */
    static @NotNull BlueprintVariationDispatch parse(int size, @NotNull Map<IntList, Collection<VarianceJson>> map) {
        if (size < 0 || map.keySet().stream().anyMatch(key -> key.size() != size)) {
            throw new IllegalArgumentException("Each key must have the specified non-negative size");
        }
        return group(size, 0, 0, map.entrySet());
    }

    /**
     * Generates a child model whose Minecraft {@code parent} supplies the base geometry.
     * The child overrides the numbered texture slots for the selected groups.
     *
     * @param obfuscator pack naming strategy for model files
     * @param modelName base model name before obfuscation
     * @param modelData nonempty selection vector in group slot order
     * @param overrideTextures texture slot names paired with pack resource locations
     * @return descriptor for the child model
     * @throws NegativeArraySizeException if the selection vector is empty
     * @since 3.9.0
     */
    static @NotNull VarianceJson json(@NotNull PackObfuscator obfuscator, @NotNull String modelName, @NotNull IntList modelData, @NotNull Iterable<Map.Entry<String, String>> overrideTextures) {
        var obf = obfuscator.obfuscate(modelName);
        return new VarianceJson(
            obf,
            obfuscator.obfuscate(modelName + "_" + toModelName(modelData)),
            namespace -> JsonObjectBuilder.builder()
                .property("parent", BetterModel.config().namespace() + ":" + namespace + "/" + obf)
                .jsonObject("textures", builder -> builder.stringProperties(overrideTextures))
                .build()
        );
    }

    private static @NotNull String toModelName(@NotNull IntList list) {
        var builder = new StringBuilder(list.size() * 2 - 1);
        var i = 0;
        var iterator = list.iterator();
        while (iterator.hasNext()) {
            builder.append(iterator.nextInt());
            if (++i < list.size()) builder.append('_');
        }
        return builder.toString();
    }

    /**
     * Returns the minimum value selecting this node in its parent range.
     *
     * @return inclusive lower bound, or zero at the root
     * @since 3.9.0
     */
    int threshold();

    /**
     * Checks whether this node has entries.
     *
     * @return true if the node contains child branches or models
     * @since 3.9.0
     */
    boolean isNotEmpty();

    /**
     * Builds the item model definition rooted at this node.
     *
     * @param namespace model directory under the configured pack namespace
     * @return range, model or composite definition
     * @since 3.9.0
     */
    @NotNull JsonObject toJson(@NotNull String namespace);

    /**
     * Enumerates the child model files referenced below this node.
     *
     * @return stream of variation descriptors
     * @since 3.9.0
     */
    @NotNull Stream<VarianceJson> jsons();

    private static @NotNull BlueprintVariationDispatch group(
        int size,
        int index,
        int threshold,
        @NotNull Collection<Map.Entry<IntList, Collection<VarianceJson>>> entries
    ) {
        if (index == size) return new Value(threshold, entries.stream().flatMap(entry -> entry.getValue().stream()).toList());

        var groups = new Int2ObjectAVLTreeMap<List<Map.Entry<IntList, Collection<VarianceJson>>>>();
        for (var entry : entries) {
            groups.computeIfAbsent(entry.getKey().getInt(index), _ -> new ArrayList<>()).add(entry);
        }
        return new Range(index, threshold, groups.int2ObjectEntrySet().stream()
            .map(entry -> group(size, index + 1, entry.getIntKey(), entry.getValue()))
            .filter(BlueprintVariationDispatch::isNotEmpty)
            .toList());
    }

    /**
     * Reads one custom model data float and selects the entry with the greatest threshold
     * at or below that value. The fallback is an empty item model.
     *
     * @param index float slot for this texture group
     * @param threshold minimum value selecting this range in its parent
     * @param entries children in ascending threshold order
     * @since 3.9.0
     */
    record Range(
        int index,
        int threshold,
        @NotNull Collection<BlueprintVariationDispatch> entries
    ) implements BlueprintVariationDispatch {
        @Override
        public @NotNull JsonObject toJson(@NotNull String namespace) {
            return JsonObjectBuilder.builder()
                .property("type", "range_dispatch")
                .property("property", "custom_model_data")
                .property("index", index)
                .jsonObject("fallback", builder -> builder
                    .property("type", "empty"))
                .jsonArray("entries", builder -> {
                    for (BlueprintVariationDispatch entry : entries) {
                        builder.jsonObject(entryBuilder -> entryBuilder
                            .property("threshold", entry.threshold())
                            .jsonObject("model", entry.toJson(namespace)));
                    }
                })
                .build();
        }

        @Override
        public boolean isNotEmpty() {
            return !entries.isEmpty();
        }

        @Override
        public @NotNull Stream<VarianceJson> jsons() {
            return entries.stream().flatMap(BlueprintVariationDispatch::jsons);
        }
    }

    /**
     * Renders the model parts for one complete combination of textures.
     *
     * @param threshold minimum value selecting this leaf
     * @param models child models to render together
     * @since 3.9.0
     */
    record Value(
        int threshold,
        @NotNull List<VarianceJson> models
    ) implements BlueprintVariationDispatch {

        @Override
        public @NotNull JsonObject toJson(@NotNull String namespace) {
            return BlueprintJson.composite(namespace, jsons().map(VarianceJson::toBlueprint).toList());
        }

        @Override
        public boolean isNotEmpty() {
            return !models.isEmpty();
        }

        @Override
        public @NotNull Stream<VarianceJson> jsons() {
            return models.stream();
        }
    }

    /**
     * Describes a generated model file that inherits geometry from a base model.
     *
     * @param parent pack name of the base model
     * @param name pack name of the child model
     * @param function builds the JSON for a model directory
     * @since 3.9.0
     */
    record VarianceJson(
        @NotNull String parent,
        @NotNull String name,
        @NotNull Function<String, JsonElement> function
    ) {

        @NotNull BlueprintJson toBlueprint() {
            return new BlueprintJson(name, function);
        }
    }
}
