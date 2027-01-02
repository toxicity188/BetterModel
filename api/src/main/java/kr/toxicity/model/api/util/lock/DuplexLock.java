/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.lock;

import org.jetbrains.annotations.Nullable;

import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

/**
 * Duplex lock
 */
public final class DuplexLock {
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * Runs the supplier while holding the read lock and releases it even if the supplier throws.
     * @param supplier the operation to run
     * @param <T> the result type
     * @return the supplier result, which may be {@code null}
     */
    public <T extends @Nullable Object> T accessToReadLock(Supplier<T> supplier) {
        var readLock = lock.readLock();
        readLock.lock();
        try {
            return supplier.get();
        } finally {
            readLock.unlock();
        }
    }

    /**
     * Runs the supplier while holding the write lock and releases it even if the supplier throws.
     * @param supplier the operation to run
     * @param <T> the result type
     * @return the supplier result, which may be {@code null}
     */
    public <T extends @Nullable Object> T accessToWriteLock(Supplier<T> supplier) {
        var writeLock = lock.writeLock();
        writeLock.lock();
        try {
            return supplier.get();
        } finally {
            writeLock.unlock();
        }
    }
}
