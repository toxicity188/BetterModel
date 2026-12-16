/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import io.github.toxicity188.javamesh.MeshImage;
import io.github.toxicity188.javamesh.MeshTriangleName;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.config.PackConfig;
import kr.toxicity.model.api.data.raw.ModelResolution;
import kr.toxicity.model.api.pack.PackObfuscator;
import kr.toxicity.model.api.texture.TextureIndexer;
import kr.toxicity.model.api.util.CollectionUtil;
import kr.toxicity.model.api.util.PackUtil;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Unmodifiable;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static kr.toxicity.model.api.util.CollectionUtil.groupByList;

/**
 * A context class for loading blueprints.
 *
 * @since 3.0.0
 */
@ApiStatus.Internal
public final class BlueprintLoadContext {

    private final String name;
    private final PackConfig pack = BetterModel.config().pack();
    private final ModelResolution resolution;
    private final TextureRef[] textureRefs;
    private final boolean canBeRendered;

    private final Map<String, List<BlueprintTexture>> byNamespace;
    private final TextureIndexer textureIndexer;
    private final Set<String> groupReferences = ConcurrentHashMap.newKeySet();

    private volatile Map<String, MeshImage> imageRefMap;

    private final MeshTriangleName triangleName = new MeshTriangleName(
        BetterModel.config().namespace() + ":" + BlueprintElement.MESH_TRIANGLE_SINGLE,
        BetterModel.config().namespace() + ":" + BlueprintElement.MESH_TRIANGLE_DUPLEX
    );

    private final Map<String, String> groupJsonNameMap = CollectionUtil.newAddressingMap();

    BlueprintLoadContext(
        @NotNull String name,
        @NotNull ModelResolution resolution,
        @NotNull List<BlueprintTexture> textures
    ) {
        this.name = name;
        this.resolution = resolution;
        this.textureRefs = new TextureRef[textures.size()];
        this.byNamespace = groupByList(textures.stream().filter(BlueprintTexture::canBeRendered), tex -> tex.identifier().namespace());
        this.textureIndexer = TextureIndexer.of(textures, BlueprintTexture::identifier);
        var i = 0;
        var canBeRendered = false;
        for (BlueprintTexture texture : textures) {
            canBeRendered |= texture.canBeRendered();
            this.textureRefs[i++] = new TextureRef(texture);
        }
        this.canBeRendered = canBeRendered;
    }

    /**
     * Returns the texture groups used to build dispatch nodes and runtime selections.
     *
     * @return index shared by this model's groups
     * @since 3.9.0
     */
    @NotNull
    public TextureIndexer textureIndexer() {
        return textureIndexer;
    }

    /**
     * Gets the name of the blueprint.
     *
     * @return the name
     * @since 3.0.0
     */
    public @NotNull String name() {
        return name;
    }

    /**
     * Gets the mesh triangle name.
     *
     * @return the triangle name
     * @since 3.0.0
     */
    public @NotNull MeshTriangleName triangleName() {
        return triangleName;
    }

    /**
     * Gets the model resolution.
     *
     * @return the resolution
     * @since 3.0.0
     */
    public @NotNull ModelResolution resolution() {
        return resolution;
    }

    /**
     * Gets a texture by its index.
     *
     * @param index the index
     * @return the texture
     * @since 3.0.0
     */
    public @NotNull BlueprintTexture texture(int index) {
        return Objects.requireNonNull(textureRefs[index]).texture();
    }

    /**
     * Gets a texture resolution by its index.
     *
     * @param index the index
     * @return the texture resolution
     * @since 3.7.0
     */
    public @NotNull ModelResolution resolution(int index) {
        return texture(index).resolution(resolution);
    }

    /**
     * Resolves and caches the resource-pack name for a group in this model.
     *
     * @param group the group name
     * @return the sanitized or obfuscated pack name according to the current pack configuration
     */
    public @NotNull String groupJsonName(@NotNull String group) {
        return groupJsonNameMap.computeIfAbsent(group, g -> {
            var raw = name() + "_" + g;
            return pack.useObfuscation() ? encode(raw) : PackUtil.toPackName(raw);
        });
    }

    @NotNull PackConfig pack() {
        return pack;
    }

    /**
     * Lists renderable textures in a group in source order.
     *
     * @param namespace texture group name, for example {@code skin}
     * @return textures in the group, or an empty list for an unknown group
     * @since 3.9.0
     */
    public @NotNull List<BlueprintTexture> textureVariation(@NotNull String namespace) {
        var get = byNamespace.get(namespace);
        return get == null ? Collections.emptyList() : get;
    }

    private static @NotNull String encode(@NotNull String raw) {
        try {
            return new BigInteger(1, MessageDigest.getInstance("MD5").digest(raw.getBytes(StandardCharsets.UTF_8))).toString(36);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @NotNull
    @Unmodifiable
    Map<String, MeshImage> imageByIndex() {
        Map<String, MeshImage> map;
        if ((map = imageRefMap) != null) return map;
        synchronized (this) {
            if ((map = imageRefMap) != null) return map;
            return imageRefMap = Collections.unmodifiableMap(new AbstractMap<>() {
                @Override
                public MeshImage get(Object key) {
                    var get = textureRefs[Integer.parseInt(key.toString())];
                    return get != null ? get.image() : null;
                }

                @Override
                @Unmodifiable
                public @NotNull Set<Entry<String, MeshImage>> entrySet() {
                    return IntStream.range(0, textureRefs.length)
                        .mapToObj(i -> Map.entry(Integer.toString(i), textureRefs[i].image()))
                        .collect(Collectors.toUnmodifiableSet());
                }
            });
        }
    }

    /**
     * Returns whether this context can be rendered.
     *
     * @return true if renderable
     * @since 3.0.0
     */
    public boolean canBeRendered() {
        return canBeRendered;
    }

    /**
     * Builds a stream of blueprint images using the provided obfuscator.
     *
     * @param obfuscator the obfuscator
     * @return a stream of images
     * @since 3.0.0
     */
    @NotNull
    public Stream<BlueprintImage> buildImage(@NotNull PackObfuscator obfuscator) {
        if (!canBeRendered()) return Stream.empty();
        return Arrays.stream(textureRefs)
            .filter(TextureRef::canBeRendered)
            .map(ref -> new BlueprintImage(
                ref.texture.packName(obfuscator),
                ref.texture.image(),
                ref.texture.isAnimatedTexture() ? ref.texture.toMcmeta() : null)
            );
    }

    private final class TextureRef {

        private final BlueprintTexture texture;
        private final AtomicBoolean referenced = new AtomicBoolean();
        private volatile MeshImage image;

        private TextureRef(BlueprintTexture texture) {
            this.texture = texture;
        }

        public boolean canBeRendered() {
            var identifier = texture.identifier();
            return (identifier.hasNamespace() ? groupReferences.contains(identifier.namespace()) : referenced.get()) && texture.canBeRendered();
        }

        public @NotNull BlueprintTexture texture() {
            var identifier = texture.identifier();
            if (identifier.hasNamespace()) {
                groupReferences.add(texture.identifier().namespace());
            } else referenced.set(true);
            return texture;
        }

        public @NotNull MeshImage image() {
            MeshImage img;
            if ((img = image) != null) return img;
            synchronized (this) {
                if ((img = image) != null) return img;
                try (var input = new ByteArrayInputStream(texture.image())) {
                    return image = MeshImage.from(ImageIO.read(input));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }
}
