/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.event;

import kr.toxicity.model.api.data.blueprint.ModelBlueprint;
import kr.toxicity.model.api.data.renderer.ModelRenderer;
import org.jetbrains.annotations.ApiStatus;

/**
 * Triggered when a model is successfully imported and registered.
 * <p>
 * Use the renderer for tracker creation and animation lookup. The blueprint is internal conversion data.
 * </p>
 *
 * @param blueprint the model blueprint
 * @param renderer the model renderer
 * @since 2.0.0
 */
public record ModelImportedEvent(
    @ApiStatus.Internal ModelBlueprint blueprint,
    ModelRenderer renderer
) implements ModelEvent {
}
