package gg.mylittleplanet.proxy;

import gg.mylittleplanet.proxy.config.ConfigProperty;
import gg.mylittleplanet.proxy.config.ConfigPropertyClass;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class MLPMessages extends ConfigPropertyClass {

    public MLPMessages() {
        super(
                INSTANCE,
                INSTANCE.getLogger(),
                INSTANCE.getDataDir(),
                "messages.yml"
        );
    }

    public static final ConfigProperty<String> COMMAND_INCORRECT_USAGE = new ConfigProperty<>(String.class, "command-incorrect-usage");
}
