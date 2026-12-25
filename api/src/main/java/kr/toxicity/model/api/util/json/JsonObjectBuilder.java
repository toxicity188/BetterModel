/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * JSON object builder
 */
public final class JsonObjectBuilder {
    private final JsonObject object = new JsonObject();

    /**
     * Private initializer
     */
    private JsonObjectBuilder() {
    }

    /**
     * Creates builder
     * @return builder
     */
    @Contract(value = "-> new", pure = true)
    public static JsonObjectBuilder builder() {
        return new JsonObjectBuilder();
    }

    /**
     * Builds JSON object
     * @return build
     */
    @Contract(pure = true)
    public JsonObject build() {
        return object;
    }

    /**
     * Adds JSON object
     * @param name name
     * @param consumer builder
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder jsonObject(String name, Consumer<JsonObjectBuilder> consumer) {
        var builder = builder();
        Objects.requireNonNull(consumer).accept(builder);
        if (builder.object.isEmpty()) return this;
        object.add(name, builder.build());
        return this;
    }

    /**
     * Adds JSON object
     * @param name name
     * @param jsonObject object
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder jsonObject(String name, @Nullable JsonObject jsonObject) {
        if (jsonObject != null) object.add(name, jsonObject);
        return this;
    }

    /**
     * Adds JSON array
     * @param name name
     * @param array array
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder jsonArray(String name, @Nullable JsonArray array) {
        if (array != null) object.add(name, array);
        return this;
    }

    /**
     * Adds JSON array
     * @param name name
     * @param consumer consumer
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder jsonArray(String name, Consumer<JsonArrayBuilder> consumer) {
        var builder = JsonArrayBuilder.builder();
        Objects.requireNonNull(consumer).accept(builder);
        var json = builder.build();
        if (!json.isEmpty()) object.add(name, json);
        return this;
    }

    /**
     * Adds JSON property
     * @param name name
     * @param property property
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder property(String name, String property) {
        object.addProperty(name, property);
        return this;
    }

    /**
     * Adds JSON property
     * @param name name
     * @param property property
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder property(String name, Boolean property) {
        object.addProperty(name, property);
        return this;
    }

    /**
     * Adds JSON property
     * @param name name
     * @param property property
     * @return self
     */
    @Contract("_, _ -> this")
    public JsonObjectBuilder property(String name, @Nullable Number property) {
        if (property != null) object.addProperty(name, property);
        return this;
    }

    /**
     * Adds JSON property
     * @param entries entries
     * @return self
     */
    @Contract("_ -> this")
    public JsonObjectBuilder stringProperties(Iterable<Map.Entry<String, String>> entries) {
        for (var entry : entries) {
            property(entry.getKey(), entry.getValue());
        }
        return this;
    }

    /**
     * Adds JSON property
     * @param entries entries
     * @return self
     */
    @Contract("_ -> this")
    public JsonObjectBuilder booleanProperties(Iterable<Map.Entry<String, Boolean>> entries) {
        for (var entry : entries) {
            property(entry.getKey(), entry.getValue());
        }
        return this;
    }

    /**
     * Adds JSON property
     * @param entries entries
     * @return self
     */
    @Contract("_ -> this")
    public JsonObjectBuilder numberProperties(Iterable<Map.Entry<String, Number>> entries) {
        for (var entry : entries) {
            property(entry.getKey(), entry.getValue());
        }
        return this;
    }
}
