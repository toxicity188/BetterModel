/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelConfig;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.entity.BasePlayer;
import kr.toxicity.model.api.manager.PlayerManager;
import kr.toxicity.model.api.nms.PlayerChannelHandler;
import kr.toxicity.model.api.platform.PlatformLocation;
import kr.toxicity.model.api.platform.PlatformPlayer;
import kr.toxicity.model.api.platform.PlatformWorld;
import kr.toxicity.model.api.scheduler.ModelTask;
import kr.toxicity.model.api.tracker.EntityProperty;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EntityUtilTest {
    private static final PlatformWorld WORLD = new PlatformWorld() {};
    private static final Location EYE = new Location(10, 64, -10, 0, 0, WORLD);
    private boolean enabled = true;
    private double minSight = 5;

    @BeforeEach
    void registerPlatform() {
        var config = (BetterModelConfig) Proxy.newProxyInstance(
            getClass().getClassLoader(),
            new Class<?>[] {BetterModelConfig.class},
            (_, method, _) -> switch (method.getName()) {
                case "sightTrace" -> enabled;
                case "minSight" -> minSight;
                case "maxSight" -> 80.0;
                default -> throw new AssertionError(method);
            }
        );
        BetterModel.register(stub(BetterModelPlatform.class, Map.of("config", config)));
    }

    @Test
    void wrapsYawAndRejectsTargetsBehindTheCamera() {
        for (var yaw : new int[] {-541, -179, 179, 541}) {
            var filter = EntityUtil.sightFilter(EYE.rotate(yaw, 0));
            assertTrue(filter.test(EYE.add(0, 0, -20)));
            assertFalse(filter.test(EYE.add(0, 0, 20)));
        }
        var filter = EntityUtil.sightFilter(EYE.rotate(90, 45));
        assertTrue(filter.test(EYE.add(-20, -20, 0)));
        assertFalse(filter.test(EYE.add(20, 20, 0)));
    }

    @Test
    void verticalViewKeepsTargetsAcrossTheYawSeam() {
        for (var sign : new int[] {-1, 1}) {
            var filter = EntityUtil.sightFilter(EYE.rotate(0, sign * 90));
            assertTrue(filter.test(EYE.add(0, -sign * 20, -2)));
            assertFalse(filter.test(EYE.add(0, sign * 20, 2)));
            var edge = EYE.add(40, -sign * 20, 0);
            assertTrue(filter.test(edge));
            assertFalse(EntityUtil.sightFilter(EYE.rotate(90, sign * 90)).test(edge));
        }
    }

    @Test
    void testsBothFrustumPlanesAtScreenCorners() {
        var filter = EntityUtil.sightFilter(EYE);
        for (var x : new int[] {-1, 1}) {
            for (var y : new int[] {-1, 1}) {
                assertTrue(filter.test(EYE.add(x * 50, y * 28, 20)));
                assertTrue(filter.test(EYE.add(x * 54, y * 31, 20)));
                assertFalse(filter.test(EYE.add(x * 57, y * 28, 20)));
                assertFalse(filter.test(EYE.add(x * 50, y * 33, 20)));
            }
        }
    }

    @Test
    void preservesDistanceAndWorldBoundaries() {
        var filter = EntityUtil.sightFilter(EYE);
        assertTrue(filter.test(EYE.add(0, 0, -5)));
        assertFalse(filter.test(EYE.add(0, 0, -5.001)));
        assertTrue(filter.test(EYE.add(0, 0, 80)));
        assertFalse(filter.test(EYE.add(0, 0, 80.001)));
        minSight = -5;
        assertFalse(filter.test(EYE.add(0, 0, -4)));
        var other = new Location(10, 64, -10, 0, 0, new PlatformWorld() {});
        assertFalse(filter.test(other));
        enabled = false;
        assertTrue(filter.test(other));
    }

    @Test
    void customNamesUseTheirOwnDistanceAndAimLimits() {
        enabled = false;
        var filter = EntityUtil.sightFilter(EYE);
        assertTrue(filter.isCustomNameVisible(EYE.add(0, 0, 5)));
        assertFalse(filter.isCustomNameVisible(EYE.add(0, 0, 5.001)));
        assertFalse(filter.isCustomNameVisible(EYE.add(0, 0, -1)));
        assertFalse(filter.isCustomNameVisible(new Location(10, 64, -9, 0, 0, new PlatformWorld() {})));
        assertTrue(filter.isCustomNameVisible(EYE.add(0.70, 0.70, 4)));
        assertFalse(filter.isCustomNameVisible(EYE.add(0.71, 0, 4)));
        assertFalse(filter.isCustomNameVisible(EYE.add(0, 0.71, 4)));
    }

    @Test
    void customNamesFollowTheCameraAtVerticalPitch() {
        for (var sign : new int[] {-1, 1}) {
            var filter = EntityUtil.sightFilter(EYE.rotate(0, sign * 90));
            assertTrue(filter.isCustomNameVisible(EYE.add(0, -sign * 4, -0.5)));
            assertFalse(filter.isCustomNameVisible(EYE.add(0, -sign * 4, -1)));
        }
    }

    @Test
    void nametagsReuseTheViewerWithoutReadingTheBaseLocation() {
        var id = UUID.randomUUID();
        var player = stub(PlatformPlayer.class, Map.of("uuid", id, "eyeLocation", EYE));
        var base = stub(BasePlayer.class, Map.of("uuid", id, "platform", player));
        var channel = stub(PlayerChannelHandler.class, Map.of("base", base));
        var manager = stub(PlayerManager.class, Map.of("player", channel));
        BetterModel.register(stub(BetterModelPlatform.class, Map.of("manager", manager)));

        assertTrue(EntityProperty.isCustomNameVisible(player, EYE.add(0, 0, 5)));
        // The second nametag must not need another player lookup.
        registerPlatform();
        assertFalse(EntityProperty.isCustomNameVisible(player, EYE.add(0, 0, -4)));
    }

    private static <T> @NotNull T stub(@NotNull Class<T> type, @NotNull Map<String, ?> values) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (_, method, _) -> {
            if (!values.containsKey(method.getName())) throw new AssertionError(method);
            return values.get(method.getName());
        }));
    }

    private record Location(
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        @NotNull PlatformWorld world
    ) implements PlatformLocation {
        private @NotNull Location rotate(float yaw, float pitch) {
            return new Location(x, y, z, yaw, pitch, world);
        }

        @Override
        public @NotNull Location add(double dx, double dy, double dz) {
            return new Location(x + dx, y + dy, z + dz, yaw, pitch, world);
        }

        @Override
        public @NotNull ModelTask task(@NotNull Runnable runnable) {
            throw new AssertionError();
        }

        @Override
        public @NotNull ModelTask taskLater(long delay, @NotNull Runnable runnable) {
            throw new AssertionError();
        }
    }
}
