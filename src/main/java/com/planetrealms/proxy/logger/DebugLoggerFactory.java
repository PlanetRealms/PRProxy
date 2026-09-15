package com.planetrealms.proxy.logger;

import com.planetrealms.commons.logger.DebugLevel;
import com.planetrealms.commons.logger.LogSink;
import com.planetrealms.protocol.logging.AudienceDebugLogger;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

@UtilityClass
public final class DebugLoggerFactory {
    public static @NotNull LogSink createSink(@NotNull Logger slf4jLogger) {
        return (level, source, message, t) -> {
            switch (level) {
                case TRACE, INFO, DEBUG -> {
                    if (t != null) slf4jLogger.info(message, t);
                    else slf4jLogger.info(message);
                }
                case WARN -> {
                    if (t != null) slf4jLogger.warn(message, t);
                    else slf4jLogger.warn(message);
                }
                case ERROR -> {
                    if (t != null) slf4jLogger.error(message, t);
                    else slf4jLogger.error(message);
                }
            }
        };
    }

    public static @NotNull AudienceDebugLogger create(@NotNull Logger slf4jLogger,
                                              @NotNull ProxyServer proxyServer,
                                              @NotNull String pluginName,
                                              @NotNull DebugLevel minLevel) {
        final AudienceDebugLogger logger = new AudienceDebugLogger(createSink(slf4jLogger), pluginName, uuid -> proxyServer.getPlayer(uuid).orElse(null));
        logger.setMinLevel(minLevel);
        return logger;
    }
}
