/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.scheduler;

/**
 * A scheduled task of BetterModel
 */
public interface ModelTask {

    /**
     * Checks whether cancellation has been requested.
     * @return {@code true} if the task was cancelled
     */
    boolean isCancelled();

    /**
     * Requests cancellation of future executions.
     */
    void cancel();
}
