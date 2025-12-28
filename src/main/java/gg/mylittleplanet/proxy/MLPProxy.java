package gg.mylittleplanet.proxy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.commons.MLPCommons;
import gg.mylittleplanet.commons.file.FileLoader;
import gg.mylittleplanet.commons.logger.DebugLevel;
import gg.mylittleplanet.commons.logger.DebugLogger;
import gg.mylittleplanet.commons.mongo.MongoHandler;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.event.EventSubscription;
import gg.mylittleplanet.event.bus.EventBus;
import gg.mylittleplanet.event.bus.SimpleEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitListener;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitManager;
import gg.mylittleplanet.event.registry.EventRegistry;
import gg.mylittleplanet.event.registry.SimpleEventRegistry;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.proxy.config.ConfigManager;
import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.ProxyEventBus;
import gg.mylittleplanet.proxy.core.ProxyEventBusType;
import gg.mylittleplanet.proxy.core.annotations.reflection.MLPAnnotationsReflection;
import gg.mylittleplanet.proxy.logger.DebugLoggerFactory;
import gg.mylittleplanet.proxy.logger.DebugSource;
import gg.mylittleplanet.proxy.skyblock.backend_bound.event.ProxyRequestServerInfoEvent;
import gg.mylittleplanet.proxy.skyblock.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.skyblock.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.skyblock.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyPingManager;
import gg.mylittleplanet.proxy.skyblock.server.ProxyServerManager;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bson.codecs.configuration.CodecRegistry;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Plugin(id = "mlpproxy", name = "MLPProxy", version = BuildConstants.VERSION)
@Getter
public class MLPProxy {
    public static MLPProxy INSTANCE;
    public static MLPCommons COMMONS;
    public static DebugLogger DEBUG_LOGGER;

    private final String serverId = "proxy";
    private final ProxyServer proxy;
    private final Path dataDir;
    // private final Logger logger;
    private Gson gson;
    private FileLoader fileLoader;
    private ConfigManager configManager;
    private ConfigurationNode config;

    private final EventRegistry<ProxyEvent> localEventRegistry = new SimpleEventRegistry<>(ProxyEvent.class);
    private RabbitManager rabbitManager;
    private EventBus<ProxyEvent> localEventBus;
    private final Map<ProxyEventBusType, ProxyEventBus> eventBusMap = new EnumMap<>(ProxyEventBusType.class);
    private RabbitListener<ProxyEvent> rabbitListener;

    private CodecRegistry codecRegistry;
    private Datastore mongoDatastore;

    private final TwoFactorAuthManager twoFactorAuthManager = new TwoFactorAuthManager();
    private final ProxyPlanetManager proxyPlanetManager = new ProxyPlanetManager();
    private final ProxyServerManager proxyServerManager = new ProxyServerManager();
    private final RedirectedPlayerManager redirectedPlayerManager = new RedirectedPlayerManager();
    private final ProxyPingManager proxyPingManager = new ProxyPingManager();

    private MLPProxyPlayerManager proxyPlayerManager;

    @Inject
    public MLPProxy(ProxyServer proxy, @DataDirectory Path dataDir, Logger logger) {
        this.proxy = proxy;
        this.dataDir = dataDir;
        DEBUG_LOGGER = DebugLoggerFactory.create(logger, "MLPProxy", DebugLevel.INFO);
        INSTANCE = this;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        COMMONS = MLPCommons.init(new MLPCommons(Runnable::run));
        final GsonBuilder builder = new GsonBuilder()
                .serializeNulls()
                .enableComplexMapKeySerialization();
        MLPAnnotationsReflection.registerGsonAdapters(this.getClass().getPackageName(), builder);
        this.gson = builder.create();

        this.fileLoader = new FileLoader(dataDir.toFile(), this.getClass().getClassLoader());
        this.configManager = new ConfigManager(fileLoader);
        this.config = configManager.getConfig(dataDir.resolve("config.yml").toFile());

        this.initializeMongoDatastore();
        this.initializeMessageQueue();
        this.startPingTask();
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        this.proxyPlayerManager.saveAction();

        try {
            this.rabbitManager.shutdown();
        } catch (Exception e) {
            DEBUG_LOGGER.error(DebugSource.RABBITMQ, "Failed to shutdown RabbitMQ manager", e);
        }
    }

    private void initializeMongoDatastore() {
        this.codecRegistry = MongoHandler.getCodecRegistry(codecs -> codecs);

        final ConfigurationNode mongoConfig = config.node("mongodb");
        this.mongoDatastore = MongoHandler.initMongoDBAndMorphia(
                mongoConfig.node("uri").getString(),
                mongoConfig.node("host").getString(),
                mongoConfig.node("port").getInt(),
                mongoConfig.node("username").getString(),
                mongoConfig.node("password").getString(),
                mongoConfig.node("auth").getString(),
                mongoConfig.node("database").getString(),
                codecRegistry
        );

        this.proxyPlayerManager = new MLPProxyPlayerManager(this.mongoDatastore);
    }

    private void initializeMessageQueue() {
        final ConfigurationNode rabbitConfig = config.node("rabbitmq");
        this.rabbitManager = new RabbitManager(
                rabbitConfig.node("username").getString(),
                rabbitConfig.node("password").getString(),
                rabbitConfig.node("host").getString(),
                rabbitConfig.node("port").getInt(),
                () -> proxy.shutdown(Component.text("Lost connection to message broker"))
        );

        this.rabbitManager.initializeConnection();

        final EventBus.EventExceptionHandler exceptionHandler = new EventBus.EventExceptionHandler() {
            @Override
            public <E> void eventExceptionCaught(@NotNull EventBus<? super E> eventBus, @NotNull EventSubscription<? super E> eventSubscription, @NotNull E e, @NotNull Throwable throwable) {
                DEBUG_LOGGER.error(DebugSource.RABBITMQ,
                        String.format(
                                "Error dispatching event: %s to subscriber: %s",
                                e.getClass().getName(),
                                eventSubscription.subscriber().getClass().getName()
                        ),
                        throwable
                );
            }
        };
        this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);
        this.rabbitListener = new RabbitListener<>(rabbitManager.getChannel(), gson, localEventBus, serverId);

        MLPAnnotationsReflection.registerProxyEvents(this, this.getClass().getPackageName());
        MLPAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());

        for (ProxyEventBusType busType : ProxyEventBusType.values())
            this.registerEventBus(busType, rabbitConfig);

        this.getBus(ProxyEventBusType.SKYBLOCK).post(new ProxyRequestServerInfoEvent());
    }

    private void startPingTask() {
        this.proxy.getScheduler().buildTask(this, this.proxyPingManager::sendPing)
                .repeat(this.config.node("keep-alive").node("interval").getLong(), TimeUnit.MILLISECONDS)
                .schedule();
    }

    private void registerEventBus(ProxyEventBusType busType, ConfigurationNode rabbitConfig) {
        final String exchange = rabbitConfig.node("events-exchange").node(busType.name()).getString();
        if (exchange == null) return;

        final ProxyEventBus eventBus = new ProxyEventBus(exchange, this.gson, this.rabbitManager.getChannel(), this.serverId);

        try {
            final String queueName = this.serverId + "." + busType.getQueueNameSuffix();
            this.rabbitManager.declareAndBindEphemeralQueue(queueName, exchange);
            this.rabbitListener.startListening(queueName);
        } catch (IOException e) {
            DEBUG_LOGGER.error(DebugSource.RABBITMQ, "Error initializing RabbitMQ " + busType.name() + " bus", e);
        }

        this.eventBusMap.put(busType, eventBus);
    }

    public void registerEventConstructor(@NotNull String eventId, @NotNull Type type) {
        System.out.println(eventId + " is being registered, " + type.getTypeName());
        this.rabbitListener.registerEventConstructor(eventId, data -> {
                    System.out.println(data);
                    return this.gson.fromJson(data, type);
                }
        );
    }

    public @NotNull ProxyEventBus getBus(@NotNull ProxyEventBusType busType) {
        return this.eventBusMap.get(busType);
    }

    public <E extends ProxyEvent> void registerRemoteListener(@NotNull Class<?> eventType, @NotNull EventSubscriber<?> subscriber) {
        this.localEventRegistry.subscribe((Class<E>) eventType, (EventSubscriber<E>) subscriber);
    }
}
