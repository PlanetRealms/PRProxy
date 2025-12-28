package gg.mylittleplanet.proxy.logger;

import gg.mylittleplanet.commons.logger.DebugLevel;
import gg.mylittleplanet.commons.logger.DebugLogger;
import gg.mylittleplanet.commons.logger.LogSink;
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
    
    public static @NotNull DebugLogger create(@NotNull Logger slf4jLogger, @NotNull String pluginName, @NotNull DebugLevel minLevel) {
        final DebugLogger logger = new DebugLogger(createSink(slf4jLogger), pluginName);
        logger.setMinLevel(minLevel);
        return logger;
    }
}
