package com.planetrealms.proxy;

import com.planetrealms.proxy.config.ConfigProperty;
import com.planetrealms.proxy.config.ConfigPropertyClass;
import io.leangen.geantyref.TypeToken;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.Map;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class PRConfig extends ConfigPropertyClass {

    public PRConfig() {
        super(
                INSTANCE,
                INSTANCE.getLogger(),
                INSTANCE.getDataDir(),
                "config.yml"
        );
    }

    public static class MongoDB {
        public static final ConfigProperty<String> HOST = new ConfigProperty<>(String.class, "mongodb", "host");
        public static final ConfigProperty<Integer> PORT = new ConfigProperty<>(Integer.class, "mongodb", "port");
        public static final ConfigProperty<String> AUTH = new ConfigProperty<>(String.class, "mongodb", "auth");
        public static final ConfigProperty<String> USERNAME = new ConfigProperty<>(String.class, "mongodb", "username");
        public static final ConfigProperty<String> PASSWORD = new ConfigProperty<>(String.class, "mongodb", "password");
        public static final ConfigProperty<String> DATABASE = new ConfigProperty<>(String.class, "mongodb", "database");
        public static final ConfigProperty<String> URI = new ConfigProperty<>(String.class, "mongodb", "uri");
    }

    public static class RabbitMQ {
        public static final ConfigProperty<String> HOST = new ConfigProperty<>(String.class, "rabbitmq", "host");
        public static final ConfigProperty<Integer> PORT = new ConfigProperty<>(Integer.class, "rabbitmq", "port");
        public static final ConfigProperty<String> USERNAME = new ConfigProperty<>(String.class, "rabbitmq", "username");
        public static final ConfigProperty<String> PASSWORD = new ConfigProperty<>(String.class, "rabbitmq", "password");
        public static final ConfigProperty<Map<ProtocolEventBusType, String>> EVENTS_EXCHANGE = new ConfigProperty<>(
                new String[]{"rabbitmq", "events-exchange"},
                node -> {
                    try {
                        return node.get(new TypeToken<>() {
                        });
                    } catch (SerializationException e) {
                        throw new RuntimeException(e);
                    }
                }
        );
    }

    public static class JoinRate {
        public static final ConfigProperty<Integer> TIME_WINDOW = new ConfigProperty<>(Integer.class, "join-rate", "time-window");
    }

    public static class KeepAlive {
        public static final ConfigProperty<Integer> INTERVAL = new ConfigProperty<>(Integer.class, "keep-alive", "interval");
        public static final ConfigProperty<Integer> TIMEOUT = new ConfigProperty<>(Integer.class, "keep-alive", "timeout");
    }

    public static class PlanetBalance {
        public static final ConfigProperty<Float> PLANET_FACTOR = new ConfigProperty<>(Float.class, "planet-balance", "planet-factor");
        public static final ConfigProperty<Float> PLAYER_FACTOR = new ConfigProperty<>(Float.class, "planet-balance", "player-factor");
    }

    public static class LobbyBalance {
        public static final ConfigProperty<Integer> SOFT_CAP = new ConfigProperty<>(Integer.class, "lobby-balance", "soft-cap");
        public static final ConfigProperty<Integer> HARD_CAP = new ConfigProperty<>(Integer.class, "lobby-balance", "hard-cap");
        public static final ConfigProperty<Integer> SEEDING_TARGET = new ConfigProperty<>(Integer.class, "lobby-balance", "seeding-target");
    }
}
