/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.data.blueprint;

import kr.toxicity.model.api.data.Float3;
import kr.toxicity.model.api.data.blueprint.BlueprintElement.Cube;
import kr.toxicity.model.api.util.MathUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class CubeRotationGroups {

    private static final double ANGLE_RADIANS = Math.toRadians(0.001);
    private static final double DOT_EPSILON = 1 - Math.cos(ANGLE_RADIANS / 2);
    private static final Float3[] ELEMENT_ROTATIONS = Stream.concat(
        Stream.of(Float3.ZERO),
        IntStream.of(1, -1, 2, -2)
            .mapToObj(step -> step * MathUtil.ROTATION_DEGREE)
            .flatMap(angle -> Stream.of(
                new Float3(angle, 0, 0),
                new Float3(0, angle, 0),
                new Float3(0, 0, angle)
            ))
    ).toArray(Float3[]::new);
    private static final Quaterniond[] ELEMENT_QUATERNIONS = Stream.of(ELEMENT_ROTATIONS)
        .map(CubeRotationGroups::quaternion)
        .toArray(Quaterniond[]::new);

    // A shared display rotation cancels out of the absolute dot product of two cubes.
    private static final double[] ELEMENT_DOTS = Stream.of(ELEMENT_QUATERNIONS)
        .flatMapToDouble(a -> Stream.of(ELEMENT_QUATERNIONS).mapToDouble(b -> MathUtil.dot(a, b)))
        .distinct()
        .toArray();

    private CubeRotationGroups() {}

    static @NotNull List<Model> group(@NotNull List<Cube> cubes) {
        if (cubes.isEmpty()) return List.of();
        if (cubes.stream().allMatch(cube -> MathUtil.checkValidDegree(cube.rotation()))) {
            return List.of(new Model(new Quaternionf(), cubes.stream()
                .map(cube -> new Element(cube, cube.rotation()))
                .toList()));
        }

        var distinct = new LinkedHashMap<Vector3f, Rotation>();
        var order = new Rotation[cubes.size()];
        for (var i = 0; i < cubes.size(); i++) {
            var angles = cubes.get(i).rotation();
            order[i] = distinct.computeIfAbsent(angles.toVector(), _ -> new Rotation(angles));
        }

        var models = new ArrayList<Model>();
        var remaining = distinct.sequencedValues();
        var relative = new Quaterniond();
        var counts = new int[ELEMENT_QUATERNIONS.length];
        while (!remaining.isEmpty()) {
            var first = remaining.removeFirst();
            var inverse = bestInverse(first, remaining, counts);
            var model = new Model(new Quaternionf(inverse).conjugate(), new ArrayList<>());
            first.model = model;
            models.add(model);
            remaining.removeIf(rotation -> {
                var element = elementRotation(inverse.mul(rotation.value, relative));
                if (element == null) return false;
                rotation.model = model;
                rotation.element = element;
                return true;
            });
        }

        for (var i = 0; i < order.length; i++) {
            var rotation = order[i];
            rotation.model.elements.add(new Element(cubes.get(i), rotation.element));
        }
        return List.copyOf(models);
    }

    private static @NotNull Quaterniond bestInverse(
        @NotNull Rotation first,
        @NotNull Collection<Rotation> remaining,
        int @NotNull [] counts
    ) {
        // Cube = display * element, so inverse display = first element * inverse first cube.
        Arrays.fill(counts, 0);
        var inverse = first.value.conjugate(new Quaterniond());
        var delta = new Quaterniond();
        var relative = new Quaterniond();
        var original = elementRotation(first.value);
        var identityCount = original == null ? -1 : 0;
        for (var rotation : remaining) {
            var other = rotation.value;
            if (identityCount >= 0 && elementRotation(other) != null) identityCount++;
            if (!canShareDisplay(first.value, other)) continue;
            inverse.mul(other, delta);
            for (var j = 0; j < counts.length; j++) {
                if (elementRotation(ELEMENT_QUATERNIONS[j].mul(delta, relative)) != null) counts[j]++;
            }
        }

        var best = 0;
        for (var i = 1; i < counts.length; i++) {
            if (counts[i] > counts[best]) best = i;
        }
        if (identityCount >= counts[best]) {
            first.element = original;
            return inverse.identity();
        }
        first.element = ELEMENT_ROTATIONS[best];
        return ELEMENT_QUATERNIONS[best].mul(inverse, inverse);
    }

    private static boolean canShareDisplay(@NotNull Quaterniond first, @NotNull Quaterniond other) {
        var dot = (float) Math.abs(MathUtil.dot(first, other));
        // The half-angle cosine changes by at most half the angular error in radians.
        for (var allowed : ELEMENT_DOTS) {
            if (MathUtil.isSimilar(dot, (float) allowed, (float) (ANGLE_RADIANS / 2))) return true;
        }
        return false;
    }

    private static @Nullable Float3 elementRotation(@NotNull Quaterniond relative) {
        for (var i = 0; i < ELEMENT_QUATERNIONS.length; i++) {
            if (MathUtil.isSimilar(relative, ELEMENT_QUATERNIONS[i], DOT_EPSILON)) return ELEMENT_ROTATIONS[i];
        }
        return null;
    }

    private static @NotNull Quaterniond quaternion(@NotNull Float3 angles) {
        return new Quaterniond().rotationZYX(
            Math.toRadians(angles.z()),
            Math.toRadians(angles.y()),
            Math.toRadians(angles.x())
        );
    }

    private static final class Rotation {
        private final @NotNull Quaterniond value;
        private Model model;
        private Float3 element;

        private Rotation(@NotNull Float3 angles) {
            value = quaternion(angles);
        }
    }

    record Model(@NotNull Quaternionf identifier, @NotNull List<Element> elements) {}

    record Element(@NotNull Cube cube, @NotNull Float3 rotation) {}
}
