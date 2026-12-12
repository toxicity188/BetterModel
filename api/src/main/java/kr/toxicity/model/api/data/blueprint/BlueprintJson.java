/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.util.json.JsonArrayBuilder;
import kr.toxicity.model.api.util.json.JsonObjectBuilder;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Represents a JSON file to be generated as part of the resource pack.
 * <p>
 * This record holds the file name and a supplier for the JSON content.
 * </p>
 *
 * @param name the name of the JSON file (without extension)
 * @param element builds the JSON for a model directory under the pack namespace
 * @since 1.15.2
 */
public record BlueprintJson(
    @NotNull String name,
    @NotNull Function<String, JsonElement> element
) {

    /**
     * Builds an item definition from references to generated models.
     *
     * @param namespace model directory under the configured pack namespace
     * @param jsons model files to reference
     * @return the single reference, or a composite for zero or multiple references
     * @since 3.9.0
     */
    public static @NotNull JsonObject composite(@NotNull String namespace, @NotNull List<BlueprintJson> jsons) {
        return composite(namespace, jsons, _ -> {});
    }

    /**
     * Combines model references with additional item model nodes such as a texture dispatch.
     *
     * @param namespace model directory under the configured pack namespace
     * @param jsons model files to reference
     * @param extraConsumer appends additional nodes after the model references
     * @return the sole node when exactly one exists, otherwise a composite
     * @since 3.9.0
     */
    public static @NotNull JsonObject composite(@NotNull String namespace, @NotNull List<BlueprintJson> jsons, @NotNull Consumer<JsonArrayBuilder> extraConsumer) {
        var array = JsonArrayBuilder.builder();
        for (BlueprintJson json : jsons) {
            array.jsonObject(model(namespace, json));
        }
        extraConsumer.accept(array);
        var result = array.build();
        return result.size() == 1 ? result.get(0).getAsJsonObject() : JsonObjectBuilder.builder()
            .property("type", "composite")
            .jsonArray("models", result)
            .build();
    }

    private static @NotNull JsonObject model(@NotNull String namespace, @NotNull BlueprintJson json) {
        return JsonObjectBuilder.builder()
            .property("type", "model")
            .property("model", BetterModel.config().namespace() + ":" + namespace + "/" + json.name())
            .jsonArray("tints", array -> array.jsonObject(builder -> builder
                .property("type", "custom_model_data")
                .property("default", 0xFFFFFF)))
            .build();
    }

    /**
     * Returns the name of the JSON file with a .json extension.
     *
     * @return the JSON file name
     * @since 2.0.1
     */
    public @NotNull String jsonName() {
        return name + ".json";
    }

    /**
     * Builds the model file, resolving parent references against the supplied directory.
     *
     * @param namespace model directory under the configured pack namespace
     * @since 3.9.0
     * @return the generated JSON element
     */
    public @NotNull JsonElement buildJson(@NotNull String namespace) {
        return element.apply(namespace);
    }
}
