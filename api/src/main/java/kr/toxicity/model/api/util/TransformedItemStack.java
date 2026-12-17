/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.platform.PlatformItemStack;
import org.jetbrains.annotations.Contract;
import org.joml.Vector3f;

import java.util.function.Function;

/**
 * An item and its mutable transform vectors. Use {@link #copy()} before editing shared data.
 * @see PlatformItemStack
 * @param position global position (x, y, z)
 * @param offset offset (x, y, z)
 * @param scale scale (x, y, z)
 * @param itemStack item
 */
public record TransformedItemStack(Vector3f position, Vector3f offset, Vector3f scale, PlatformItemStack itemStack) {

    /**
     * Creates empty transformed item
     * @return empty transformed item
     */
    @Contract("-> new")
    public static TransformedItemStack empty() {
        return of(BetterModel.platform().adapter().air());
    }

    /**
     * Wraps the item with zero position and offset and unit scale.
     * @param itemStack item
     * @return transformed item
     */
    @Contract(value = "_ -> new", pure = true)
    public static TransformedItemStack of(PlatformItemStack itemStack) {
        return of(new Vector3f(), new Vector3f(), new Vector3f(1), itemStack);
    }

    /**
     * Retains the supplied vectors and item by reference.
     * @param position position
     * @param offset the offset vector retained by reference
     * @param scale scale
     * @param itemStack item
     * @return transformed item
     */
    @Contract(value = "_, _, _, _ -> new", pure = true)
    public static TransformedItemStack of(Vector3f position, Vector3f offset, Vector3f scale, PlatformItemStack itemStack) {
        return new TransformedItemStack(position, offset, scale, itemStack);
    }

    /**
     * Replaces the item with air and shares the original transform vectors.
     * @return air item
     */
    @Contract("-> new")
    public TransformedItemStack asAir() {
        return of(position, offset, scale, BetterModel.platform().adapter().air());
    }

    /**
     * Returns a new transform that shares the position, scale and item.
     * @param offset the offset vector retained by reference
     * @return new item
     */
    @Contract(value = "_ -> new", pure = true)
    public TransformedItemStack offset(Vector3f offset) {
        return of(position, offset, scale, itemStack);
    }

    /**
     * Applies the mapper to a clone of the item. The result shares the original transform vectors.
     * @param mapper a function that receives the cloned item
     * @return modified item
     */
    @Contract("_ -> new")
    public TransformedItemStack modify(Function<PlatformItemStack, PlatformItemStack> mapper) {
        return of(position, offset, scale, mapper.apply(itemStack.clone()));
    }

    /**
     * Checks this item is air
     * @return is air
     */
    public boolean isAir() {
        return itemStack.isAir();
    }

    /**
     * Copies all three vectors and clones the platform item.
     * @return an independent copy
     */
    @Contract("-> new")
    public TransformedItemStack copy() {
        return new TransformedItemStack(
            new Vector3f(position),
            new Vector3f(offset),
            new Vector3f(scale),
            itemStack.clone()
        );
    }
}
