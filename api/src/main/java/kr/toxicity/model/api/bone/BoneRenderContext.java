/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.bone;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.data.renderer.RenderSource;
import kr.toxicity.model.api.manager.SkinManager;
import kr.toxicity.model.api.skin.SkinData;

/**
 * Render item context
 * @param source source
 * @param skin skin
 */
public record BoneRenderContext(RenderSource<?> source, SkinData skin) {

    /**
     * Creates default context
     * @param source source
     */
    public BoneRenderContext(RenderSource<?> source) {
        this(source, BetterModel.platform().manager(SkinManager.class).fallback());
    }
}
