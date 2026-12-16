/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.util

import kr.toxicity.model.api.BetterModel
import kr.toxicity.model.api.BetterModelPlatform
import net.kyori.adventure.audience.Audience
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VersionsTest {
    @Test
    fun disabledNotificationsSkipLookupButManualCheckStillRunsAsynchronously() {
        val tasks = mutableListOf<Runnable>()
        fun stub(type: Class<*>): Any = Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { _, method, args ->
            when (method.name) {
                "config", "scheduler" -> stub(method.returnType)
                "versionCheck" -> false
                "asyncTask" -> {
                    tasks += args.single() as Runnable
                    stub(method.returnType)
                }
                else -> error("Unexpected call before async execution: $method")
            }
        }
        BetterModel.register(stub(BetterModelPlatform::class.java) as BetterModelPlatform)

        assertTrue(versionNotifications().isEmpty())
        assertTrue(tasks.isEmpty())
        Audience.empty().sendVersionInfo()
        assertEquals(1, tasks.size)
    }
}
