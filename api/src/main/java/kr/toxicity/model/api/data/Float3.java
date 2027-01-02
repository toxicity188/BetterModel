/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializer;
import kr.toxicity.model.api.util.MathUtil;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A three float value (origin, rotation)
 * @param x x
 * @param y y
 * @param z z
 */
@ApiStatus.Internal
public record Float3(
    float x,
    float y,
    float z
) {

    /**
     * Creates floats
     * @param value scala
     */
    public Float3(float value) {
        this(value, value, value);
    }
    /**
     * Center
     */
    public static final Float3 CENTER = new Float3(8, 8, 8);
    /**
     * Zero
     */
    public static final Float3 ZERO = new Float3(0, 0, 0);

    public static final Float3 MESH_TRIANGLE_FROM = new Float3(-8, 0, 0);

    public static final Float3 MESH_TRIANGLE_TO = new Float3(0, 8, 0);

    /**
     * Parser
     */
    public static final JsonDeserializer<Float3> PARSER = (json, _, _) -> {
        var array = json.getAsJsonArray();
        return new Float3(
            array.get(0).getAsFloat(),
            array.get(1).getAsFloat(),
            array.get(2).getAsFloat()
        );
    };

    /**
     * Adds other floats.
     * @param other other floats
     * @return new floats
     */
    @Contract(value = "_ -> new", pure = true)
    public Float3 plus(Float3 other) {
        return new Float3(
            x + other.x,
            y + other.y,
            z + other.z
        );
    }

    /**
     * Converts zxy euler to xyz euler (Minecraft)
     * @return new float
     */
    @Contract(value = "-> new", pure = true)
    public Float3 convertToMinecraftDegree() {
        var vec = MathUtil.toXYZEuler(toVector());
        return new Float3(vec.x, vec.y, vec.z);
    }

    /**
     * Rotates this float
     * @param quaternionf rotation
     * @return new float
     */
    @Contract(value = "_ -> new", pure = true)
    public Float3 rotate(Quaternionf quaternionf) {
        var vec = toVector().rotate(quaternionf);
        return new Float3(vec.x, vec.y, vec.z);
    }


    /**
     * Subtracts other floats.
     * @param other other floats
     * @return new floats
     */
    @Contract(value = "_ -> new", pure = true)
    public Float3 minus(Float3 other) {
        return new Float3(
            x - other.x,
            y - other.y,
            z - other.z
        );
    }

    /**
     * Converts item model scale to block scale
     * @return block
     */
    @Contract(value = "-> new", pure = true)
    public Float3 toBlockScale() {
        return div(MathUtil.MODEL_TO_BLOCK_MULTIPLIER);
    }

    /**
     * Multiplies floats.
     * @param value multiplier
     * @return new floats
     */
    @Contract(value = "_ -> new", pure = true)
    public Float3 times(float value) {
        return new Float3(
            x * value,
            y * value,
            z * value
        );
    }
    /**
     * Divides floats.
     * @param value multiplier
     * @return new floats
     */
    @Contract(value = "_ -> new", pure = true)
    public Float3 div(float value) {
        return new Float3(
            x / value,
            y / value,
            z / value
        );
    }

    /**
     * Inverts XZ
     * @return new floats
     */
    @Contract(value = "-> new", pure = true)
    public Float3 invertXZ() {
        return new Float3(
            -x,
            y,
            -z
        );
    }

    /**
     * Converts floats to JSON array.
     * @return json array
     */
    @Contract(value = "-> new", pure = true)
    public JsonArray toJson() {
        var array = new JsonArray(3);
        array.add(x);
        array.add(y);
        array.add(z);
        return array;
    }

    /**
     * Converts these Euler angles in degrees to a quaternion with ZYX composition.
     *
     * @return a new mutable quaternion containing the rotation
     */
    @Contract(pure = true, value = "-> new")
    public Quaternionf toQuaternionZYX() {
        return new Quaternionf()
            .rotateZYX(
                z * MathUtil.DEGREES_TO_RADIANS,
                y * MathUtil.DEGREES_TO_RADIANS,
                x * MathUtil.DEGREES_TO_RADIANS
            );
    }

    /**
     * Converts these Euler angles in degrees to a quaternion with XYZ composition.
     *
     * @return a new mutable quaternion containing the rotation
     */
    @Contract(pure = true, value = "-> new")
    public Quaternionf toQuaternionXYZ() {
        return new Quaternionf()
            .rotateXYZ(
                x * MathUtil.DEGREES_TO_RADIANS,
                y * MathUtil.DEGREES_TO_RADIANS,
                z * MathUtil.DEGREES_TO_RADIANS
            );
    }

    /**
     * Checks whether these coordinates fit the bounds of a legacy item model element.
     * <pre>{@code
     * boolean fits = Float3.CENTER.isWithinElementBounds();
     * }</pre>
     *
     * @return true if each coordinate is between -16 and 32, inclusive
     * @since 3.7.0
     */
    @Contract(pure = true)
    public boolean isWithinElementBounds() {
        // Legacy item models reject element coordinates outside this range.
        return x >= -16F && x <= 32F
            && y >= -16F && y <= 32F
            && z >= -16F && z <= 32F;
    }

    /**
     * Converts floats to vector.
     * @return vector
     */
    @Contract(value = "-> new", pure = true)
    public Vector3f toVector() {
        return new Vector3f(x, y, z);
    }

    @Override
    public int hashCode() {
        var hash = 31;
        var value = 1;
        value = value * hash + MathUtil.similarHashCode(x);
        value = value * hash + MathUtil.similarHashCode(y);
        value = value * hash + MathUtil.similarHashCode(z);
        return value;
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (obj == this) return true;
        if (!(obj instanceof Float3(float x1, float y1, float z1))) return false;
        return MathUtil.isSimilar(x, x1)
            && MathUtil.isSimilar(y, y1)
            && MathUtil.isSimilar(z, z1);
    }

    @Override
    public String toString() {
        return toJson().toString();
    }

}
