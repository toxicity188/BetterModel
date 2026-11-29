/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.raw;

import com.google.gson.annotations.SerializedName;
import kr.toxicity.model.api.data.blueprint.BlueprintTexture;
import kr.toxicity.model.api.texture.TextureIdentifier;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Base64;

/**
 * Represents a raw texture definition from a model file.
 * <p>
 * This record contains the texture's metadata and its content encoded as a Base64 string.
 * </p>
 *
 * @param name the name of the texture file (e.g., "texture.png")
 * @param renderMode the render mode of the texture image
 * @param source the Base64-encoded content of the texture image
 * @param width the width of the texture in pixels
 * @param height the height of the texture in pixels
 * @param uvWidth the UV width of the texture
 * @param uvHeight the UV height of the texture
 * @param frameTime the frame time of the texture
 * @param frameInterpolate the interpolation flag of the texture
 * @since 1.15.2
 */
@ApiStatus.Internal
public record ModelTexture(
    @NotNull String name,
    @Nullable @SerializedName("render-mode") BlueprintTexture.RenderMode renderMode,
    @NotNull String source,
    int width,
    int height,
    @SerializedName("uv_width") int uvWidth,
    @SerializedName("uv_height") int uvHeight,
    @SerializedName("frame_time") int frameTime,
    @SerializedName("frame_interpolate") boolean frameInterpolate
) {

    /**
     * Converts this raw texture into a processed {@link BlueprintTexture}.
     * <p>
     * Decodes the Base64 image and parses the extensionless name, for example {@code skin:winter.png},
     * into a texture group and path scoped to the owning model.
     * </p>
     *
     * @param context the model loading context
     * @throws IllegalArgumentException if the source contains invalid Base64
     * @return the blueprint texture
     * @since 1.15.2
     */
    public @NotNull BlueprintTexture toBlueprint(@NotNull ModelLoadContext context) {
        return new BlueprintTexture(
            TextureIdentifier.of(context.name, nameWithoutExtension()),
            renderMode(),
            Base64.getDecoder().decode(source().substring(source().indexOf(',') + 1)),
            width(),
            height(),
            uvWidth(),
            uvHeight(),
            !name().startsWith("-"),
            frameTime(),
            frameInterpolate()
        );
    }

    /**
     * Returns the texture name without its file extension.
     *
     * @return the name without extension
     * @since 1.15.2
     */
    public @NotNull String nameWithoutExtension() {
        var name = name();
        var nameIndex = name.lastIndexOf('.');
        return nameIndex >= 0 ? name.substring(0, nameIndex) : name;
    }

    /**
     * Resolves the render mode declared by the texture.
     *
     * @return the declared render mode, or {@link BlueprintTexture.RenderMode#DEFAULT} if omitted
     */
    @Override
    public @NotNull BlueprintTexture.RenderMode renderMode() {
        return renderMode != null ? renderMode : BlueprintTexture.RenderMode.DEFAULT;
    }
}
