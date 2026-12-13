/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.platform.PlatformLocation;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

import static java.lang.Math.*;
import static org.joml.Math.cosFromSin;
import static org.joml.Math.sin;

/**
 * Utility class for entity-related calculations, primarily visibility checks.
 * <p>
 * This class provides methods to determine if an entity is within a player's field of view
 * or render distance, optimizing client-side rendering performance.
 * </p>
 *
 * @since 2.0.0
 */
@ApiStatus.Internal
public final class EntityUtil {

    /**
     * Private initializer to prevent instantiation.
     */
    private EntityUtil() {
        throw new RuntimeException();
    }


    // Use a wide vertical FOV because the server does not know the client's projection.
    private static final double VERTICAL_SLOPE = tan(toRadians(110) / 2);
    private static final double HORIZONTAL_SLOPE = VERTICAL_SLOPE * (16.0 / 9.0);
    private static final double SIGHT_RADIUS = 2;
    /**
     * In point threshold of user screen.
     */
    private static final double IN_POINT_THRESHOLD = toRadians(10);
    private static final double IN_POINT_SLOPE = tan(IN_POINT_THRESHOLD);

    /**
     * Calculates the render distance in blocks based on the server's view distance.
     *
     * @return the render distance
     * @since 2.0.0
     */
    public static double renderDistance() {
        return BetterModel.platform().adapter().serverViewDistance() << 3;
    }

    /**
     * Calculates the entity model view radius based on the server's view distance.
     *
     * @return the view radius
     * @since 2.0.0
     */
    public static float entityModelViewRadius() {
        return (float) BetterModel.platform().adapter().serverViewDistance() / 4;
    }

    /**
     * Captures the eye location and rotation for repeated visibility checks.
     * For example, use {@code targets.filter(EntityUtil.sightFilter(eye))}.
     *
     * @param eye the player's eye location snapshot
     * @return a filter that reads the current sight settings for each target
     * @since 3.9.0
     */
    public static @NotNull Camera sightFilter(@NotNull PlatformLocation eye) {
        return new Camera(eye);
    }

    /**
     * A viewer's eye position and rotation shared by model and nametag checks.
     * For example, use {@code EntityUtil.sightFilter(eye).test(target)}.
     *
     * @since 3.9.0
     */
    public static final class Camera implements Predicate<PlatformLocation> {
        private final PlatformLocation eye;
        private final double sinYaw;
        private final double cosYaw;
        private final double sinPitch;
        private final double cosPitch;

        /**
         * Captures the camera rotation for the supplied eye position.
         *
         * @param eye the viewer's eye location snapshot
         * @since 3.9.0
         */
        public Camera(@NotNull PlatformLocation eye) {
            this.eye = eye;
            var yaw = toRadians(eye.yaw());
            var pitch = toRadians(eye.pitch());
            sinYaw = sin(yaw);
            cosYaw = cosFromSin(sinYaw, yaw);
            sinPitch = sin(pitch);
            cosPitch = cosFromSin(sinPitch, pitch);
        }

        @Override
        public boolean test(@NotNull PlatformLocation target) {
            var manager = BetterModel.config();
            return !manager.sightTrace() || intersects(target, manager.minSight(), manager.maxSight(), false);
        }

        /**
         * Checks the target from the viewer's eyes without the model's visibility margin.
         *
         * @param target the model's base location
         * @return true when the target is within five blocks and ten degrees of the crosshair on each axis
         * @since 3.9.0
         */
        public boolean isCustomNameVisible(@NotNull PlatformLocation target) {
            return intersects(target, 0, 5, true);
        }

        private boolean intersects(@NotNull PlatformLocation target, double minSight, double maxSight, boolean inPoint) {
            if (!eye.world().equals(target.world())) return false;

            var dx = target.x() - eye.x();
            var dy = target.y() - eye.y();
            var dz = target.z() - eye.z();
            var distanceSquared = fma(dx, dx, fma(dy, dy, dz * dz));
            if (maxSight < 0 || distanceSquared > maxSight * maxSight) return false;
            if (!inPoint && minSight >= 0 && distanceSquared <= minSight * minSight) return true;

            var horizontal = dz * cosYaw - dx * sinYaw;
            var depth = horizontal * cosPitch - dy * sinPitch;
            if (depth <= 0) return false;

            var side = dx * cosYaw + dz * sinYaw;
            var up = dy * cosPitch + horizontal * sinPitch;
            if (inPoint) return max(abs(side), abs(up)) <= depth * IN_POINT_SLOPE;
            return intersectsPlanes(side, depth, HORIZONTAL_SLOPE) && intersectsPlanes(up, depth, VERTICAL_SLOPE);
        }

        private static boolean intersectsPlanes(double offset, double depth, double slope) {
            // The plane normal has squared length 1 + slope². Only square positive distances outside the plane.
            var outside = abs(offset) - depth * slope;
            return outside <= 0 || outside * outside <= SIGHT_RADIUS * SIGHT_RADIUS * (1 + slope * slope);
        }
    }

    /**
     * Checks if a player can see a target entity based on sight tracing configuration.
     *
     * @param player the player's location
     * @param target the target entity's location
     * @return true if the target is visible, false otherwise
     * @since 2.0.0
     * @deprecated Reuse {@link #sightFilter(PlatformLocation)} and call {@link Camera#test(PlatformLocation)}.
     */
    @Deprecated(since = "3.9.0")
    public static boolean canSee(@NotNull PlatformLocation player, @NotNull PlatformLocation target) {
        return sightFilter(player).test(target);
    }

    /**
     * Checks if a target entity's custom name is visible to a player.
     *
     * @param player the player's eye location
     * @param target the target entity's location
     * @return true if the custom name is visible, false otherwise
     * @since 2.0.0
     * @deprecated Reuse {@link #sightFilter(PlatformLocation)} and call {@link Camera#isCustomNameVisible(PlatformLocation)}.
     */
    @Deprecated(since = "3.9.0")
    public static boolean isCustomNameVisible(@NotNull PlatformLocation player, @NotNull PlatformLocation target) {
        return sightFilter(player).isCustomNameVisible(target);
    }

    /**
     * Checks if a target entity is directly in the player's crosshair (point of view).
     *
     * @param player the player's location
     * @param target the target entity's location
     * @return true if the target is in the player's point of view
     * @since 2.0.0
     * @deprecated For nametags, use {@code sightFilter(eye).isCustomNameVisible(target)}.
     * The camera also checks the world and limits the range to five blocks.
     */
    @Deprecated(since = "3.9.0")
    public static boolean isInPoint(@NotNull PlatformLocation player, @NotNull PlatformLocation target) {
        return isInDegree(player, target, IN_POINT_THRESHOLD, IN_POINT_THRESHOLD);
    }

    private static boolean isInDegree(@NotNull PlatformLocation player, @NotNull PlatformLocation target, double ty, double tz) {
        var playerYaw = toRadians(player.yaw());
        var playerPitch = -toRadians(player.pitch());

        var dz = target.z() - player.z();
        var dy = target.y() - player.y();
        var dx = target.x() - player.x();

        var ry = abs(atan2(dy, hypot(dz, dx)) - playerPitch);
        var rz = abs(atan2(-dx, dz) - playerYaw);
        return (ry <= ty || ry >= TAU - ty) && (rz <= tz || rz >= TAU - tz);
    }
}
