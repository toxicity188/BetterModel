/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import com.google.gson.JsonElement
import kr.toxicity.model.api.data.blueprint.BlueprintImage
import kr.toxicity.model.api.data.raw.ModelData

fun BlueprintImage.toByteArray(): ByteArray {
    return image
}

fun JsonElement.toByteArray(): ByteArray = ModelData.GSON.toJson(this).toByteArray()
