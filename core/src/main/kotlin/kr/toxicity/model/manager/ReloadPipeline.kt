/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.manager

import kr.toxicity.model.manager.debug.ReloadIndicator
import kr.toxicity.model.util.PLATFORM
import kr.toxicity.model.util.parallelIOThreadPool
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger

class ReloadPipeline(
    private val indicators: List<ReloadIndicator>
) : AutoCloseable {

    enum class Stage(val fallback: String) {
        STARTING("Starting..."),
        GENERAL("Importing general models..."),
        PLAYER("Importing player models..."),
        GENERATING("Generating files...")
    }

    var status = Stage.STARTING
    private var target: String? = null
    private val pool = parallelIOThreadPool()

    private val current = AtomicInteger()
    var goal = 0
        set(value) {
            field = value
            current.set(0)
        }

    fun progress(target: String): Int {
        this.target = target
        return current.incrementAndGet()
    }

    fun <T> forEachParallel(list: List<T>, sizeAssume: (T) -> Long, block: (T) -> Unit) {
        pool.forEachParallel(list, sizeAssume, block)
    }

    internal fun forEachIndex(size: Int, block: (Int) -> Unit) = pool.forEachIndex(size, block)

    fun <T, R> mapParallel(list: List<T>, sizeAssume: (T) -> Long, block: (T) -> R?): List<R> {
        return Collections.synchronizedList(ArrayList<R>(list.size)).apply {
            forEachParallel(list, sizeAssume) { t ->
                block(t)?.let { add(it) }
            }
        }
    }

    private val task = PLATFORM.scheduler().asyncTaskTimer(1, 1) {
        current.get().run {
            Status(
                if (goal > 0) toFloat() / goal.toFloat() else 0F,
                this,
                goal,
                status,
                target
            )
        }.run {
            indicators.forEach {
                it status this
            }
        }
    }

    data class Status(
        val progress: Float,
        val current: Int,
        val goal: Int,
        val stage: Stage,
        val target: String?
    )

    override fun close() {
        task.cancel()
        indicators.forEach(ReloadIndicator::close)
        pool.close()
    }
}
