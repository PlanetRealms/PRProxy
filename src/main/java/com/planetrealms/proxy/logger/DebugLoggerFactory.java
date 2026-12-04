package com.planetrealms.proxy.logger;

import com.planetrealms.commons.logger.DebugLevel;
import com.planetrealms.commons.logger.LogSink;
import com.planetrealms.protocol.logging.AudienceDebugLogger;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

@UtilityClass
public final class DebugLoggerFactory {
    public static @NotNull LogSink createSink(@NotNull Logger slf4jLogger) {
        return (level, source, message, throwable) -> {
            switch (level) {
                case TRACE, INFO, DEBUG -> {
                    if (throwable != null) slf4jLogger.info(message, throwable);
                    else slf4jLogger.info(message);
                }
                case WARN -> {
                    if (throwable != null) slf4jLogger.warn(message, throwable);
                    else slf4jLogger.warn(message);
                }
                case ERROR -> {
                    if (throwable != null) slf4jLogger.error(message, throwable);
                    else slf4jLogger.error(message);
                }
            }
        };
    }

    /** Preserves old behavior when no Loki sink is configured. */
    public static @NotNull AudienceDebugLogger create(
        @NotNull Logger slf4jLogger,
        @NotNull ProxyServer proxyServer,
        @NotNull String pluginName,
        @NotNull DebugLevel minLevel
    ) {
        return create(slf4jLogger, proxyServer, pluginName, minLevel, null);
    }

    /** Suppressed entries (below the current console level) are sent to Loki. */
    public static @NotNull AudienceDebugLogger create(
        @NotNull Logger slf4jLogger,
        @NotNull ProxyServer proxyServer,
        @NotNull String pluginName,
        @NotNull DebugLevel minLevel,
        @Nullable LogSink suppressedSink
    ) {
        final LogSink consoleSink = createSink(slf4jLogger);
        final AudienceDebugLogger logger = suppressedSink == null
            ? new AudienceDebugLogger(consoleSink, pluginName, uuid -> proxyServer.getPlayer(uuid).orElse(null))
            : new AudienceDebugLogger(consoleSink, suppressedSink, pluginName, uuid -> proxyServer.getPlayer(uuid).orElse(null));
        logger.setMinLevel(minLevel);
        return logger;
    }
}
