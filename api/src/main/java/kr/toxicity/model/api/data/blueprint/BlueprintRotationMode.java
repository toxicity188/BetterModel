/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonObject;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.config.PackConfig;
import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.data.blueprint.BlueprintElement.Cube;
import kr.toxicity.model.api.data.blueprint.CubeRotationGroups.Element;
import kr.toxicity.model.api.data.blueprint.CubeRotationGroups.Model;
import kr.toxicity.model.api.version.MinecraftVersion;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Set;

/**
 * Controls how resource packs represent cube rotations.
 * <pre>{@code
 * var pack = new PackConfig(true, BlueprintRotationMode.FREE);
 * }</pre>
 *
 * @since 3.9.0
 */
public enum BlueprintRotationMode {
    /**
     * Selects the element format supported by the running Minecraft version.
     */
    AUTO {
        @Override
        public @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version) {
            return version.compareTo(MinecraftVersion.V1_21_11) >= 0 ? FREE : LEGACY;
        }

        private @NotNull BlueprintRotationMode current() {
            return resolve(BetterModel.platform().version());
        }

        @Override
        @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            return current().group(cubes);
        }

        @Override
        @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
            return current().parseToRotation(rotation, origin);
        }

        @Override
        @NotNull Set<BlueprintDisplayContext> displayContext(@NotNull PackConfig pack) {
            return current().displayContext(pack);
        }
    },
    /**
     * Splits cubes into models with a shared display rotation and single-axis element rotations.
     */
    LEGACY {
        @Override
        @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            return CubeRotationGroups.group(cubes);
        }

        @Override
        @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
            var json = new JsonObject();
            if (rotation.x() != 0F) {
                json.addProperty("angle", rotation.x());
                json.addProperty("axis", "x");
            } else if (rotation.y() != 0F) {
                json.addProperty("angle", rotation.y());
                json.addProperty("axis", "y");
            } else {
                json.addProperty("angle", rotation.z());
                json.addProperty("axis", "z");
            }
            json.add("origin", origin.toJson());
            return json;
        }

        @Override
        @NotNull Set<BlueprintDisplayContext> displayContext(@NotNull PackConfig pack) {
            return pack.displayContext();
        }
    },
    /**
     * Writes XYZ rotations directly on elements. Requires Minecraft 1.21.11 or later.
     */
    FREE {
        @Override
        @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            if (cubes.isEmpty()) return List.of();
            return List.of(new Model(
                new Quaternionf(),
                cubes.stream().map(cube -> new Element(cube, cube.rotation())).toList()
            ));
        }

        @Override
        @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
            var json = new JsonObject();
            json.addProperty("x", rotation.x());
            json.addProperty("y", rotation.y());
            json.addProperty("z", rotation.z());
            json.add("origin", origin.toJson());
            return json;
        }

        @Override
        @NotNull Set<BlueprintDisplayContext> displayContext(@NotNull PackConfig pack) {
            return Set.of();
        }
    };

    /**
     * Resolves {@link #AUTO} for the given version and preserves explicit modes.
     * <pre>{@code
     * var mode = RotationMode.AUTO.resolve(MinecraftVersion.V1_21_11);
     * }</pre>
     *
     * @param version the Minecraft version
     * @return the concrete rotation mode
     * @since 3.9.0
     */
    public @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version) {
        return this;
    }

    abstract @NotNull List<Model> group(@NotNull List<Cube> cubes);

    abstract @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin);

    abstract @NotNull Set<BlueprintDisplayContext> displayContext(@NotNull PackConfig pack);
}
