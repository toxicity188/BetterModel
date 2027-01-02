/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.pack;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.UnmodifiableView;

import java.io.File;
import java.security.MessageDigest;
import java.util.*;
import java.util.stream.Stream;

/**
 * Represents the result of a pack building process.
 * <p>
 * This class holds the generated pack metadata, the output directory, and the collection of generated resources (assets and overlays).
 * It also provides methods to calculate the pack hash and check for changes.
 * </p>
 *
 * @since 1.15.2
 */
@RequiredArgsConstructor
public final class PackResult {
    private final PackMeta meta;
    private final @Nullable File directory;
    private final SortedMap<PackOverlay, SortedSet<PackByte>> overlays = new TreeMap<>();
    private final SortedSet<PackByte> assets = new TreeSet<>();
    private final SortedSet<PackByte> assetsView = Collections.unmodifiableSortedSet(assets);

    private final long creationTime = System.currentTimeMillis();
    private boolean frozen = false;
    private boolean changed = false;
    private volatile @Nullable UUID uuid;

    /**
     * Adds a resource to the result.
     *
     * @param overlay the overlay the resource belongs to (or null for base assets)
     * @param packByte the resource data
     * @throws IllegalStateException if the result is frozen
     * @since 1.15.2
     */
    @ApiStatus.Internal
    public void set(@Nullable PackOverlay overlay, PackByte packByte) {
        if (frozen) throw new IllegalStateException("result is frozen.");
        if (overlay == null) {
            synchronized (assets) {
                assets.add(packByte);
            }
            return;
        }
        synchronized (overlays) {
            overlays.computeIfAbsent(overlay, _ -> new TreeSet<>()).add(packByte);
        }
    }

    /**
     * Freezes the result, preventing further modifications.
     *
     * @since 1.15.2
     */
    public void freeze() {
        freeze(false);
    }

    /**
     * Checks if the pack content has changed.
     *
     * @return true if changed, false otherwise
     * @since 1.15.2
     */
    public boolean changed() {
        return changed;
    }

    /**
     * Freezes the result and sets the changed status.
     *
     * @param changed whether the pack content has changed
     * @throws IllegalStateException if the result is already frozen
     * @since 1.15.2
     */
    public void freeze(boolean changed) {
        if (frozen) throw new IllegalStateException("result is frozen.");
        frozen = true;
        this.changed = changed;
    }

    /**
     * Returns the pack metadata.
     *
     * @return the pack metadata
     * @since 1.15.2
     */
    public PackMeta meta() {
        return meta;
    }

    /**
     * Returns the output directory of the pack.
     *
     * @return the directory, or null if not applicable
     * @since 1.15.2
     */
    public @Nullable File directory() {
        return directory;
    }

    /**
     * Derives a UUID from the SHA-256 digest of the resources in stream order.
     * The result is cached once the pack is frozen. If hashing fails, a random UUID is used.
     *
     * @return the hash UUID
     * @since 1.15.2
     */
    public UUID hash() {
        UUID hash;
        if ((hash = uuid) != null) return hash;
        synchronized (this) {
            if ((hash = uuid) != null) return hash;
            try {
                var sha = MessageDigest.getInstance("SHA-256");
                stream().map(PackByte::bytes).forEach(sha::update);
                hash = UUID.nameUUIDFromBytes(sha.digest());
            } catch (Exception e) {
                hash = UUID.randomUUID();
            }
            if (frozen) uuid = hash;
            return hash;
        }
    }

    /**
     * Returns the total number of resources in the pack.
     *
     * @return the size
     * @since 1.15.2
     */
    public int size() {
        return assets.size() + overlays.values().stream().mapToInt(Set::size).sum();
    }

    /**
     * Returns the time elapsed since the result was created.
     *
     * @return the elapsed time in milliseconds
     * @since 1.15.2
     */
    public long time() {
        return System.currentTimeMillis() - creationTime;
    }

    /**
     * Returns the overlays in stream order, excluding unassigned base assets.
     * <pre>{@code
     * for (var overlay : result.overlayKeys()) {
     *     var files = result.overlays(overlay);
     * }
     * }</pre>
     *
     * @return a live, unmodifiable view of the overlay keys
     * @since 3.9.0
     */
    @ApiStatus.Internal
    public @UnmodifiableView Set<PackOverlay> overlayKeys() {
        return Collections.unmodifiableSet(overlays.keySet());
    }

    /**
     * Returns the resources for a specific overlay.
     *
     * @param overlay the overlay
     * @return an unmodifiable view of the overlay resources, or an empty set if the overlay has no resources
     * @since 1.15.2
     */
    @UnmodifiableView
    public SortedSet<PackByte> overlays(PackOverlay overlay) {
        var get = overlays.get(overlay);
        return get != null ? Collections.unmodifiableSortedSet(get) : Collections.emptySortedSet();
    }

    /**
     * Returns a stream of all resources in the pack.
     *
     * @return the stream of resources
     * @since 1.15.2
     */
    public Stream<PackByte> stream() {
        return Stream.concat(
            overlays.values().stream().flatMap(Collection::stream),
            assets.stream()
        );
    }

    /**
     * Returns the base assets of the pack.
     *
     * @return an unmodifiable view of the base pack assets
     * @since 1.15.2
     */
    @UnmodifiableView
    public SortedSet<PackByte> assets() {
        return assetsView;
    }
}
