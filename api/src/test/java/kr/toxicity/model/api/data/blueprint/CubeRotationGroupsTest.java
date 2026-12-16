/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelConfig;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.bone.BoneName;
import kr.toxicity.model.api.config.PackConfig;
import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.data.Float4;
import kr.toxicity.model.api.data.blueprint.BlueprintElement.Cube;
import kr.toxicity.model.api.data.raw.ModelResolution;
import kr.toxicity.model.api.pack.PackObfuscator;
import kr.toxicity.model.api.platform.PlatformAdapter;
import kr.toxicity.model.api.platform.PlatformItemStack;
import kr.toxicity.model.api.platform.PlatformItemTransform;
import kr.toxicity.model.api.texture.TextureIdentifier;
import kr.toxicity.model.api.util.MathUtil;
import kr.toxicity.model.api.version.MinecraftVersion;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CubeRotationGroupsTest {

    private static final Float3 GROUP_ORIGIN = new Float3(1, 2, -3);
    private static final BlueprintFace FACE = new BlueprintFace(
        new BlueprintUV(BlueprintUV.NORTH, new Float4(0, 0, 16, 16), 0, 0),
        null,
        null,
        null,
        null,
        null
    );

    @BeforeEach
    void registerPlatform() {
        registerPlatform(PackConfig.DEFAULT);
    }

    private static void registerPlatform(@NotNull PackConfig pack) {
        var config = stub(BetterModelConfig.class, Map.of("namespace", "bettermodel", "pack", pack));
        var air = stub(PlatformItemStack.class, Map.of());
        var adapter = stub(PlatformAdapter.class, Map.of("air", air));
        BetterModel.register(stub(BetterModelPlatform.class, Map.of(
            "config", config,
            "adapter", adapter,
            "version", MinecraftVersion.V1_21_11
        )));
    }

    @Test
    void legacyConstructorsKeepSingleAxisOutput() {
        var cubes = cubes(xRotations(0, 22.5F));
        var original = models(cubes);
        var elements = original.getFirst().getAsJsonArray("elements");
        assertFalse(elements.get(0).getAsJsonObject().has("rotation"));
        var rotation = elements.get(1).getAsJsonObject().getAsJsonObject("rotation");
        assertEquals(Set.of("axis", "angle", "origin"), rotation.keySet());
        assertEquals("x", rotation.get("axis").getAsString());
        assertEquals(22.5F, rotation.get("angle").getAsFloat());
        assertEquals(new Float3(8, 10, 15), vector(rotation.getAsJsonArray("origin")));
        var legacy = new PackConfig(true, BlueprintRotationMode.LEGACY);
        assertEquals(legacy, new PackConfig(true));
        assertEquals(legacy, PackConfig.from("use-obfuscation"::equals));
        registerPlatform(legacy);
        assertEquals(original, models(cubes));
    }

    @Test
    void autoKeepsItsLegacyContextsOnlyForOlderVersions() {
        var contexts = EnumSet.of(PlatformItemTransform.HEAD);
        var auto = new BlueprintRotationMode.Auto(contexts);
        contexts.clear();
        var legacy = auto.resolve(MinecraftVersion.V1_21_10);
        assertSame(auto.legacy(), legacy);
        assertEquals(Set.of(PlatformItemTransform.HEAD), legacy.displayContext());
        assertThrows(UnsupportedOperationException.class, () -> legacy.displayContext().clear());
        assertSame(BlueprintRotationMode.Free.INSTANCE, auto.resolve(MinecraftVersion.V1_21_11));
        assertTrue(auto.displayContext().isEmpty());
    }

    @Test
    void autoUsesFreeForDeferredJsonEvenAfterConfigReload() {
        registerPlatform(new PackConfig(true, BlueprintRotationMode.AUTO));
        var group = group(cubes(List.of(Float3.ZERO, new Float3(23, 27, 31))));
        var result = group.buildModernJson(obfuscator(), context());
        assertNotNull(result);
        assertEquals(1, result.models().size());
        registerPlatform(PackConfig.DEFAULT);
        var model = result.models().getFirst().buildJson("").getAsJsonObject();
        assertFalse(model.has("display"));
        var element = model.getAsJsonArray("elements").get(1).getAsJsonObject();
        assertEquals(Set.of("x", "y", "z", "origin"), element.getAsJsonObject("rotation").keySet());
    }

    @Test
    void legacyWritesOnlyConfiguredMinecraftDisplayKeys() {
        var cubes = cubes(xRotations(90));
        var original = models(cubes).getFirst();
        var fixed = original.getAsJsonObject("display").getAsJsonObject("fixed");
        assertEquals(Set.of("fixed"), original.getAsJsonObject("display").keySet());
        var contexts = EnumSet.allOf(PlatformItemTransform.class);
        registerPlatform(new PackConfig(true, BlueprintRotationMode.LEGACY, contexts));
        contexts.clear();
        var model = models(cubes).getFirst();
        assertEquals(original.get("elements"), model.get("elements"));
        var display = model.getAsJsonObject("display");
        assertEquals(Set.of(
            "fixed",
            "head",
            "gui",
            "ground",
            "firstperson_lefthand",
            "firstperson_righthand",
            "thirdperson_lefthand",
            "thirdperson_righthand",
            "on_shelf"
        ), display.keySet());
        for (var value : display.entrySet()) assertEquals(fixed, value.getValue());
        registerPlatform(new PackConfig(true, BlueprintRotationMode.LEGACY, Set.of(PlatformItemTransform.GUI)));
        assertEquals(Set.of("gui"), models(cubes).getFirst().getAsJsonObject("display").keySet());
    }

    @Test
    void platformTransformIdsMatchMinecraftAndNoneHasNoDisplayEntry() {
        assertEquals(List.of(
            "none",
            "thirdperson_lefthand",
            "thirdperson_righthand",
            "firstperson_lefthand",
            "firstperson_righthand",
            "head",
            "gui",
            "ground",
            "fixed",
            "on_shelf"
        ), Stream.of(PlatformItemTransform.values()).map(PlatformItemTransform::key).toList());
        assertEquals(EnumSet.complementOf(EnumSet.of(PlatformItemTransform.NONE)), PlatformItemTransform.from(_ -> true));
        var mode = new BlueprintRotationMode.Legacy(Set.of(PlatformItemTransform.NONE));
        assertTrue(mode.displayContext().isEmpty());
    }

    @Test
    void emptyLegacyContextsSkipInversePivotCorrection() {
        registerPlatform(new PackConfig(true, BlueprintRotationMode.LEGACY, Set.of()));
        var model = models(cubes(xRotations(90))).getFirst();
        assertFalse(model.has("display"));
        var element = model.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(new Float3(4.75F, 6.75F, 13.75F), vector(element.getAsJsonArray("from")));
        assertEquals(new Float3(8.25F, 11.25F, 19.25F), vector(element.getAsJsonArray("to")));
    }

    @Test
    void freePreservesScaledPivotsAndOriginalAnglesInOneModel() {
        var cube = new Cube(
            "rotated",
            new Float3(-31, 0, 5),
            new Float3(-15, 12, 13),
            0.5F,
            new Float3(23.25F, -37, 89.9F),
            new Float3(-9, 6, 3),
            FACE,
            7,
            true
        );
        var cubes = List.of(cubes(xRotations(0)).getFirst(), cube);
        assertEquals(2, models(cubes).size());
        registerPlatform(new PackConfig(true, BlueprintRotationMode.FREE));
        var models = models(cubes);
        assertEquals(1, models.size());
        var model = models.getFirst();
        assertFalse(model.has("display"));
        var elements = model.getAsJsonArray("elements");
        assertEquals(2, elements.size());
        assertFalse(elements.get(0).getAsJsonObject().has("rotation"));
        var element = elements.get(1).getAsJsonObject();
        var rotation = element.getAsJsonObject("rotation");
        assertEquals(Set.of("x", "y", "z", "origin"), rotation.keySet());
        assertEquals(23.25F, rotation.get("x").getAsFloat());
        assertEquals(-37F, rotation.get("y").getAsFloat());
        assertEquals(89.9F, rotation.get("z").getAsFloat());
        assertEquals(new Float3(3, 10, 11), vector(rotation.getAsJsonArray("origin")));
        assertEquals(new Float3(-8.25F, 6.75F, 11.75F), vector(element.getAsJsonArray("from")));
        assertEquals(new Float3(0.25F, 13.25F, 16.25F), vector(element.getAsJsonArray("to")));
        assertEquals(7, element.get("light_emission").getAsInt());
        assertEquals(elements.get(0).getAsJsonObject().get("faces"), element.get("faces"));
    }

    @Test
    void freeKeepsSmallNonzeroAngles() {
        registerPlatform(new PackConfig(true, BlueprintRotationMode.FREE));
        var model = models(cubes(xRotations(0.000001F))).getFirst();
        var rotation = model.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("rotation");
        assertEquals(0.000001F, rotation.get("x").getAsFloat());
        assertEquals(0F, rotation.get("y").getAsFloat());
        assertEquals(0F, rotation.get("z").getAsFloat());
    }

    @Test
    void mergesFourRotationsAroundTheSameAxis() {
        var models = models(cubes(xRotations(22.5F, 45, 67.5F, 90)));
        assertEquals(1, models.size());
        var elements = models.getFirst().getAsJsonArray("elements");
        var angles = IntStream.range(0, elements.size())
            .mapToObj(i -> elementRotation(elements.get(i).getAsJsonObject()).x())
            .toList();
        assertEquals(List.of(-22.5F, 0F, 22.5F, 45F), angles);
    }

    @Test
    void keepsOverlappingRotationsInTwoStableGroups() {
        var rotations = cubes(xRotations(0, 45, 67.5F, 90, 112.5F, 135, 180));
        var cubes = Stream.concat(rotations.stream(), rotations.stream()).toList();
        var models = models(cubes);
        assertEquals(2, models.size());
        assertEquals(cubes.size(), models.stream().mapToInt(model -> model.getAsJsonArray("elements").size()).sum());
        assertEquals(models, models(cubes));
    }

    @Test
    void preservesEncounterOrderAndRestoresEveryRotation() {
        var cubes = cubes(xRotations(0, 91, 90, 91, 360, 136, 90));
        var groups = CubeRotationGroups.group(cubes);
        assertEquals(2, groups.size());
        assertEquals(groups, CubeRotationGroups.group(cubes));
        assertEquals(List.of("cube_0", "cube_2", "cube_4", "cube_6"), names(groups.getFirst()));
        assertEquals(List.of("cube_1", "cube_3", "cube_5"), names(groups.getLast()));
        for (var model : groups) {
            for (var element : model.elements()) {
                assertTrue(MathUtil.checkValidDegree(element.rotation()));
                var actual = model.identifier().mul(element.rotation().toQuaternionZYX(), new Quaternionf());
                var expected = element.cube().rotation().toQuaternionZYX();
                var point = new Vector3f(3, -7, 11);
                assertTrue(MathUtil.isSimilar(
                    actual.transform(new Vector3f(point)),
                    expected.transform(point),
                    0.001F * 0.001F
                ));
            }
        }
    }

    @Test
    void preservesMixedAxisRenderingAndOffCenterPivotsNearGimbalLock() {
        var identifier = new Float3(30, 89.9F, 17).toQuaternionXYZ();
        var cubes = cubes(List.of(
            zyxDegrees(identifier.mul(new Float3(-22.5F, 0, 0).toQuaternionZYX(), new Quaternionf())),
            zyxDegrees(identifier.mul(new Float3(0, 22.5F, 0).toQuaternionZYX(), new Quaternionf())),
            zyxDegrees(identifier.mul(new Float3(0, 0, -45).toQuaternionZYX(), new Quaternionf()))
        ));
        var models = models(cubes);
        assertEquals(1, models.size());
        var model = models.getFirst();
        var display = vector(model.getAsJsonObject("display").getAsJsonObject("fixed").getAsJsonArray("rotation"))
            .toQuaternionXYZ();
        var elements = model.getAsJsonArray("elements");
        assertEquals(cubes.size(), elements.size());
        for (var i = 0; i < elements.size(); i++) {
            var cube = cubes.get(i);
            var element = elements.get(i).getAsJsonObject();
            var relative = elementRotation(element);
            assertTrue(MathUtil.checkValidDegree(relative));
            var pivot = element.has("rotation")
                ? vector(element.getAsJsonObject("rotation").getAsJsonArray("origin")) : Float3.ZERO;
            for (var corner : List.of("from", "to")) {
                var actual = vector(element.getAsJsonArray(corner)).minus(pivot)
                    .rotate(relative.toQuaternionZYX()).plus(pivot).minus(Float3.CENTER).rotate(display);
                var point = corner.equals("from")
                    ? cube.from().minus(new Float3(cube.inflate()))
                    : cube.to().plus(new Float3(cube.inflate()));
                var expected = point.minus(cube.origin()).rotate(cube.rotation().toQuaternionZYX())
                    .plus(cube.origin()).minus(GROUP_ORIGIN);
                assertTrue(
                    MathUtil.isSimilar(actual.toVector(), expected.toVector()),
                    () -> "Expected " + expected + ", got " + actual
                );
            }
        }
    }

    @Test
    void matchesEquivalentQuaternionsAndWritesExactLegalAngles() {
        var models = models(cubes(xRotations(337.50003F, 360, 382.5F)));
        assertEquals(1, models.size());
        var elements = models.getFirst().getAsJsonArray("elements");
        assertEquals(new Float3(-22.5F, 0, 0), elementRotation(elements.get(0).getAsJsonObject()));
        assertEquals(Float3.ZERO, elementRotation(elements.get(1).getAsJsonObject()));
        assertEquals(new Float3(22.5F, 0, 0), elementRotation(elements.get(2).getAsJsonObject()));
    }

    @Test
    void groupsOppositeQuaternionSignsWithinOneThousandthOfADegree() {
        assertEquals(1, CubeRotationGroups.group(cubes(xRotations(0, 360, -360))).size());
        assertEquals(1, CubeRotationGroups.group(cubes(xRotations(0, 450.0009F))).size());
        assertEquals(2, CubeRotationGroups.group(cubes(xRotations(0, 450.0011F))).size());
        assertEquals(2, CubeRotationGroups.group(cubes(xRotations(0, 0.0011F))).size());
    }

    @Test
    void keepsIncompatibleRotationsSeparate() {
        assertEquals(2, CubeRotationGroups.group(cubes(xRotations(180, 179.98744F))).size());
        assertEquals(2, models(cubes(xRotations(0, 91))).size());
        assertEquals(2, models(cubes(xRotations(0, 89.99F))).size());
        assertEquals(2, models(cubes(List.of(Float3.ZERO, new Float3(23, 27, 31)))).size());
    }

    @Test
    void ignoresCubesWithNoTexturedFacesWhenGrouping() {
        var untextured = new Cube(
            "untextured",
            GROUP_ORIGIN,
            GROUP_ORIGIN.plus(new Float3(1)),
            0,
            new Float3(23, 27, 31),
            GROUP_ORIGIN,
            BlueprintFace.EMPTY,
            null,
            true
        );
        assertNull(group(List.of(untextured)).buildModernJson(obfuscator(), context()));
        assertEquals(1, models(List.of(untextured, cubes(xRotations(90)).getFirst())).size());
        registerPlatform(new PackConfig(true, BlueprintRotationMode.FREE));
        assertNull(group(List.of(untextured)).buildModernJson(obfuscator(), context()));
    }

    private static @NotNull List<String> names(@NotNull BlueprintRotationMode.Model model) {
        return model.elements().stream().map(element -> element.cube().name()).toList();
    }

    private static <T> @NotNull T stub(@NotNull Class<T> type, @NotNull Map<String, ?> results) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (_, method, _) -> {
            if (results.containsKey(method.getName())) return results.get(method.getName());
            throw new UnsupportedOperationException(method.getName());
        }));
    }

    private static @NotNull List<Float3> xRotations(float @NotNull ... angles) {
        return IntStream.range(0, angles.length).mapToObj(i -> new Float3(angles[i], 0, 0)).toList();
    }

    private static @NotNull List<Cube> cubes(@NotNull List<Float3> rotations) {
        return IntStream.range(0, rotations.size())
            .mapToObj(i -> new Cube(
                "cube_" + i,
                new Float3(i - 2, 1, 3),
                new Float3(i + 1, 5, 8),
                0.25F,
                rotations.get(i),
                new Float3(i, 4, 4),
                FACE,
                null,
                true
            ))
            .toList();
    }

    private static @NotNull List<JsonObject> models(@NotNull List<Cube> cubes) {
        var result = group(cubes).buildModernJson(obfuscator(), context());
        assertNotNull(result);
        return result.models().stream()
            .map(model -> model.buildJson("").getAsJsonObject())
            .toList();
    }

    private static @NotNull BlueprintElement.Group group(@NotNull List<Cube> cubes) {
        return new BlueprintElement.Group(
            new UUID(0, 0),
            new BoneName(Set.of(), "group", "group"),
            GROUP_ORIGIN,
            Float3.ZERO,
            List.copyOf(cubes),
            true
        );
    }

    private static @NotNull PackObfuscator.Pair obfuscator() {
        return PackObfuscator.pair(PackObfuscator.NONE, PackObfuscator.NONE);
    }

    private static @NotNull BlueprintLoadContext context() {
        var texture = new BlueprintTexture(
            TextureIdentifier.of("texture"),
            BlueprintTexture.RenderMode.DEFAULT,
            new byte[0],
            16,
            16,
            16,
            16,
            true,
            1,
            false
        );
        return new BlueprintLoadContext("model", new ModelResolution(16, 16), List.of(texture));
    }

    private static @NotNull Float3 elementRotation(@NotNull JsonObject element) {
        if (!element.has("rotation")) return Float3.ZERO;
        var rotation = element.getAsJsonObject("rotation");
        var angle = rotation.get("angle").getAsFloat();
        return switch (rotation.get("axis").getAsString()) {
            case "x" -> new Float3(angle, 0, 0);
            case "y" -> new Float3(0, angle, 0);
            case "z" -> new Float3(0, 0, angle);
            default -> throw new AssertionError(rotation);
        };
    }

    private static @NotNull Float3 zyxDegrees(@NotNull Quaternionf rotation) {
        // Invert XYZ to obtain ZYX without JOML 1.10.5's getEulerAnglesZYX sign error.
        return MathUtil.toMinecraftDegree(rotation.conjugate(new Quaternionf())).times(-1);
    }

    private static @NotNull Float3 vector(@NotNull JsonArray array) {
        return new Float3(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }
}
