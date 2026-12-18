/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import it.unimi.dsi.fastutil.floats.FloatComparator;
import it.unimi.dsi.fastutil.floats.FloatSet;
import kr.toxicity.model.api.data.Float3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import static java.lang.Math.PI;
import static java.lang.Math.abs;

/**
 * Math
 */
@ApiStatus.Internal
public final class MathUtil {

    /**
     * No initializer
     */
    private MathUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Minecraft ticks per seconds
     */
    public static final int MINECRAFT_TICKS_PER_SECOND = 20;

    /**
     * Minecraft tick mills
     */
    public static final int MINECRAFT_TICK_MILLS = 1000 / MINECRAFT_TICKS_PER_SECOND;

    /**
     * Minecraft tick seconds
     */
    public static final float MINECRAFT_TICK_SECONDS = (float) MINECRAFT_TICK_MILLS / 1000;

    /**
     * Valid rotation degree
     */
    public static final float ROTATION_DEGREE = 22.5F;

    /**
     * Degrees to radians
     */
    public static final float DEGREES_TO_RADIANS = (float) PI / 180F;

    /**
     * Radians to degrees
     */
    public static final float RADIANS_TO_DEGREES = 1F / DEGREES_TO_RADIANS;

    /**
     * Degrees to packed byte
     */
    public static final float DEGREES_TO_PACKED_BYTE = 256F / 360F;

    /**
     * Multiplier value for convert model size to block size
     */
    public static final float MODEL_TO_BLOCK_MULTIPLIER = 16;

    /**
     * Frame epsilon value
     */
    public static final float FRAME_EPSILON = 0.001F;

    /**
     * Float comparison epsilon value
     */
    public static final float FLOAT_COMPARISON_EPSILON = 1E-5F;

    /**
     * Squared vector comparison epsilon value
     */
    public static final float VECTOR_COMPARISON_EPSILON_SQ = 1E-8F;

    /**
     * Tolerance for the absolute dot product of unit quaternions.
     */
    public static final float QUATERNION_COMPARISON_EPSILON = 1E-5F;

    private static final Vector3f ZERO_VECTOR = new Vector3f();

    /**
     * Float comparator
     */
    public static final FloatComparator FRAME_COMPARATOR = (a, b) -> isSimilar(a, b, FRAME_EPSILON) ? 0 : Float.compare(a, b);

    private static final FloatSet VALID_ROTATION_DEGREES = FloatSet.of(
        0F,
        ROTATION_DEGREE,
        ROTATION_DEGREE * 2,
        -ROTATION_DEGREE,
        -ROTATION_DEGREE * 2
    );

    /**
     * Checks two floats are similar.
     * @param a a
     * @param b b
     * @return similar or not
     */
    @Contract(pure = true)
    public static boolean isSimilar(float a, float b) {
        return isSimilar(a, b, FLOAT_COMPARISON_EPSILON);
    }

    /**
     * Checks two floats are similar.
     * @param a a
     * @param b b
     * @param epsilon epsilon
     * @return similar or not
     */
    @Contract(pure = true)
    public static boolean isSimilar(float a, float b, float epsilon) {
        return abs(a - b) < epsilon;
    }

    /**
     * Checks two vectors are similar.
     * @param a a
     * @param b b
     * @return similar or not
     */
    public static boolean isSimilar(Vector3fc a, Vector3fc b) {
        return isSimilar(a, b, VECTOR_COMPARISON_EPSILON_SQ);
    }

    /**
     * Checks two vectors are similar.
     * @param a a
     * @param b b
     * @param epsilon squared distance tolerance
     * @return similar or not
     */
    public static boolean isSimilar(Vector3fc a, Vector3fc b, float epsilon) {
        return a.distanceSquared(b) < epsilon;
    }

    /**
     * Checks two quaternion are similar.
     * @param a a
     * @param b b
     * @return similar or not
     */
    @Contract(pure = true)
    public static boolean isSimilar(Quaternionf a, Quaternionf b) {
        return isSimilar(a, b, QUATERNION_COMPARISON_EPSILON);
    }

    /**
     * Checks two quaternion are similar.
     * @param a a
     * @param b b
     * @param epsilon absolute dot product tolerance
     * @return similar or not
     */
    @Contract(pure = true)
    public static boolean isSimilar(Quaternionf a, Quaternionf b, float epsilon) {
        return abs(dot(a, b)) > 1 - epsilon;
    }

    /**
     * Computes the quaternion dot product without relying on JOML's dot method.
     * <pre>{@code
     * var product = MathUtil.dot(a, b);
     * }</pre>
     *
     * @param a first quaternion
     * @param b second quaternion
     * @return the signed dot product
     * @since 3.9.0
     */
    @Contract(pure = true)
    public static double dot(Quaternionf a, Quaternionf b) {
        return fma(a.x, b.x, fma(a.y, b.y, fma(a.z, b.z, a.w * b.w)));
    }

    /**
     * Compares unit rotations at tolerances smaller than float precision near one.
     * <pre>{@code
     * var similar = MathUtil.isSimilar(a, b, 1 - Math.cos(Math.toRadians(0.001) / 2));
     * }</pre>
     *
     * @param a first unit quaternion
     * @param b second unit quaternion
     * @param epsilon absolute dot product tolerance
     * @return whether the rotations match, including opposite quaternion signs
     * @since 3.9.0
     */
    @Contract(pure = true)
    public static boolean isSimilar(Quaterniond a, Quaterniond b, double epsilon) {
        return abs(dot(a, b)) > 1 - epsilon;
    }

    /**
     * Computes the quaternion dot product without relying on JOML's dot method.
     * <pre>{@code
     * var product = MathUtil.dot(a, b);
     * }</pre>
     *
     * @param a first quaternion
     * @param b second quaternion
     * @return the signed dot product
     * @since 3.9.0
     */
    @Contract(pure = true)
    public static double dot(Quaterniond a, Quaterniond b) {
        return fma(a.x, b.x, fma(a.y, b.y, fma(a.z, b.z, a.w * b.w)));
    }

    /**
     * Creates epsilon-based hashcode of given float
     * @param value value
     * @return hashcode
     */
    @Contract(pure = true)
    public static int similarHashCode(float value) {
        return (int) (value / FLOAT_COMPARISON_EPSILON);
    }

    /**
     * Checks these floats are valid Minecraft degree
     * @param rotation rotation
     * @return is valid
     */
    @Contract(pure = true)
    public static boolean checkValidDegree(Float3 rotation) {
        var i = 0;
        if (rotation.x() != 0F) i++;
        if (rotation.y() != 0F) i++;
        if (rotation.z() != 0F) i++;
        return i < 2 && checkValidDegree(rotation.x()) && checkValidDegree(rotation.y()) && checkValidDegree(rotation.z());
    }

    /**
     * Checks this float is valid Minecraft degree
     * @param rotation rotation
     * @return is valid
     */
    @Contract(pure = true)
    public static boolean checkValidDegree(float rotation) {
        return VALID_ROTATION_DEGREES.contains(rotation);
    }

    /**
     * Creates rotation identifier
     * @param rotation rotation
     * @return identifier
     */
    public static Float3 identifier(Float3 rotation) {
        if (checkValidDegree(rotation)) return Float3.ZERO;
        return rotation;
    }

    /**
     * Converts vector rotation to quaternion
     * @param vector vector
     * @return rotation
     */
    public static Quaternionf toQuaternion(Vector3f vector) {
        return toQuaternion(vector, new Quaternionf());
    }

    /**
     * Converts vector rotation to quaternion
     * @param vector vector
     * @param dest destination quaternion
     * @return rotation
     */
    public static Quaternionf toQuaternion(Vector3f vector, Quaternionf dest) {
        return dest
            .identity()
            .rotateZYX(
                vector.z * DEGREES_TO_RADIANS,
                vector.y * DEGREES_TO_RADIANS,
                vector.x * DEGREES_TO_RADIANS
            );
    }

    /**
     * Converts ZYX Euler angles in degrees to XYZ Euler angles in degrees in place.
     * <pre>{@code
     * var angles = MathUtil.toXYZEuler(new Vector3f(10F, 20F, 30F));
     * }</pre>
     *
     * @param vec the input angles, overwritten with the converted angles
     * @return {@code vec} with the converted angles
     */
    public static Vector3f toXYZEuler(Vector3f vec) {
        var degrees = toMinecraftDegree(toQuaternion(vec));
        return vec.set(degrees.x(), degrees.y(), degrees.z());
    }

    /**
     * Converts a rotation quaternion to the XYZ Euler angles used by Minecraft item display transforms.
     * <pre>{@code
     * var degrees = MathUtil.toMinecraftDegree(new Quaternionf());
     * }</pre>
     *
     * @param rotation the rotation quaternion
     * @return the XYZ Euler angles in degrees
     * @since 3.7.0
     */
    public static Float3 toMinecraftDegree(Quaternionfc rotation) {
        double qx = rotation.x(), qy = rotation.y(), qz = rotation.z(), qw = rotation.w();
        var xx = qx * qx;
        var yy = qy * qy;
        var zz = qz * qz;
        var ww = qw * qw;
        var sinY = 2 * (qx * qz + qw * qy);
        var m00 = ww + xx - yy - zz;
        var m01 = 2 * (qx * qy - qw * qz);
        var cosY = Math.hypot(m00, m01);

        var y = Math.atan2(sinY, cosY);
        double x, z;
        // Use the singular solution only within quaternion rounding error.
        if (cosY > 1E-6 * (ww + xx + yy + zz)) {
            x = Math.atan2(2 * (qw * qx - qy * qz), ww - xx - yy + zz);
            z = Math.atan2(-m01, m00);
        } else {
            x = Math.atan2(2 * (qw * qx + qy * qz), ww - xx + yy - zz);
            z = 0;
        }
        return new Float3((float) Math.toDegrees(x), (float) Math.toDegrees(y), (float) Math.toDegrees(z));
    }

    /**
     * Executes fused multiply add (a * b + c)
     * @param a a vector
     * @param b b vector
     * @param c c vector
     * @return added a
     */
    public static Vector3f fma(Vector3f a, Vector3f b, Vector3f c) {
        a.x = fma(a.x, b.x, c.x);
        a.y = fma(a.y, b.y, c.y);
        a.z = fma(a.z, b.z, c.z);
        return a;
    }

    /**
     * Executes fused multiply add (a * b + c)
     * @param a a vector
     * @param b b scala
     * @param c c vector
     * @return added a
     */
    public static Vector3f fma(Vector3f a, float b, Vector3f c) {
        a.x = fma(a.x, b, c.x);
        a.y = fma(a.y, b, c.y);
        a.z = fma(a.z, b, c.z);
        return a;
    }

    /**
     * Executes fused multiply add (a * b + c)
     * @param a a
     * @param b b
     * @param c c
     * @return a * b + c
     */
    @Contract(pure = true)
    public static float fma(float a, float b, float c) {
        return org.joml.Math.fma(a, b, c);
    }

    /**
     * Executes fused multiply add (a * b + c)
     * @param a a
     * @param b b
     * @param c c
     * @return a * b + c
     */
    @Contract(pure = true)
    public static double fma(double a, double b, double c) {
        return org.joml.Math.fma(a, b, c);
    }

    /**
     * Checks this vector is not zero
     * @param vector3f vector
     * @return is not zero
     */
    public static boolean isNotZero(Vector3f vector3f) {
        return !isZero(vector3f);
    }

    /**
     * Checks this vector is zero
     * @param vector vector
     * @return is zero
     */
    public static boolean isZero(Vector3f vector) {
        return isSimilar(vector, ZERO_VECTOR);
    }

    /**
     * Converts a 32-bit float to IEEE 754 half-precision bits.
     *
     * @param value source float
     * @return half-float bit pattern stored in a short
     */
    @Contract(pure = true)
    public static short floatToHalf(float value) {
        int bits = Float.floatToIntBits(value);

        int sign = (bits >>> 16) & 0x8000;
        int exp = ((bits >>> 23) & 0xFF) - 127 + 15;
        int mant = bits & 0x7FFFFF;

        if (((bits >>> 23) & 0xFF) == 0xFF) {
            if (mant == 0) return (short) (sign | 0x7C00);
            return (short) (sign | 0x7E00);
        }
        if (exp >= 0x1F) return (short) (sign | 0x7C00);
        if (exp <= 0) {
            if (exp < -10) return (short) sign;

            mant |= 0x800000;
            int shift = 14 - exp;
            int halfMant = mant >> shift;

            int roundBit = 1 << (shift - 1);
            if ((mant & roundBit) != 0 && ((mant & (roundBit - 1)) != 0 || (halfMant & 1) != 0)) halfMant++;

            return (short) (sign | halfMant);
        }
        int halfExp = exp << 10;
        int halfMant = mant >> 13;

        if ((mant & 0x00001000) != 0) {
            halfMant++;
            if ((halfMant & 0x0400) != 0) {
                halfMant = 0;
                halfExp += 0x0400;
                if (halfExp >= 0x7C00) return (short) (sign | 0x7C00);
            }
        }
        return (short) (sign | halfExp | halfMant);
    }
}
