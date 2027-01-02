/*
 * This source file is part of BetterModel.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.bukkit;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.BetterModelLogger;
import kr.toxicity.model.api.BetterModelPlatform;
import kr.toxicity.model.api.bukkit.BetterModelBukkit;
import kr.toxicity.model.api.bukkit.platform.BukkitAdapter;
import kr.toxicity.model.api.exception.BetterModelInitializationException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.Attributes;
import java.util.jar.Manifest;

public abstract class AbstractBetterModelPlugin extends JavaPlugin implements BetterModelPlatform, BetterModelBukkit {

    protected boolean skipInitialReload;
    protected final AtomicBoolean onReload = new AtomicBoolean();
    protected final AtomicBoolean firstLoad = new AtomicBoolean();
    protected final BukkitAdapter adapter = new BukkitAdapter();
    protected final BetterModelLogger logger = new BetterModelLogger() {

        private volatile ComponentLogger internalLogger;

        private @NotNull ComponentLogger logger() {
            ComponentLogger logger;
            if ((logger = internalLogger) != null) return logger;
            synchronized (this) {
                if ((logger = internalLogger) != null) return logger;
                return internalLogger = ComponentLogger.logger(getLogger().getName());
            }
        }

        @Override
        public void info(@NotNull Component... message) {
            var log = logger();
            synchronized (this) {
                for (Component s : message) {
                    log.info(s);
                }
            }
        }

        @Override
        public void warn(@NotNull Component... message) {
            var log = logger();
            synchronized (this) {
                for (Component s : message) {
                    log.warn(s);
                }
            }
        }
    };
    private @Nullable Attributes attributes;

    public void onLoad() {
        new BetterModelLibrary().load(this);
        BetterModel.register(this);
    }

    public void skipInitialReload() {
        this.skipInitialReload = true;
    }

    @Override
    @NotNull
    public BukkitAdapter adapter() {
        return adapter;
    }

    public @NotNull Attributes attributes() {
        if (attributes != null) return attributes;
        synchronized (this) {
            if (attributes != null) return attributes;
            try (
                var stream = Objects.requireNonNull(getClassLoader().getResourceAsStream("META-INF/MANIFEST.MF"))
            ) {
                return attributes = new Manifest(stream).getMainAttributes();
            } catch (IOException e) {
                throw new BetterModelInitializationException("Unable to read the BetterModel plugin manifest.", e);
            }
        }
    }
}
