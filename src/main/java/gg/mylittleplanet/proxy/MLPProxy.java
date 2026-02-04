package gg.mylittleplanet.proxy;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.jorel.commandapi.CommandAPI;
import dev.jorel.commandapi.CommandAPIVelocityConfig;
import dev.jorel.commandapi.ExecutableCommand;
import gg.mylittleplanet.commons.MLPCommons;
import gg.mylittleplanet.commons.file.FileLoader;
import gg.mylittleplanet.commons.logger.DebugLevel;
import gg.mylittleplanet.commons.logger.DebugLogger;
import gg.mylittleplanet.commons.mongo.MongoHandler;
import gg.mylittleplanet.event.EventSubscriber;
import gg.mylittleplanet.event.EventSubscription;
import gg.mylittleplanet.event.bus.EventBus;
import gg.mylittleplanet.event.bus.SimpleEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitListener;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitManager;
import gg.mylittleplanet.event.registry.EventRegistry;
import gg.mylittleplanet.event.registry.SimpleEventRegistry;
import gg.mylittleplanet.morphia.Datastore;
import gg.mylittleplanet.protocol.DebugSourceImpl;
import gg.mylittleplanet.protocol.MLPProtocol;
import gg.mylittleplanet.protocol.MLPProtocolPlatform;
import gg.mylittleplanet.protocol.annotation.reflection.MLPAnnotationsReflection;
import gg.mylittleplanet.protocol.event.ProtocolEvent;
import gg.mylittleplanet.protocol.event.ProtocolEventBus;
import gg.mylittleplanet.protocol.event.server.DownstreamServerInfoRequestEvent;
import gg.mylittleplanet.protocol.gson.GsonFactory;
import gg.mylittleplanet.protocol.server.ProtocolServerType;
import gg.mylittleplanet.proxy.config.ConfigManager;
import gg.mylittleplanet.proxy.config.ConfigPropertyClass;
import gg.mylittleplanet.proxy.logger.DebugLoggerFactory;
import gg.mylittleplanet.proxy.planet.ProxyPlanetManager;
import gg.mylittleplanet.proxy.player.MLPProxyPlayerManager;
import gg.mylittleplanet.proxy.redirect.RedirectedPlayerManager;
import gg.mylittleplanet.proxy.server.BackendServerManager;
import gg.mylittleplanet.proxy.server.BackendServerPingManager;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bson.codecs.configuration.CodecRegistry;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Plugin(id = "mlpproxy", name = "MLPProxy", version = BuildConstants.VERSION)
@Getter
public class MLPProxy implements MLPProtocolPlatform {
    public static MLPProxy INSTANCE;
    public static MLPProtocol PROTOCOL;
    public static MLPCommons COMMONS;
    public static DebugLogger DEBUG_LOGGER;

    private final String serverId;
    private final ProxyServer proxy;
    private final Path dataDir;
    private final Logger logger;
    private final EventRegistry<ProtocolEvent> localEventRegistry = new SimpleEventRegistry<>(ProtocolEvent.class);
    private final Map<ProtocolEventBusType, ProtocolEventBus> eventBusMap = new EnumMap<>(ProtocolEventBusType.class);
    private final TwoFactorAuthManager twoFactorAuthManager = new TwoFactorAuthManager();
    private final ProxyPlanetManager proxyPlanetManager = new ProxyPlanetManager();
    private final BackendServerManager backendServerManager = new BackendServerManager();
    private final RedirectedPlayerManager redirectedPlayerManager = new RedirectedPlayerManager();
    private final BackendServerPingManager backendServerPingManager = new BackendServerPingManager();
    // private final Logger logger;
    private final GsonFactory gsonFactory = new GsonFactory();
    private Gson gson;
    private FileLoader fileLoader;
    private ConfigManager configManager;
    private Map<Class<? extends ConfigPropertyClass>, ConfigPropertyClass> registeredConfigs;
    private ConfigurationNode config;
    private final Set<ExecutableCommand<?, ?>> commands = new HashSet<>();
    private final Set<Object> listeners = new HashSet<>();
    private RabbitManager rabbitManager;
    private EventBus<ProtocolEvent> localEventBus;
    private RabbitListener<ProtocolEvent> rabbitListener;
    private CodecRegistry codecRegistry;
    private Datastore mongoDatastore;
    private MLPProxyPlayerManager proxyPlayerManager;

    @Inject
    public MLPProxy(ProxyServer proxy, @DataDirectory Path dataDir, Logger logger) {
        this.proxy = proxy;
        this.dataDir = dataDir;
        this.logger = logger;
        this.serverId = MLPProtocol.PROXY_SEVER_ID;
        DEBUG_LOGGER = DebugLoggerFactory.create(logger, "MLPProxy", DebugLevel.INFO);

        INSTANCE = this;
        COMMONS = MLPCommons.init(new MLPCommons(Runnable::run));
        PROTOCOL = MLPProtocol.init(new MLPProtocol(
                DEBUG_LOGGER,
                serverId,
                ProtocolServerType.PROXY
        ));
        CommandAPI.onLoad(new CommandAPIVelocityConfig(proxy, this));
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        CommandAPI.onEnable();
        this.gson = gsonFactory.withAnnotations(this.getClass().getClassLoader(), this.getClass().getPackageName()).create();

        this.fileLoader = new FileLoader(dataDir.toFile(), this.getClass().getClassLoader());
        this.configManager = new ConfigManager(fileLoader);
        this.config = configManager.getConfig(dataDir.resolve("config.yml").toFile());
        this.registeredConfigs = MLPAnnotationsReflection.registerConfigs(this.getClass().getClassLoader(), ConfigPropertyClass.class, this.getClass().getPackageName());

        this.initializeMongoDatastore();
        this.initializeMessageQueue();
        this.startTasks();
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        this.proxyPlayerManager.saveAction();

        try {
            this.rabbitManager.shutdown();
        } catch (Exception e) {
            DEBUG_LOGGER.error(DebugSourceImpl.RABBITMQ, "Failed to shutdown RabbitMQ manager", e);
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
                DEBUG_LOGGER.error(DebugSourceImpl.RABBITMQ,
                        String.format(
                                "Error dispatching event: %s to subscriber: %s",
                                e.getClass().getName(),
                                eventSubscription.subscriber().getClass().getName()
                        ),
                        throwable
                );
            }
        };

        this.commands.addAll(MLPAnnotationsReflection.registerCommands(this.getClass().getClassLoader(), this.getClass().getPackageName()));

        this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);
        this.rabbitListener = new RabbitListener<>(rabbitManager.getChannel(), gson, localEventBus, serverId);

        MLPAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());

        for (ProtocolEventBusType busType : ProtocolEventBusType.values())
            this.registerEventBus(busType, rabbitConfig);

        this.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamServerInfoRequestEvent());
    }

    private void registerEventBus(ProtocolEventBusType busType, ConfigurationNode rabbitConfig) {
        final String exchange = rabbitConfig.node("events-exchange").node(busType.name()).getString();
        if (exchange == null)
            throw new IllegalStateException("RabbitMQ exchange for " + busType.name() + " is not configured.");

        final ProtocolEventBus eventBus = new ProtocolEventBus(exchange, this.gson, this.rabbitManager.getChannel(), this.serverId);

        try {
            final String queueName = this.serverId + "." + busType.getQueueNameSuffix();
            this.rabbitManager.declareAndBindEphemeralQueue(queueName, exchange, RabbitEventBus.BROADCAST_KEY, serverId);
            this.rabbitListener.startListening(queueName);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize RabbitMQ event bus for " + busType.name(), e);
        }

        this.eventBusMap.put(busType, eventBus);
    }

    public @NotNull ProtocolEventBus getBus(@NotNull ProtocolEventBusType busType) {
        return this.eventBusMap.get(busType);
    }

    private void startTasks() {
        this.backendServerPingManager.startTask();
    }

    @Override
    public void registerListener(@NotNull Object o) {
        this.proxy.getEventManager().register(this, o);
        this.listeners.add(o);
    }

    @Override
    public <E extends ProtocolEvent> void registerRemoteListener(@NotNull Class<?> eventType, @NotNull EventSubscriber<?> subscriber) {
        this.localEventRegistry.subscribe((Class<E>) eventType, (EventSubscriber<E>) subscriber);
    }
}
