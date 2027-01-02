/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.script

import kr.toxicity.model.api.script.AnimationScript
import kr.toxicity.model.api.texture.TextureUpdateCommand
import kr.toxicity.model.api.tracker.Tracker
import kr.toxicity.model.api.tracker.TrackerUpdateAction
import kr.toxicity.model.api.util.function.BonePredicate

/**
 * Runs a texture command on matching bones, for example with `updatetexture{command=shuffle}`.
 *
 * @since 3.9.0
 */
class UpdateTextureScript(
    private val predicate: BonePredicate,
    private val command: TextureUpdateCommand,
) : AnimationScript {

    override fun accept(tracker: Tracker) {
        tracker.update(TrackerUpdateAction.updateTexture(command), predicate)
    }

    override fun isSync(): Boolean = false

    companion object {
        /**
         * Resolves a script or mechanic command name without regard to case.
         *
         * @param name command name, for example `init`
         * @return matching command, or null for a missing or unknown name
         * @since 3.9.0
         */
        fun parseCommand(name: String?): TextureUpdateCommand? =
            TextureUpdateCommand.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
    }
}
