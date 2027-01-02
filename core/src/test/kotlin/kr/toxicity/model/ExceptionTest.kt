/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model

import kr.toxicity.model.manager.ScriptManagerImpl
import kr.toxicity.model.util.ifNull
import kr.toxicity.model.util.toJsonElement
import kotlin.test.Test
import kotlin.test.assertFailsWith

class ExceptionTest {

    @Test
    fun rejectsInvalidScriptNames() {
        assertFailsWith<IllegalArgumentException> {
            ScriptManagerImpl.addBuilder("invalid_name") { error("Builder must not run") }
        }
    }

    @Test
    fun rejectsUnsupportedNestedJsonValues() {
        assertFailsWith<IllegalArgumentException> { listOf(Any()).toJsonElement() }
    }

    @Test
    fun reportsMissingValuesAsInvalidState() {
        val missing: String? = null
        assertFailsWith<IllegalStateException> { missing.ifNull { "Missing version" } }
    }
}
