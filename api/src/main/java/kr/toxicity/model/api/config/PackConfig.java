/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.config;

import kr.toxicity.model.api.data.blueprint.BlueprintDisplayContext;
import kr.toxicity.model.api.data.blueprint.BlueprintRotationMode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Resource pack settings.
 * <pre>{@code
 * var pack = new PackConfig(false, BlueprintRotationMode.LEGACY);
 * }</pre>
 *
 * @param useObfuscation use obfuscation
 * @param rotationMode the element rotation format
 * @param displayContext an immutable snapshot of the legacy display transforms, empty to omit them
 */
public record PackConfig(
    boolean useObfuscation,
    @NotNull BlueprintRotationMode rotationMode,
    @NotNull @Unmodifiable Set<BlueprintDisplayContext> displayContext
) {
    /**
     * Default config
     */
    public static final PackConfig DEFAULT = new PackConfig(true);

    /**
     * Copies the display contexts in declaration order for deterministic JSON output.
     *
     * @param useObfuscation whether to obfuscate model and texture names
     * @param rotationMode the element rotation format
     * @param displayContext the legacy transforms that receive the shared rotation
     * @since 3.9.0
     */
    public PackConfig {
        displayContext = displayContext.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(displayContext));
    }

    /**
     * Uses the fixed display transform for legacy rotations.
     *
     * @param useObfuscation whether to obfuscate model and texture names
     * @param rotationMode the element rotation format
     * @since 3.9.0
     */
    public PackConfig(boolean useObfuscation, @NotNull BlueprintRotationMode rotationMode) {
        this(useObfuscation, rotationMode, Set.of(BlueprintDisplayContext.FIXED));
    }

    /**
     * Preserves legacy rotation output for callers that supply only the obfuscation flag.
     *
     * @param useObfuscation whether to obfuscate model and texture names
     */
    public PackConfig(boolean useObfuscation) {
        this(useObfuscation, BlueprintRotationMode.LEGACY);
    }

    /**
     * Creates a legacy pack configuration from boolean YAML settings.
     * @param predicate predicate
     * @return config
     */
    public static @NotNull PackConfig from(@NotNull Predicate<String> predicate) {
        return new PackConfig(
            predicate.test("use-obfuscation")
        );
    }
}
