/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static kr.toxicity.model.api.util.CollectionUtil.mapToSet;

/**
 * Contains the resources for one rendered group. Write {@code result.jsons()} as model
 * files and use {@code result.toJson(directory)} as the item model definition.
 *
 * @param models base cube models, including parents of texture variants
 * @param varianceDispatch selects child models by texture group
 * @param meshItemModel mesh item model, or {@code null} for a group without meshes
 * @since 3.9.0
 */
public record BlueprintBuildResult(
    @NotNull List<BlueprintJson> models,
    @NotNull BlueprintVariationDispatch varianceDispatch,
    @Nullable JsonObject meshItemModel
) {

    /**
     * Combines static parts, texture dispatch and the optional mesh. Base models used
     * as parents contribute their geometry through the selected children.
     *
     * @param namespace model directory under the configured pack namespace
     * @return item model definition
     * @throws NullPointerException if there are neither base models nor a mesh
     * @since 3.9.0
     */
    public @NotNull JsonObject toJson(@NotNull String namespace) {
        if (models.isEmpty()) return Objects.requireNonNull(meshItemModel);
        var parents = mapToSet(varianceDispatch.jsons(), BlueprintVariationDispatch.VarianceJson::parent);
        return BlueprintJson.composite(
            namespace,
            models.stream().filter(json -> !parents.contains(json.name())).toList(),
            json -> {
                if (varianceDispatch.isNotEmpty()) json.jsonObject(varianceDispatch.toJson(namespace));
                if (meshItemModel != null) json.jsonObject(meshItemModel);
            }
        );
    }

    /**
     * Lists the base and child model files needed by the item definition.
     *
     * @return base models followed by texture variants
     * @since 3.9.0
     */
    public @NotNull Stream<BlueprintJson> jsons() {
        return Stream.concat(models.stream(), varianceDispatch.jsons().map(BlueprintVariationDispatch.VarianceJson::toBlueprint));
    }
}
