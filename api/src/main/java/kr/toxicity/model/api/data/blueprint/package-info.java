/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Describes normalized model blueprint data used after raw import.
 * <p>
 * Renderers expose animation metadata and bone definitions from this package.
 * Conversion helpers marked internal generate model and texture resources.
 * </p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * ModelBlueprint blueprint = result.blueprint();
 * var animations = blueprint.animations();
 * }</pre>
 *
 * @since 3.2.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.data.blueprint;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
