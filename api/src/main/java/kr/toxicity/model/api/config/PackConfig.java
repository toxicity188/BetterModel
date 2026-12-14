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
 */
public record PackConfig(
    boolean useObfuscation,
    @NotNull BlueprintRotationMode rotationMode
) {
    /**
     * Default config
     */
    public static final PackConfig DEFAULT = new PackConfig(true);

    /**
     * Applies the specified contexts to legacy rotations, including the automatic fallback.
     * Direct XYZ rotations ignore display contexts.
     *
     * @param useObfuscation whether to obfuscate model and texture names
     * @param rotationMode the element rotation format
     * @param displayContext the legacy transforms that receive the shared rotation
     * @since 3.9.0
     */
    public PackConfig(
        boolean useObfuscation,
        @NotNull BlueprintRotationMode rotationMode,
        @NotNull Set<BlueprintDisplayContext> displayContext
    ) {
        this(useObfuscation, switch (rotationMode) {
            case BlueprintRotationMode.Auto _ -> new BlueprintRotationMode.Auto(displayContext);
            case BlueprintRotationMode.Legacy _ -> new BlueprintRotationMode.Legacy(displayContext);
            case BlueprintRotationMode.Free free -> free;
        });
    }

    /**
     * Returns the configured legacy transforms without querying the running server.
     * <pre>{@code
     * var contexts = PackConfig.DEFAULT.displayContext();
     * }</pre>
     *
     * @return the immutable legacy contexts, empty for explicit free rotation
     * @since 3.9.0
     */
    public @NotNull @Unmodifiable Set<BlueprintDisplayContext> displayContext() {
        return rotationMode instanceof BlueprintRotationMode.Auto(BlueprintRotationMode.Legacy legacy)
            ? legacy.displayContext()
            : rotationMode.displayContext();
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
