package com.planetrealms.proxy;

import com.planetrealms.proxy.config.ConfigProperty;
import com.planetrealms.proxy.config.ConfigPropertyClass;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PRMessages extends ConfigPropertyClass {

    public PRMessages() {
        super(
                INSTANCE,
                INSTANCE.getLogger(),
                INSTANCE.getDataDir(),
                "messages.yml"
        );
    }

    public static final ConfigProperty<String> UNEXPECTED_ERROR = new ConfigProperty<>(String.class, "unexpected-error");
    public static final ConfigProperty<String> COMMAND_INCORRECT_USAGE = new ConfigProperty<>(String.class, "command-incorrect-usage");

    public static final ConfigProperty<String> QUEUE_TITLE = new ConfigProperty<>(String.class, "queue-title");
    public static final ConfigProperty<String> QUEUE_SUBTITLE = new ConfigProperty<>(String.class, "queue-subtitle");
}
