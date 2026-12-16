/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.texture;

import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.floats.FloatList;
import it.unimi.dsi.fastutil.ints.IntList;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.platform.PlatformItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Random;
import java.util.function.BiPredicate;

/**
 * Stores one mutable selection per texture group. Setting {@code skin:winter}
 * retains the selection for {@code eyes}.
 *
 * @since 3.9.0
 */
public final class TextureModelData {

    private final BiPredicate<TextureIdentifier, FloatList> modifier;
    private final FloatList data;
    private final IntList maxIndexes;
    private final Random random = new Random();

    TextureModelData(
        @NotNull IntList maxIndexes,
        @NotNull BiPredicate<TextureIdentifier, FloatList> modifier
    ) {
        this(new FloatArrayList(maxIndexes.size()), maxIndexes, modifier);
        for (int i = 0; i < maxIndexes.size(); i++) {
            data.add(0F);
        }
    }

    TextureModelData(
        @NotNull FloatList data,
        @NotNull IntList maxIndexes,
        @NotNull BiPredicate<TextureIdentifier, FloatList> modifier
    ) {
        this.data = data;
        this.maxIndexes = maxIndexes;
        this.modifier = modifier;
    }

    /**
     * Selects a path in its group.
     *
     * @param identifier group and path, for example {@code TextureIdentifier.of("skin:winter")}
     * @return true if recognized, including an already selected path
     * @since 3.9.0
     */
    public boolean set(@NotNull TextureIdentifier identifier) {
        return modifier.test(identifier, data);
    }

    /**
     * Applies a command to the stored texture selections. Use {@link #applyAs}
     * to write the resulting values to an item.
     * <pre>{@code
     * data.update(TextureUpdateCommand.SHUFFLE);
     * var updatedItem = data.applyAs(itemStack);
     * }</pre>
     *
     * @param command operation to apply to this model's texture selections
     * @throws NullPointerException if the command is null
     * @since 3.9.0
     */
    public void update(@NotNull TextureUpdateCommand command) {
        command.consumer.accept(this);
    }

    void shuffle() {
        var i = 0;
        var iterator = maxIndexes.iterator();
        while (iterator.hasNext()) {
            data.set(i++, random.nextInt(iterator.nextInt()));
        }
    }

    void init() {
        for (int i = 0; i < maxIndexes.size(); i++) {
            data.set(i, 0);
        }
    }

    /**
     * Writes the current selections to the custom model data floats read by the item's
     * {@code range_dispatch} nodes.
     *
     * @param itemStack item carrying the model
     * @return item with the selections applied
     * @since 3.9.0
     */
    public @NotNull PlatformItemStack applyAs(@NotNull PlatformItemStack itemStack) {
        return BetterModel.nms().rangeDispatch(itemStack, data);
    }

    /**
     * Copies the current values so each rendered bone can select textures independently.
     *
     * @return independent selection using the same index
     * @since 3.9.0
     */
    public @NotNull TextureModelData copy() {
        return new TextureModelData(new FloatArrayList(data), maxIndexes, modifier);
    }
}
