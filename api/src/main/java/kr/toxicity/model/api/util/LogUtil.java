/*
 * This source file is part of BetterModel.
 * Copyright (c) 2025 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for full license text.
 */

package kr.toxicity.model.api.util;

import kr.toxicity.model.api.BetterModel;
import kr.toxicity.model.api.config.DebugConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.jetbrains.annotations.ApiStatus;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.function.Supplier;

/**
 * Log util
 */
@ApiStatus.Internal
public final class LogUtil {
    /**
     * No initializer
     */
    private LogUtil() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Handles exception message
     * @param message message
     * @param throwable exception
     */
    public static void handleException(String message, Throwable throwable) {
        var list = new ArrayList<Component>(4);
        list.add(Component.text(message));
        list.add(toLog("Reason: " + throwable.getMessage(), NamedTextColor.YELLOW));
        if (BetterModel.config().debug().has(DebugConfig.DebugOption.EXCEPTION)) {
            list.add(toLog("Stack trace:", NamedTextColor.RED));
            try (
                var byteArray = new ByteArrayOutputStream();
                var print = new PrintStream(byteArray)
            ) {
                throwable.printStackTrace(print);
                list.add(toLog(byteArray.toString(StandardCharsets.UTF_8), NamedTextColor.RED));
            } catch (IOException e) {
                list.add(toLog("Unknown", NamedTextColor.RED));
            }
        } else list.add(toLog("If you want to see the stack trace, set debug.exception to true in config.yml", NamedTextColor.LIGHT_PURPLE));
        BetterModel.platform().logger().warn(list.toArray(Component[]::new));
    }

    /**
     * Gets log component
     * @param message message
     * @param color color
     * @return component
     */
    public static Component toLog(String message, TextColor color) {
        return Component.text(builder -> builder.content(message).color(color));
    }

    /**
     * Logs debug if some option is matched.
     * @param option option
     * @param log log
     */
    public static void debug(DebugConfig.DebugOption option, Supplier<String> log) {
        debug(option, () -> BetterModel.platform().logger().info(Component.text(builder -> builder
            .append(toLog("[DEBUG-" + option + "] ", NamedTextColor.YELLOW))
            .append(Component.text(log.get())))));
    }

    /**
     * Runs debug if some option is matched.
     * @param option option
     * @param runnable debug task
     */
    public static void debug(DebugConfig.DebugOption option, Runnable runnable) {
        if (BetterModel.config().debug().has(option)) runnable.run();
    }
}
