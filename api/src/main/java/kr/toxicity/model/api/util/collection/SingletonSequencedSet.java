/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util.collection;

import org.jetbrains.annotations.Unmodifiable;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * An unmodifiable sequenced set containing one element.
 *
 * @param <E> the element type
 */
@Unmodifiable
public final class SingletonSequencedSet<E> extends AbstractSet<E> implements SequencedSet<E> {

    private final E element;
    private final Set<E> delegate;

    /**
     * Creates a sequenced set whose first and last elements are the same.
     *
     * @param element the sole element
     * @param <E> the element type
     * @return the singleton set
     */
    public static <E> SingletonSequencedSet<E> of(E element) {
        return new SingletonSequencedSet<>(element);
    }

    private SingletonSequencedSet(E element) {
        this.element = element;
        this.delegate = Collections.singleton(element);
    }

    public int size() {
        return 1;
    }

    public boolean contains(Object o) {
        return element.equals(o);
    }

    public Iterator<E> iterator() {
        return delegate.iterator();
    }


    // Override default methods for Collection
    @Override
    public Spliterator<E> spliterator() {
        return delegate.spliterator();
    }

    @Override
    public void forEach(Consumer<? super E> action) {
        action.accept(element);
    }

    @Override
    public boolean removeIf(Predicate<? super E> filter) {
        throw new UnsupportedOperationException();
    }

    @Override
    public Stream<E> stream() {
        return Stream.of(element);
    }

    @Override
    public Stream<E> parallelStream() {
        return stream();
    }

    // Override default methods for SequencedCollection
    @Override
    public E getFirst() {
        return element;
    }

    @Override
    public E getLast() {
        return element;
    }

    @Override
    public E removeFirst() {
        throw new UnsupportedOperationException();
    }

    @Override
    public E removeLast() {
        throw new UnsupportedOperationException();
    }

    @Override
    @Unmodifiable
    public SequencedSet<E> reversed() {
        return this;
    }
}
