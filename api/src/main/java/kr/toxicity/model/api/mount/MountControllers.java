/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.mount;

import kr.toxicity.model.api.platform.PlatformLivingEntity;
import kr.toxicity.model.api.platform.PlatformPlayer;
import org.joml.Vector3f;

/**
 * Builtin mount controllers
 */
public enum MountControllers implements MountController {
    /**
     * Invalid
     */
    INVALID {
        @Override
        public Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
            return new Vector3f();
        }

        @Override
        public boolean canMount() {
            return false;
        }
    },
    /**
     * None
     */
    NONE {
        @Override
        public Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
            return new Vector3f();
        }

        @Override
        public boolean canControl() {
            return false;
        }
    },
    /**
     * Walk
     */
    WALK {
        @Override
        public Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
            input.normalize();
            input.y = 0;
            input.x = input.x * 0.5F;
            if (input.z <= 0.0F) {
                input.z *= 0.25F;
            }
            return input;
        }
    },
    /**
     * Fly
     */
    FLY {
        @Override
        public Vector3f move(PlatformPlayer player, PlatformLivingEntity entity, Vector3f input, Vector3f travelVector) {
            input.normalize();
            input.x = input.x * 0.5F;
            if (input.z <= 0.0F) {
                input.z *= 0.25F;
            }
            return input;
        }

        @Override
        public boolean canFly() {
            return true;
        }
    }
}
