/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.function;

import kr.toxicity.model.api.bone.BoneTag;
import kr.toxicity.model.api.bone.RenderedBone;
import kr.toxicity.model.api.data.blueprint.BlueprintElement;
import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Bone predicate
 */
public interface BonePredicate extends Predicate<RenderedBone> {

    /**
     * True
     */
    BonePredicate TRUE = from(_ -> true);

    /**
     * False
     */
    BonePredicate FALSE = from(_ -> false);

    /**
     * Matches a bone name without regard to case.
     * <pre>{@code
     * var weapon = BonePredicate.name("weapon").withChildren();
     * tracker.update(TrackerUpdateAction.enchant(true), weapon);
     * }</pre>
     * @param name the name without tag prefixes
     * @return a builder for selecting how descendants are matched
     */
    static Builder name(String name) {
        return b -> b.name().name().equalsIgnoreCase(name);
    }

    /**
     * Creates a predicate that matches bones originating from a specific {@link BlueprintElement} class type.
     *
     * <pre>{@code
     * BonePredicate predicate = BonePredicate.derivedFrom(BlueprintElement.BoundingBox.class);
     * }</pre>
     *
     * @param elementClass the target element class to match against
     * @return a predicate builder checking if {@code b.isDerivedFrom(elementClass)} is true
     * @since 3.6.0
     */
    static Builder derivedFrom(Class<? extends BlueprintElement> elementClass) {
        return b -> b.isDerivedFrom(elementClass);
    }

    /**
     * Matches a bone carrying any of the supplied tags.
     * @param tags one or more tags to test
     * @return a builder that retains the tag array
     * @throws IllegalArgumentException if no tags are supplied
     */
    static Builder tag(BoneTag... tags) {
        if (tags.length == 0) throw new IllegalArgumentException("tags cannot be empty.");
        return b -> b.name().tagged(tags);
    }

    @Override
    boolean test(RenderedBone bone);

    @Override
    BonePredicate and(Predicate<? super RenderedBone> other);

    @Override
    BonePredicate or(Predicate<? super RenderedBone> other);

    @Override
    BonePredicate negate();

    /**
     * Should apply at children bone too
     * @return apply at children
     */
    State applyAtChildren();

    /**
     * Gets bone predicate
     * @param predicate predicate
     * @return bone predicate
     */
    static BonePredicate from(Predicate<RenderedBone> predicate) {
        return of(State.NOT_SET, predicate);
    }

    /**
     * Gets bone predicate
     * @param applyAtChildren apply at children
     * @param predicate predicate
     * @return bone predicate
     */
    static BonePredicate of(State applyAtChildren, Predicate<RenderedBone> predicate) {
        Objects.requireNonNull(predicate, "predicate cannot be null.");
        return new Packed(applyAtChildren, predicate);
    }

    /**
     * Packed value
     * @param applyAtChildren apply at children
     * @param predicate predicate
     */
    record Packed(State applyAtChildren, Predicate<RenderedBone> predicate) implements BonePredicate {
        @Override
        public boolean test(RenderedBone bone) {
            return predicate.test(bone);
        }

        @Override
        public BonePredicate and(Predicate<? super RenderedBone> other) {
            Objects.requireNonNull(other);
            return of(applyAtChildren, t -> predicate.test(t) && other.test(t));
        }

        @Override
        public BonePredicate or(Predicate<? super RenderedBone> other) {
            Objects.requireNonNull(other);
            return of(applyAtChildren, t -> predicate.test(t) || other.test(t));
        }

        @Override
        public BonePredicate negate() {
            return of(applyAtChildren, t -> !predicate.test(t));
        }
    }

    /**
     * children bone state
     */
    enum State {
        /**
         * Apply with children too
         */
        TRUE,
        /**
         * Doesn't apply children
         */
        FALSE,
        /**
         * Ignore parent's result
         */
        NOT_SET
    }

    /**
     * Gets children predicate
     * @param parentSuccess result at parent bone
     * @return bone predicate
     */
    @ApiStatus.Internal
    default BonePredicate children(boolean parentSuccess) {
        return parentSuccess ? switch (applyAtChildren()) {
            case TRUE -> BonePredicate.TRUE;
            case FALSE -> BonePredicate.FALSE;
            case NOT_SET -> this;
        } : this;
    }

    /**
     * Builder
     */
    @FunctionalInterface
    interface Builder extends Predicate<RenderedBone> {

        /**
         * Tests each descendant independently, even if its parent matches.
         * @return bone predicate
         */
        default BonePredicate notSet() {
            return build(State.NOT_SET);
        }

        /**
         * Includes descendants of a matching bone without testing them individually.
         * @return bone predicate
         */
        default BonePredicate withChildren() {
            return build(State.TRUE);
        }

        /**
         * Excludes descendants once a bone matches.
         * @return bone predicate
         */
        default BonePredicate withoutChildren() {
            return build(State.FALSE);
        }

        /**
         * Builds with child state
         * @param state state
         * @return bone predicate
         */
        default BonePredicate build(State state) {
            return of(state, this);
        }

        @Override
        default Builder and(Predicate<? super RenderedBone> other) {
            return bone -> test(bone) && other.test(bone);
        }

        @Override
        default Builder or(Predicate<? super RenderedBone> other) {
            return bone -> test(bone) || other.test(bone);
        }

        @Override
        default Builder negate() {
            return bone -> !test(bone);
        }
    }
}
