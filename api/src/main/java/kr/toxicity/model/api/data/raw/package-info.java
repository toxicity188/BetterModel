/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

/**
 * Models raw imported model data before it is converted into a blueprint.
 * <p>
 * The Blockbench parser and conversion types are internal. Custom importers
 * return a {@link kr.toxicity.model.api.data.raw.ModelLoadResult} to report the
 * processed blueprint and any diagnostics.
 * </p>
 *
 * <p>Example:</p>
 * <pre>{@code
 * ModelData data = ModelData.GSON.fromJson(json, ModelData.class);
 * ModelLoadResult result = data.loadBlueprint("example_model");
 * }</pre>
 *
 * @since 3.2.0
 */
@NotNullByDefault
@NullMarked
package kr.toxicity.model.api.data.raw;

import org.jetbrains.annotations.NotNullByDefault;
import org.jspecify.annotations.NullMarked;
