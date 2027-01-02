/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.mount;

import kr.toxicity.model.api.platform.PlatformLivingEntity;
import kr.toxicity.model.api.platform.PlatformPlayer;
import org.jetbrains.annotations.Contract;
import org.joml.Vector3f;

/**
 * A mount controller of hit-box
 */
public interface MountController {

    /**
     * Moves entity by player's input
     * @param player passenger
     * @param entity target
     * @param input input vector
     * @param travelVector travel vector
     * @return movement
     */
    Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector);

    /**
     * Moves entity by player's input on the fly
     * @param player passenger
     * @param entity target
     * @param input input vector
     * @param travelVector travel vector
     * @return movement
     */
    default Vector3f moveOnFly(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
        return move(player, entity, input, travelVector).mul(1.5F);
    }

    /**
     * Moves entity by player's input by type
     * @param type type
     * @param player passenger
     * @param entity target
     * @param input input vector
     * @param travelVector travel vector
     * @return movement
     */
    default Vector3f move(MoveType type, PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
        return switch (type) {
            case DEFAULT -> move(player, entity, input, travelVector);
            case FLY -> moveOnFly(player, entity, input, travelVector);
        };
    }

    /**
     * Checks some player can mount
     * @return can mount
     */
    default boolean canMount() {
        return true;
    }

    /**
     * Checks some player can dismount by self (right-click or sneak)
     * @return can dismount by self
     */
    default boolean canDismountBySelf() {
        return true;

    }

    /**
     * Checks some player can control
     * @return can control
     */
    default boolean canControl() {
        return true;
    }

    /**
     * Checks some player can jump
     * @return can jump
     */
    default boolean canJump() {
        return true;
    }

    /**
     * Checks some player can fly
     * @return can fly
     */
    default boolean canFly() {
        return false;
    }

    /**
     * Checks can rider damage this entity
     * @return can damage
     */
    default boolean canBeDamagedByRider() {
        return false;
    }

    /**
     * Movement type
     */
    enum MoveType {
        /**
         * On the ground
         */
        DEFAULT,
        /**
         * On fly
         */
        FLY
    }

    /**
     * Creates modifier of this controller
     * @return modifier
     */
    @Contract("-> new")
    default Modifier modifier() {
        return new Modifier(this);
    }

    /**
     * Modifier
     */
    class Modifier {

        private final MountController source;

        private boolean canMount;
        private boolean canDismountBySelf;
        private boolean canControl;
        private boolean canJump;
        private boolean canFly;
        private boolean canBeDamagedByRider;

        /**
         * Modifier of a source
         * @param controller source
         */
        private Modifier(MountController controller) {
            this.source = controller;
            canMount = controller.canMount();
            canDismountBySelf = controller.canDismountBySelf();
            canControl = controller.canControl();
            canJump = controller.canJump();
            canFly = controller.canFly();
        }

        /**
         * Sets some player can dismount by self (right-click or sneak)
         * @param canDismountBySelf can dismount
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canDismountBySelf(boolean canDismountBySelf) {
            this.canDismountBySelf = canDismountBySelf;
            return this;
        }

        /**
         * Sets some player can mount
         * @param canMount can mount
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canMount(boolean canMount) {
            this.canMount = canMount;
            return this;
        }

        /**
         * Sets some player can control
         * @param canControl can control
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canControl(boolean canControl) {
            this.canControl = canControl;
            return this;
        }

        /**
         * Sets some player can fly
         * @param canFly can fly
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canFly(boolean canFly) {
            this.canFly = canFly;
            return this;
        }

        /**
         * Sets some player can jump
         * @param canJump can jump
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canJump(boolean canJump) {
            this.canJump = canJump;
            return this;
        }

        /**
         * Sets can rider damage this entity
         * @param canBeDamagedByRider can be damaged by rider
         * @return self
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Modifier canBeDamagedByRider(boolean canBeDamagedByRider) {
            this.canBeDamagedByRider = canBeDamagedByRider;
            return this;
        }

        /**
         * Builds controller with modified value
         * @return modified controller
         */
        @Contract(value = "-> new", pure = true)
        public MountController build() {
            return new MountController() {
                @Override
                public Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
                    return source.move(player, entity, input, travelVector);
                }

                @Override
                public boolean canDismountBySelf() {
                    return canDismountBySelf;
                }

                @Override
                public boolean canControl() {
                    return canControl;
                }

                @Override
                public boolean canFly() {
                    return canFly;
                }

                @Override
                public boolean canJump() {
                    return canJump;
                }

                @Override
                public boolean canMount() {
                    return canMount;
                }

                @Override
                public boolean canBeDamagedByRider() {
                    return canBeDamagedByRider;
                }
            };
        }
    }
}
