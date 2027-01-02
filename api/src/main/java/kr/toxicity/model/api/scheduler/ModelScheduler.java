/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.scheduler;

/**
 * Schedules work outside the server tick thread.
 */
public interface ModelScheduler {

    /**
     * Schedules one asynchronous execution without an initial delay.
     * @param runnable work that can run asynchronously
     * @return a handle for cancellation
     */
    ModelTask asyncTask(Runnable runnable);

    /**
     * Schedules one asynchronous execution after the given delay.
     * @param delay the initial delay in Minecraft ticks
     * @param runnable work that can run asynchronously
     * @return a handle for cancellation
     */
    ModelTask asyncTaskLater(long delay, Runnable runnable);

    /**
     * Schedules repeated asynchronous execution after an initial delay.
     * <pre>{@code
     * ModelTask task = scheduler.asyncTaskTimer(0, 20, action);
     * task.cancel();
     * }</pre>
     * @param delay the initial delay in Minecraft ticks
     * @param period the interval between executions in Minecraft ticks
     * @param runnable work that can run asynchronously
     * @return a handle for cancellation
     */
    ModelTask asyncTaskTimer(long delay, long period, Runnable runnable);
}
