package com.planetrealms.proxy;

import com.planetrealms.proxy.config.ConfigProperty;
import com.planetrealms.proxy.config.ConfigPropertyClass;
import io.leangen.geantyref.TypeToken;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.ArrayList;
import java.util.List;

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

    public static final ConfigProperty<String> QUEUE_SERVER = new ConfigProperty<>(String.class, "queue-server");
    public static final ConfigProperty<String> AUTH_SERVER = new ConfigProperty<>(String.class, "auth-server");

    public static class Announcements {
        public static final ConfigProperty<Integer> INTERVAL_SECONDS = new ConfigProperty<>(Integer.class, "announcements", "interval-seconds");
        public static final ConfigProperty<List<Entry>> ENTRIES = new ConfigProperty<>(
                new String[]{"announcements", "entries"},
                node -> {
                    final List<Entry> entries = new ArrayList<>();
                    for (var entry : node.childrenList()) {
                        final var sound = entry.node("sound");
                        entries.add(new Entry(
                                entry.node("message").getString(),
                                sound.node("id").getString(),
                                sound.node("volume").getFloat(1.0f),
                                sound.node("pitch").getFloat(1.0f)
                        ));
                    }
                    return List.copyOf(entries);
                }
        );

        public record Entry(String message, String soundId, float volume, float pitch) {
        }
    }

    public static class Test {
        public static final ConfigProperty<Boolean> ENABLED = new ConfigProperty<>(Boolean.class, "test", "enabled");
        public static final ConfigProperty<String> EXCHANGE = new ConfigProperty<>(String.class, "test", "exchange");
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

    public static class KeepAlive {
        public static final ConfigProperty<Integer> INTERVAL = new ConfigProperty<>(Integer.class, "keep-alive", "interval");
        public static final ConfigProperty<Integer> TIMEOUT = new ConfigProperty<>(Integer.class, "keep-alive", "timeout");
    }
    
    public static class Balancing {
        public static class Planet {
            public static final ConfigProperty<Float> PLANET_FACTOR = new ConfigProperty<>(Float.class, "balancing", "planet", "planet-factor");
            public static final ConfigProperty<Float> PLAYER_FACTOR = new ConfigProperty<>(Float.class, "balancing", "planet", "player-factor");
        }

        public static final class Social {

            /**
             * Target population for each individual social backend server.
             * <p>
             * This is not a network-wide limit.
             * <p>
             * Example:
             * - social-1 has 80 players
             * - social-2 has 120 players
             * - SOFT_CAP is 100
             * <p>
             * social-1 is available for a new network join.
             */
            public static final ConfigProperty<Integer> SOFT_CAP = new ConfigProperty<>(Integer.class, "balancing", "social", "soft-cap");

            /**
             * Load influence when comparing individual social servers.
             * <p>
             * The actual load is calculated separately for every candidate
             * backend server.
             */
            public static final ConfigProperty<Double> LOAD_WEIGHT = new ConfigProperty<>(Double.class, "balancing", "social", "load-weight");

            /**
             * Social preference for friends currently connected to a candidate
             * social backend.
             */
            public static final ConfigProperty<Double> FRIEND_WEIGHT = new ConfigProperty<>(Double.class, "balancing", "social", "friend-weight");

            /**
             * Social preference for planet members currently connected to a
             * candidate social backend.
             */
            public static final ConfigProperty<Double> PLANET_MEMBER_WEIGHT = new ConfigProperty<>(Double.class, "balancing", "social", "planet-member-weight");
        }   
    }
}
