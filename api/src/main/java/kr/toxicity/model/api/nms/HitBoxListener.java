/*
 * This source file is part of BetterModel.
 * Copyright (c) 2024 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.nms;

import com.google.common.collect.ImmutableMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import kr.toxicity.model.api.event.hitbox.*;
import kr.toxicity.model.api.platform.PlatformEntity;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static kr.toxicity.model.api.util.CollectionUtil.newAddressingMap;

/**
 * Listens for events related to a {@link HitBox}, such as damage, interaction, and mounting.
 * <p>
 * This interface allows for custom behavior when a hitbox is interacted with.
 * </p>
 *
 * @since 1.15.2
 */
public interface HitBoxListener {

    /**
     * An empty listener that does nothing.
     * @since 1.15.2
     */
    HitBoxListener EMPTY = builder().build();

    /**
     * Creates a new builder for {@link HitBoxListener}.
     *
     * @return a new builder
     * @since 1.15.2
     */
    @Contract(value = "-> new", pure = true)
    static Builder builder() {
        return new Builder(newAddressingMap(), null);
    }

    /**
     * Builder for {@link HitBoxListener}.
     *
     * @since 1.15.2
     */
    final class Builder {

        private final Map<Class<? extends HitBoxEvent>, Consumer<?>> listeners;
        private @Nullable Consumer<HitBox> syncConsumer;

        /**
         * Private initializer.
         */
        private Builder(
            Map<Class<? extends HitBoxEvent>, Consumer<?>> listeners,
            @Nullable Consumer<HitBox> syncConsumer
        ) {
            this.listeners = listeners;
            this.syncConsumer = syncConsumer;
        }

        /**
         * Adds a handler for the specified hitbox event class.
         *
         * @param eventClass event class
         * @param consumer event consumer
         * @param <T> event type
         * @return this builder
         * @since 2.1.0
         */
        @SuppressWarnings("unchecked")
        @Contract(value = "_, _ -> this", mutates = "this")
        public <T extends HitBoxEvent> Builder listen(Class<T> eventClass, Consumer<T> consumer) {
            listeners.compute(eventClass, (_, old) -> old == null ? consumer : ((Consumer<T>) old).andThen(consumer));
            return this;
        }

        /**
         * Adds a sync handler.
         *
         * @param sync the sync consumer
         * @return this builder
         * @since 1.15.2
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder sync(Consumer<HitBox> sync) {
            var previous = syncConsumer;
            syncConsumer = previous != null ? previous.andThen(sync) : sync;
            return this;
        }

        /**
         * Adds a damage handler.
         *
         * @param damage the damage handler
         * @return this builder
         * @since 2.1.0
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder damage(Consumer<HitBoxDamagedEvent> damage) {
            return listen(HitBoxDamagedEvent.class, damage);
        }

        /**
         * Adds an interact-at handler.
         *
         * @param interactAt the interact-at handler
         * @return this builder
         * @since 2.1.0
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder interactAt(Consumer<HitBoxInteractAtEvent> interactAt) {
            return listen(HitBoxInteractAtEvent.class, interactAt);
        }

        /**
         * Adds a remove handler.
         *
         * @param remove the remove consumer
         * @return this builder
         * @since 1.15.2
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder remove(Consumer<HitBox> remove) {
            return listen(HitBoxRemoveEvent.class, event -> remove.accept(event.getHitBox()));
        }

        /**
         * Adds a creation handler.
         *
         * @param create the creation consumer
         * @return this builder
         * @since 2.2.0
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder create(Consumer<HitBox> create) {
            return listen(HitBoxCreateEvent.class, event -> create.accept(event.getHitBox()));
        }

        /**
         * Adds a mount handler.
         *
         * @param mount the mount consumer
         * @return this builder
         * @since 1.15.2
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder mount(BiConsumer<HitBox, PlatformEntity> mount) {
            return listen(HitBoxMountEvent.class, event -> mount.accept(event.getHitBox(), event.entity()));
        }

        /**
         * Adds a dismount handler.
         *
         * @param dismount the dismount consumer
         * @return this builder
         * @since 1.15.2
         */
        @Contract(value = "_ -> this", mutates = "this")
        public Builder dismount(BiConsumer<HitBox, PlatformEntity> dismount) {
            return listen(HitBoxDismountEvent.class, event -> dismount.accept(event.getHitBox(), event.entity()));
        }

        /**
         * Builds the listener.
         *
         * @return the created listener
         * @since 1.15.2
         */
        @SuppressWarnings("unchecked")
        @Contract(value = "-> new", pure = true)
        public HitBoxListener build() {
            var copied = ImmutableMap.copyOf(listeners);
            var sync = syncConsumer;
            return new HitBoxListener() {
                @Override
                @SuppressWarnings("unchecked")
                public boolean handle(HitBoxEvent event) {
                    var consumer = (Consumer<HitBoxEvent>) copied.get(event.getClass());
                    if (consumer != null) {
                        consumer.accept(event);
                    }
                    return event.call();
                }

                @Override
                public void sync(HitBox hitBox) {
                    if (sync != null) sync.accept(hitBox);
                }

                @Override
                public Builder toBuilder() {
                    return new Builder(new Object2ObjectOpenHashMap<>(copied), sync);
                }
            };
        }
    }

    /**
     * Handles a hitbox event.
     *
     * @param event target event
     * @return whether target event is triggered
     * @since 2.1.0
     */
    @ApiStatus.Internal
    boolean handle(HitBoxEvent event);

    /**
     * Handles tick method.
     *
     * @param hitBox target hitbox
     * @since 2.1.0
     */
    @ApiStatus.Internal
    void sync(HitBox hitBox);

    /**
     * Creates a builder initialized with this listener's current handlers.
     *
     * @return a new builder
     * @since 1.15.2
     */
    Builder toBuilder();
}
