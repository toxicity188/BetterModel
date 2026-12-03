/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.texture;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import it.unimi.dsi.fastutil.ints.IntLists;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.Unmodifiable;
import org.jetbrains.annotations.UnmodifiableView;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

import static kr.toxicity.model.api.util.CollectionUtil.associate;

/**
 * Assigns one custom model data float slot to each non-default texture group.
 * For example, {@code skin:winter} and {@code eyes:blue} can be selected together.
 *
 * @param indexMap texture groups keyed by namespace
 * @since 3.9.0
 */
public record TextureIndexer(@NotNull @Unmodifiable Map<String, Index> indexMap) {

    /**
     * Indexes groups and paths in encounter order, skipping the default namespace.
     *
     * @param collection textures in model order
     * @param function extracts each texture identifier
     * @param <T> texture type
     * @return index for the model
     * @since 3.9.0
     */
    public static <T> @NotNull TextureIndexer of(@NotNull Collection<T> collection, @NotNull Function<T, TextureIdentifier> function) {
        var map = new HashMap<String, IndexBuilder>();
        var index = new AtomicInteger();
        for (T t : collection) {
            var get = function.apply(t);
            if (get.hasNamespace()) map.computeIfAbsent(get.namespace(), _ -> new IndexBuilder(index.getAndIncrement())).add(get.path());
        }
        return new TextureIndexer(associate(
            map.entrySet(),
            Map.Entry::getKey,
            entry -> entry.getValue().build()
        ));
    }

    /**
     * Looks up a texture group.
     *
     * @param namespace group name, for example {@code skin}
     * @return group index, or {@code null} for an unknown group
     * @since 3.9.0
     */
    public @Nullable Index index(@NotNull String namespace) {
        return indexMap.get(namespace);
    }

    /**
     * Counts independently selectable groups.
     *
     * @return number of float slots
     * @since 3.9.0
     */
    public int size() {
        return indexMap.size();
    }

    /**
     * Selects the first texture in every group.
     *
     * @return independent, mutable selection
     * @since 3.9.0
     */
    public @NotNull TextureModelData newModelData() {
        return new TextureModelData(
            maxIndexes(),
            (identifier, list) -> {
                var index = index(identifier.namespace());
                if (index == null) return false;
                var value = index.value(identifier.path());
                if (value < 0) return false;
                list.set(index.sequence, value);
                return true;
            }
        );
    }

    /**
     * Collects group sizes in map iteration order.
     *
     * @return exclusive upper bounds for texture indexes
     * @since 3.9.0
     */
    public @NotNull @UnmodifiableView IntList maxIndexes() {
        var list = new IntArrayList(size());
        for (Index value : indexMap.values()) {
            list.add(value.size());
        }
        return IntLists.unmodifiable(list);
    }

    /**
     * Enumerates all combinations, with one value per group slot. Two groups with
     * two and three paths respectively produce six combinations.
     *
     * @return selection vectors, or an empty collection when no groups exist
     * @since 3.9.0
     */
    public @NotNull Collection<IntList> cartesian() {
        if (indexMap.isEmpty()) return Collections.emptyList();
        var size = indexMap.size();
        var max = new int[size];
        var arr = new int[size];
        for (Index index : indexMap.values()) {
            max[index.sequence()] = index.size();
        }
        var result = new ArrayList<IntList>();
        while (true) {
            result.add(IntList.of(arr.clone()));
            int i = size - 1;
            while (i >= 0) {
                if (++arr[i] < max[i]) break;
                arr[i--] = 0;
            }
            if (i < 0) break;
        }
        return result;
    }

    @RequiredArgsConstructor
    private static final class IndexBuilder {
        final int sequence;
        @NotNull final Object2IntMap<String> indexer = new Object2IntOpenHashMap<>();

        private int counter;

        void add(@NotNull String path) {
            indexer.put(path, counter++);
        }

        @NotNull Index build() {
            indexer.defaultReturnValue(-1);
            return new Index(sequence, Object2IntMaps.unmodifiable(indexer));
        }
    }

    /**
     * Maps texture paths in one group to selection values.
     *
     * @param sequence position in the custom model data float list
     * @param indexer path-to-value mapping
     * @since 3.9.0
     */
    public record Index(
        int sequence,
        @NotNull @UnmodifiableView Object2IntMap<String> indexer
    ) {
        /**
         * Looks up a texture path.
         *
         * @param path texture name within the group
         * @return mapped value, or the mapping's default return value for an absent path
         * @since 3.9.0
         */
        public int value(@NotNull String path) {
            return indexer.getInt(path);
        }

        /**
         * Counts paths in this group.
         *
         * @return number of indexed paths
         * @since 3.9.0
         */
        public int size() {
            return indexer.size();
        }
    }
}
