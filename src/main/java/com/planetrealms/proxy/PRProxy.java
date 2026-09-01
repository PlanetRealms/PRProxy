package com.planetrealms.proxy;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.planetrealms.proxy.balancing.impl.social.SocialServerStateManager;
import com.planetrealms.proxy.connection.*;
import com.planetrealms.proxy.connection.queue.priority.PermissionQueuePriorityResolver;
import com.planetrealms.proxy.connection.queue.priority.QueuePriorityResolver;
import com.planetrealms.proxy.connection.queue.QueueReleaseTask;
import com.planetrealms.proxy.connection.queue.ServerQueue;
import com.planetrealms.proxy.test.ProxyTestInfrastructure;
import com.rabbitmq.client.Channel;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.jorel.commandapi.CommandAPI;
import dev.jorel.commandapi.CommandAPIVelocityConfig;
import dev.jorel.commandapi.ExecutableCommand;
import com.planetrealms.commons.PRCommons;
import com.planetrealms.commons.file.FileLoader;
import com.planetrealms.commons.logger.DebugLevel;
import com.planetrealms.commons.logger.DebugLogger;
import com.planetrealms.commons.mongo.MongoHandler;
import com.planetrealms.event.EventSubscriber;
import com.planetrealms.event.EventSubscription;
import com.planetrealms.event.bus.EventBus;
import com.planetrealms.event.bus.SimpleEventBus;
import com.planetrealms.event.impl.rabbitmq.RabbitEventBus;
import com.planetrealms.event.impl.rabbitmq.RabbitManager;
import com.planetrealms.event.registry.EventRegistry;
import com.planetrealms.event.registry.SimpleEventRegistry;
import com.planetrealms.morphia.Datastore;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.PRProtocol;
import com.planetrealms.protocol.PRProtocolPlatform;
import com.planetrealms.protocol.annotation.reflection.PRAnnotationsReflection;
import com.planetrealms.protocol.event.ProtocolEvent;
import com.planetrealms.protocol.event.ProtocolEventBus;
import com.planetrealms.protocol.event.server.DownstreamServerInfoRequestEvent;
import com.planetrealms.protocol.gson.GsonFactory;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.MongoDB;
import com.planetrealms.proxy.PRConfig.RabbitMQ;
import com.planetrealms.proxy.config.ConfigPropertyClass;
import com.planetrealms.proxy.logger.DebugLoggerFactory;
import com.planetrealms.proxy.planet.ProxyPlanetManager;
import com.planetrealms.proxy.player.PRProxyPlayerManager;
import com.planetrealms.proxy.server.BackendServerManager;
import com.planetrealms.proxy.server.BackendServerPingManager;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import com.planetrealms.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bson.codecs.configuration.CodecRegistry;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

@Plugin(id = "prproxy", name = "PRProxy", version = com.planetrealms.proxy.BuildConstants.VERSION)
@Getter
public class PRProxy implements PRProtocolPlatform {
    public static PRProxy INSTANCE;
    public static PRProtocol PROTOCOL;
    public static PRCommons COMMONS;
    public static DebugLogger DEBUG_LOGGER;

    private ProxyTestInfrastructure proxyTestInfrastructure;
    private final String serverId;
    private final ProxyServer server;
    private final Path dataDir;
    private final Logger logger;
    private final EventRegistry<ProtocolEvent> localEventRegistry = new SimpleEventRegistry<>(ProtocolEvent.class);
    private final Map<ProtocolEventBusType, ProtocolEventBus> eventBusMap = new EnumMap<>(ProtocolEventBusType.class);
    private final TwoFactorAuthManager twoFactorAuthManager = new TwoFactorAuthManager();
    private final ProxyPlanetManager proxyPlanetManager = new ProxyPlanetManager();
    private final BackendServerManager backendServerManager = new BackendServerManager();
    private final BackendServerPingManager backendServerPingManager = new BackendServerPingManager();
    private final ServerQueue serverQueue = new ServerQueue();
    private final QueueReleaseTask queueReleaseTask;
    private final ConnectionRouter connectionRouter;
    private final QueuePriorityResolver queuePriorityResolver = new PermissionQueuePriorityResolver();
    private final SocialServerStateManager socialServerStateManager = new SocialServerStateManager();
    // private final Logger logger;
    private final GsonFactory gsonFactory = new GsonFactory();
    private Gson gson;
    private FileLoader fileLoader;
    private Map<Class<? extends ConfigPropertyClass>, ConfigPropertyClass> registeredConfigs;
    private final Set<ExecutableCommand<?, ?>> commands = new HashSet<>();
    private final Set<Object> listeners = new HashSet<>();
    private RabbitManager rabbitManager;
    private EventBus<ProtocolEvent> localEventBus;
    private CodecRegistry codecRegistry;
    private Datastore mongoDatastore;
    private PRProxyPlayerManager proxyPlayerManager;
    private ProxyTradeManager proxyTradeManager;

    @Inject
    public PRProxy(ProxyServer server, @DataDirectory Path dataDir, Logger logger) {
        this.server = server;
        this.dataDir = dataDir;
        this.logger = logger;
        this.serverId = PRProtocol.PROXY_SEVER_ID;
        DEBUG_LOGGER = DebugLoggerFactory.create(logger, "PRProxy", DebugLevel.INFO);

        INSTANCE = this;
        COMMONS = PRCommons.init(new PRCommons(Runnable::run));
        PROTOCOL = PRProtocol.init(new PRProtocol(
                DEBUG_LOGGER,
                serverId,
                ProtocolServerType.PROXY
        ));
        CommandAPI.onLoad(new CommandAPIVelocityConfig(server, this));
        
        this.queueReleaseTask = new QueueReleaseTask(this.serverQueue);
        this.connectionRouter = new ConnectionRouter(this.serverQueue);
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        CommandAPI.onEnable();
        this.gson = gsonFactory.withAnnotations(this.getClass().getClassLoader(), this.getClass().getPackageName()).create();

        this.fileLoader = new FileLoader(dataDir.toFile(), this.getClass().getClassLoader());
        this.registeredConfigs = PRAnnotationsReflection.registerConfigs(this.getClass().getClassLoader(), ConfigPropertyClass.class, this.getClass().getPackageName());
        this.proxyTradeManager = new ProxyTradeManager();

        this.initializeMongoDatastore();
        this.initializeMessageQueue();
        this.startTasks();

        this.proxyTestInfrastructure = new ProxyTestInfrastructure(this);
        try {
            this.proxyTestInfrastructure.initialize();
        } catch (Exception e) {
            // FIXME do this nicely!! MAYBE CONFIG TEST OPTION? PROBS NOT, WOULD SUCK ON BUILD
            throw new RuntimeException(e);
        }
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

        this.mongoDatastore = MongoHandler.initMongoDBAndMorphia(
                MongoDB.URI.get(),
                MongoDB.HOST.get(),
                MongoDB.PORT.get(),
                MongoDB.USERNAME.get(),
                MongoDB.PASSWORD.get(),
                MongoDB.AUTH.get(),
                MongoDB.DATABASE.get(),
                List.of(this.getClass().getPackageName()),
                this.getClass().getClassLoader(),
                codecRegistry
        );

        this.proxyPlayerManager = new PRProxyPlayerManager(this.mongoDatastore);
    }

    private void initializeMessageQueue() {
        this.rabbitManager = new RabbitManager(
                RabbitMQ.USERNAME.get(),
                RabbitMQ.PASSWORD.get(),
                RabbitMQ.HOST.get(),
                RabbitMQ.PORT.get(),
                () -> server.shutdown(Component.text("Lost connection to message broker"))
        );

        this.rabbitManager.initializeConnection();

        final EventBus.EventExceptionHandler exceptionHandler = new EventBus.EventExceptionHandler() {
            @Override
            public <E> void eventExceptionCaught(@NotNull EventBus<? super E> eventBus, @NotNull EventSubscription<? super E, ?> eventSubscription, @NotNull E e, @NotNull Throwable throwable) {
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

        this.commands.addAll(PRAnnotationsReflection.registerCommands(this.getClass().getClassLoader(), this.getClass().getPackageName()));

        PRAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());
        this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);

        for (ProtocolEventBusType busType : ProtocolEventBusType.values())
            this.registerEventBus(busType, exceptionHandler);

        this.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamServerInfoRequestEvent());
    }

    private void registerEventBus(ProtocolEventBusType busType, EventBus.EventExceptionHandler exceptionHandler) {
        final String exchange = RabbitMQ.EVENTS_EXCHANGE.get().get(busType);
        if (exchange == null)
            throw new IllegalStateException("RabbitMQ exchange for " + busType.name() + " is not configured.");

        try {
            final Channel channel = this.rabbitManager.createChannel();
            final ProtocolEventBus eventBus = new ProtocolEventBus(exchange, this.gson, channel, this.serverId, this.localEventBus, this.localEventRegistry);

            final String queueName = this.serverId + "." + busType.getQueueNameSuffix();
            this.rabbitManager.declareAndBindEphemeralQueue(queueName, exchange, 10000L, RabbitEventBus.BROADCAST_KEY, serverId);
            eventBus.startListening(queueName);

            this.eventBusMap.put(busType, eventBus);
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize RabbitMQ event bus for " + busType.name(), e);
        }

    }

    public @NotNull ProtocolEventBus getBus(@NotNull ProtocolEventBusType busType) {
        return this.eventBusMap.get(busType);
    }

    private void startTasks() {
        this.backendServerPingManager.startTask();
        this.queueReleaseTask.start();
    }

    @Override
    public void registerListener(@NotNull Object o) {
        this.server.getEventManager().register(this, o);
        this.listeners.add(o);
    }

    @Override
    public <E extends ProtocolEvent, R> void registerRemoteListener(@NotNull Class<E> eventType, @NotNull EventSubscriber<E, R> subscriber) {
        this.localEventRegistry.subscribe(eventType, subscriber);
    }
}
