/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonObject;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.data.blueprint.BlueprintElement.Cube;
import kr.toxicity.model.api.platform.PlatformItemTransform;
import kr.toxicity.model.api.version.MinecraftVersion;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;
import org.joml.Quaternionf;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Controls how resource packs represent cube rotations.
 * <pre>{@code
 * var mode = new BlueprintRotationMode.Auto(Set.of(PlatformItemTransform.HEAD));
 * }</pre>
 *
 * @since 3.9.0
 */
public sealed interface BlueprintRotationMode {
    /**
     * Legacy rotations for fixed item displays.
     */
    BlueprintRotationMode LEGACY = new Legacy(Set.of(PlatformItemTransform.FIXED));
    /**
     * Automatic selection with fixed item displays on older versions.
     */
    BlueprintRotationMode AUTO = new Auto(Set.of(PlatformItemTransform.FIXED));
    /**
     * Direct XYZ rotations.
     */
    BlueprintRotationMode FREE = Free.INSTANCE;

    /**
     * Returns the default mode for a configuration name.
     * <pre>{@code
     * var mode = BlueprintRotationMode.valueOf("AUTO");
     * }</pre>
     *
     * @param name the uppercase configuration name
     * @return the corresponding mode
     * @throws IllegalArgumentException if the name is unknown
     * @since 3.9.0
     */
    static @NotNull BlueprintRotationMode valueOf(@NotNull String name) {
        return switch (name) {
            case "AUTO" -> AUTO;
            case "LEGACY" -> LEGACY;
            case "FREE" -> FREE;
            default -> throw new IllegalArgumentException("Invalid pack.rotation-mode '" + name + "'.");
        };
    }

    /**
     * Selects the element format supported by the running Minecraft version.
     * <pre>{@code
     * var mode = new BlueprintRotationMode.Auto(Set.of(PlatformItemTransform.GUI));
     * }</pre>
     *
     * @param legacy the fallback for versions before Minecraft 1.21.11
     * @since 3.9.0
     */
    record Auto(@NotNull Legacy legacy) implements BlueprintRotationMode {
        /**
         * Creates an automatic mode with the given legacy transforms.
         *
         * @param displayContext the contexts to copy for older clients
         * @since 3.9.0
         */
        public Auto(@NotNull Set<PlatformItemTransform> displayContext) {
            this(new Legacy(displayContext));
        }

        @Override
        public @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version) {
            return version.compareTo(MinecraftVersion.V1_21_11) >= 0 ? Free.INSTANCE : legacy;
        }

        private @NotNull BlueprintRotationMode current() {
            return resolve(BetterModel.platform().version());
        }

        @Override
        public @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            return current().group(cubes);
        }

        @Override
        public @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
            return current().parseToRotation(rotation, origin);
        }

        @Override
        public @NotNull @Unmodifiable Set<PlatformItemTransform> displayContext() {
            return current().displayContext();
        }
    }

    /**
     * Splits cubes into models with a shared display rotation and single-axis element rotations.
     * <pre>{@code
     * var mode = new BlueprintRotationMode.Legacy(Set.of(PlatformItemTransform.FIXED));
     * }</pre>
     *
     * @param displayContext the display transforms, copied in declaration order without {@link PlatformItemTransform#NONE}
     * @since 3.9.0
     */
    record Legacy(@NotNull @Unmodifiable Set<PlatformItemTransform> displayContext) implements BlueprintRotationMode {
        /**
         * Takes an immutable snapshot of the enabled display transforms.
         *
         * @param displayContext the contexts to copy
         * @since 3.9.0
         */
        public Legacy {
            var contexts = EnumSet.noneOf(PlatformItemTransform.class);
            contexts.addAll(displayContext);
            contexts.remove(PlatformItemTransform.NONE);
            displayContext = Collections.unmodifiableSet(contexts);
        }

        @Override
        public @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version) {
            return this;
        }

        @Override
        public @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            return CubeRotationGroups.group(cubes);
        }

        @Override
        public @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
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
    }

    /**
     * Writes XYZ rotations directly on elements. Requires Minecraft 1.21.11 or later.
     * <pre>{@code
     * var mode = BlueprintRotationMode.Free.INSTANCE;
     * }</pre>
     *
     * @since 3.9.0
     */
    enum Free implements BlueprintRotationMode {
        /**
         * The shared instance.
         */
        INSTANCE;

        @Override
        public @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version) {
            return this;
        }

        @Override
        public @NotNull List<Model> group(@NotNull List<Cube> cubes) {
            if (cubes.isEmpty()) return List.of();
            return List.of(new Model(
                new Quaternionf(),
                cubes.stream().map(cube -> new Element(cube, cube.rotation())).toList()
            ));
        }

        @Override
        public @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin) {
            var json = new JsonObject();
            json.addProperty("x", rotation.x());
            json.addProperty("y", rotation.y());
            json.addProperty("z", rotation.z());
            json.add("origin", origin.toJson());
            return json;
        }

        @Override
        public @NotNull @Unmodifiable Set<PlatformItemTransform> displayContext() {
            return Set.of();
        }
    }

    /**
     * Resolves {@link #AUTO} for the given version and preserves explicit modes.
     * <pre>{@code
     * var mode = BlueprintRotationMode.AUTO.resolve(MinecraftVersion.V1_21_11);
     * }</pre>
     *
     * @param version the Minecraft version
     * @return the concrete rotation mode
     * @since 3.9.0
     */
    @NotNull BlueprintRotationMode resolve(@NotNull MinecraftVersion version);

    /**
     * Returns the effective display transforms for the running version.
     * <pre>{@code
     * var contexts = BlueprintRotationMode.LEGACY.displayContext();
     * }</pre>
     *
     * @return the immutable contexts, empty for direct XYZ rotations
     * @since 3.9.0
     */
    @NotNull @Unmodifiable Set<PlatformItemTransform> displayContext();

    /**
     * A group of elements that share a display rotation.
     * <pre>{@code
     * var model = new BlueprintRotationMode.Model(new Quaternionf(), List.of(element));
     * }</pre>
     *
     * @param identifier the shared display rotation, retained by reference
     * @param elements the elements in encounter order, retained by reference
     * @since 3.9.0
     */
    @ApiStatus.Internal
    record Model(
        @NotNull Quaternionf identifier,
        @NotNull List<Element> elements
    ) {}

    /**
     * A cube and its rotation relative to the model's display rotation.
     * <pre>{@code
     * var element = new BlueprintRotationMode.Element(cube, cube.rotation());
     * }</pre>
     *
     * @param cube the source cube
     * @param rotation the element angles in degrees
     * @since 3.9.0
     */
    @ApiStatus.Internal
    record Element(
        @NotNull Cube cube,
        @NotNull Float3 rotation
    ) {}

    /**
     * Groups textured cubes for model generation.
     * @param cubes textured cubes in encounter order
     * @return the model groups
     */
    @ApiStatus.Internal
    @NotNull List<Model> group(@NotNull List<Cube> cubes);

    /**
     * Encodes a nonzero element rotation about a model-space pivot.
     * @param rotation element angles in degrees
     * @param origin the pivot
     * @return the element rotation object
     */
    @ApiStatus.Internal
    @NotNull JsonObject parseToRotation(@NotNull Float3 rotation, @NotNull Float3 origin);
}
