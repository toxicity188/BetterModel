/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.raw;

import com.google.gson.annotations.SerializedName;
import kr.toxicity.model.api.animation.Timed;
import kr.toxicity.model.api.animation.keyframe.KeyframeAxis;
import kr.toxicity.model.api.animation.keyframe.KeyframeCompileContext;
import kr.toxicity.model.api.animation.keyframe.KeyframePoint;
import kr.toxicity.model.api.animation.keyframe.KeyframeVector;
import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.util.interpolator.VectorInterpolator;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Represents a single keyframe in an animation timeline.
 * <p>
 * A keyframe defines the state of a bone (position, rotation, or scale) at a specific time,
 * along with interpolation data (linear, catmull-rom, bezier) to smooth transitions.
 * </p>
 *
 * @param channel the channel this keyframe affects (position, rotation, scale)
 * @param dataPoints the list of data points (values) for this keyframe
 * @param bezierLeftTime the time offset for the left bezier handle
 * @param bezierLeftValue the value offset for the left bezier handle
 * @param bezierRightTime the time offset for the right bezier handle
 * @param bezierRightValue the value offset for the right bezier handle
 * @param interpolation the interpolation type (e.g., linear, catmullrom, bezier)
 * @param second the keyframe position in seconds
 * @since 1.15.2
 */
@ApiStatus.Internal
public record ModelKeyframe(
    @Nullable KeyframeChannel channel,
    @SerializedName("data_points") @NotNull List<ModelDatapoint> dataPoints,
    @SerializedName("bezier_left_time") @Nullable Float3 bezierLeftTime,
    @SerializedName("bezier_left_value") @Nullable Float3 bezierLeftValue,
    @SerializedName("bezier_right_time") @Nullable Float3 bezierRightTime,
    @SerializedName("bezier_right_value") @Nullable Float3 bezierRightValue,
    @Nullable VectorInterpolator interpolation,
    @SerializedName("time") float second
) implements Timed {

    /**
     * Checks if this keyframe contains any data points.
     *
     * @return true if data points exist, false otherwise
     * @since 1.15.2
     */
    public boolean hasPoint() {
        return !dataPoints.isEmpty();
    }

    /**
     * Returns the first data point in the list.
     *
     * @return the first data point
     * @throws java.util.NoSuchElementException if the list is empty
     * @since 1.15.2
     */
    public @NotNull ModelDatapoint point() {
        return dataPoints.getFirst();
    }

    /**
     * Converts the first data point into an animation point using the same axis mapping
     * for the data point and the Bézier handle value offsets. Position and rotation
     * channels use this overload.
     *
     * <pre>{@code
     * var point = keyframe.point(context, axis);
     * }</pre>
     *
     * @param context the model loading context and animation blend weight
     * @param axis the axis mapping applied to the vector and Bézier value offsets
     * @return the animation point for this keyframe
     * @throws java.util.NoSuchElementException if this keyframe has no data points
     * @see #point(ModelAnimation.AnimationContext, KeyframeAxis, Function)
     * @since 3.7.0
     */
    public @NotNull KeyframePoint point(@NotNull ModelAnimation.AnimationContext context, @NotNull KeyframeAxis axis) {
        return point(context, axis, axis);
    }

    /**
     * Converts the first data point into an animation point with a separate mapping
     * for Bézier handle value offsets. Scale channels apply the scale axis mapping
     * to the data point and use the identity mapping to preserve the handle value offsets.
     * <p>
     * The animation blend weight multiplies only the mapped data point components.
     * Handle time offsets retain their original values, and missing handle vectors
     * default to zero.
     * <pre>{@code
     * var point = keyframe.point(context, KeyframeAxis.SCALE, value -> value);
     * }</pre>
     *
     * @param context the model loading context and animation blend weight
     * @param axis the axis mapping applied to the data point
     * @param bezier the mapping applied to each present Bézier handle value offset
     * @return an animation point for this keyframe
     * @throws java.util.NoSuchElementException if this keyframe has no data points
     * @since 3.9.0
     */
    public @NotNull KeyframePoint point(@NotNull ModelAnimation.AnimationContext context, @NotNull KeyframeAxis axis, @NotNull Function<Vector3f, Vector3f> bezier) {
        var model = context.model();
        var blendWeight = context.blendWeight();
        var vec = point().toVector(model);
        var handles = new KeyframePoint.BezierConfig(
            Optional.ofNullable(bezierLeftTime).map(Float3::toVector).orElse(new Vector3f()),
            Optional.ofNullable(bezierLeftValue).map(Float3::toVector).map(bezier).orElse(new Vector3f()),
            Optional.ofNullable(bezierRightTime).map(Float3::toVector).orElse(new Vector3f()),
            Optional.ofNullable(bezierRightValue).map(Float3::toVector).map(bezier).orElse(new Vector3f())
        );
        Function<KeyframeCompileContext, KeyframeVector> compile = ctx -> model.trySupply(
            () -> vec.compile(ctx).withAxis(axis).weight(blendWeight.compile(ctx)),
            ex -> new ModelLoadContext.Fallback<>(KeyframeVector.ZERO, "Unable to parse this keyframe: " + vec + ", Reason: " + ex.getMessage())
        );
        return vec.isConstant() && blendWeight.isConstant()
            ? KeyframePoint.fixed(compile.apply(new KeyframeCompileContext(second)), second, handles, interpolation())
            : KeyframePoint.runtime(compile, second, handles, interpolation());
    }

    /**
     * Returns the interpolation type for this keyframe.
     *
     * @return the interpolation type, defaulting to {@link VectorInterpolator#LINEAR} if null
     * @since 1.15.2
     */
    @Override
    public @NotNull VectorInterpolator interpolation() {
        return interpolation != null ? interpolation : VectorInterpolator.LINEAR;
    }

    /**
     * Returns the channel this keyframe affects.
     *
     * @return the channel, defaulting to {@link KeyframeChannel#NOT_FOUND} if null
     * @since 1.15.2
     */
    @Override
    public @NotNull KeyframeChannel channel() {
        return channel != null ? channel : KeyframeChannel.NOT_FOUND;
    }
}
