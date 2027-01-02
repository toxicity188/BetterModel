/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit.compatibility.mythicmobs.mechanic

import io.lumine.mythic.api.config.MythicLineConfig
import io.lumine.mythic.api.skills.INoTargetSkill
import io.lumine.mythic.api.skills.SkillMetadata
import io.lumine.mythic.api.skills.SkillResult
import kr.toxicity.model.api.texture.TextureIdentifier
import kr.toxicity.model.bukkit.compatibility.mythicmobs.*
import kr.toxicity.model.script.TextureScript

internal class TextureMechanic(mlc: MythicLineConfig) : AbstractSkillMechanic(mlc), INoTargetSkill {

    private val model = mlc.modelPlaceholder
    private val predicate = mlc.bonePredicateNullable
    private val texture = mlc.toPlaceholderString(arrayOf("texture", "t")) {
        it?.let(TextureIdentifier::of)
    }

    override fun cast(p0: SkillMetadata): SkillResult {
        val args = p0.toPlaceholderArgs()
        val tex = texture(args) ?: return SkillResult.CONDITION_FAILED
        return p0.toTracker(model(args))?.let {
            TextureScript(
                predicate(args),
                tex
            ).accept(it)
            SkillResult.SUCCESS
        } ?: SkillResult.CONDITION_FAILED
    }
}
