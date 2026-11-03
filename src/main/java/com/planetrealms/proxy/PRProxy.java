package com.planetrealms.proxy;

import com.google.gson.Gson;
import com.google.inject.Inject;
import com.planetrealms.commons.data.DataSavingManager;
import com.planetrealms.protocol.logging.AudienceDebugLogger;
import com.planetrealms.protocol.sound.PRSounds;
import com.planetrealms.proxy.announcement.AnnouncementTask;
import com.planetrealms.proxy.auction.AuctionHouseManager;
import com.planetrealms.proxy.auction.history.AuctionHistoryManager;
import com.planetrealms.proxy.auction.task.AuctionHouseItemExpiryTask;
import com.planetrealms.proxy.auction.task.AuctionHistoryItemExpiryTask;
import com.planetrealms.proxy.booster.GlobalBoosterManager;
import com.planetrealms.proxy.booster.task.GlobalBoosterExpiryTask;
import com.velocitypowered.api.scheduler.ScheduledTask;
import java.util.concurrent.TimeUnit;
import com.planetrealms.proxy.cmd.CommandForwardsManager;
import com.planetrealms.proxy.player.connection.PlayerConnectionRouter;
import com.planetrealms.proxy.player.connection.queue.PlayerConnectionQueueManager;
import com.planetrealms.proxy.server.downstream.GameServerManager;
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
import com.planetrealms.protocol.logging.DebugSourceImpl;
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
import com.planetrealms.proxy.server.downstream.GameServerPingManager;
import com.planetrealms.proxy.trade.ProxyTradeManager;
import lombok.Getter;
import net.kyori.adventure.text.Component;
import org.bson.codecs.configuration.CodecRegistry;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

@Plugin(id = "prproxy", name = "PRProxy", version = com.planetrealms.proxy.BuildConstants.VERSION)
@Getter
public class PRProxy implements PRProtocolPlatform {
    public static PRProxy INSTANCE;
    public static PRProtocol PROTOCOL;
    public static PRCommons COMMONS;
    public static AudienceDebugLogger DEBUG_LOGGER;

    private ProxyTestInfrastructure proxyTestInfrastructure;
    private final String serverId;
    private final ProxyServer server;
    private final Path dataDir;
    private final Logger logger;
    private final DataSavingManager dataSavingManager = new DataSavingManager(10, Duration.ofSeconds(1));
    private final EventRegistry<ProtocolEvent> localEventRegistry = new SimpleEventRegistry<>(ProtocolEvent.class);
    private final Map<ProtocolEventBusType, ProtocolEventBus> eventBusMap = new EnumMap<>(ProtocolEventBusType.class);
    private PRSounds sounds;
    private AnnouncementTask announcementTask;
    private CommandForwardsManager commandForwardsManager;
    private ProxyPlanetManager proxyPlanetManager;
    private GameServerManager gameServerManager;
    private GameServerPingManager gameServerPingManager;
    private PlayerConnectionQueueManager playerConnectionQueueManager;
    private PlayerConnectionRouter playerConnectionRouter;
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
    private AuctionHouseManager auctionHouseManager;
    private AuctionHistoryManager auctionHistoryManager;
    private GlobalBoosterManager globalBoosterManager;
    private ScheduledTask auctionExpiryTask;
    private ScheduledTask auctionHistoryExpiryTask;
    private ScheduledTask boosterExpiryTask;
    private ProxyTradeManager proxyTradeManager;

    @Inject
    public PRProxy(ProxyServer server, @DataDirectory Path dataDir, Logger logger) {
        this.server = server;
        this.dataDir = dataDir;
        this.logger = logger;
        this.serverId = PRProtocol.PROXY_SERVER_ID;
        DEBUG_LOGGER = DebugLoggerFactory.create(logger, server, "PRProxy", DebugLevel.INFO);

        INSTANCE = this;
        COMMONS = PRCommons.init(new PRCommons(Runnable::run));
        PROTOCOL = PRProtocol.init(new PRProtocol(
                DEBUG_LOGGER,
                serverId,
                ProtocolServerType.PROXY
        ));
        CommandAPI.onLoad(new CommandAPIVelocityConfig(server, this));
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        CommandAPI.onEnable();
        this.gson = gsonFactory.withAnnotations(this.getClass().getClassLoader(), this.getClass().getPackageName()).create();

        this.fileLoader = new FileLoader(dataDir.toFile(), this.getClass().getClassLoader());
        this.registeredConfigs = PRAnnotationsReflection.registerConfigs(this.getClass().getClassLoader(), ConfigPropertyClass.class, this.getClass().getPackageName());
        this.sounds = new PRSounds(
                this.fileLoader,
                new File(this.dataDir.toFile(), "sounds.json"),
                this.dataSavingManager,
                this.gson
        );
        this.sounds.loadAction(true);

        DEBUG_LOGGER.setUnexpectedErrorMessage(PRMessages.UNEXPECTED_ERROR.get());
        DEBUG_LOGGER.setUnexpectedErrorSound(INSTANCE.getSounds().get("unexpected-error"));

        this.initializeMongoDatastore();
        this.initializeMessageQueue();
        this.initializeManagers();

        // Load persistent auction state before accepting any startup snapshots or requests.
        this.loadData();
        PRAnnotationsReflection.registerAllListeners(this, this.getClass().getPackageName());
        this.startTasks();

        // request info from running servers
        this.getBus(ProtocolEventBusType.SKYBLOCK).post(new DownstreamServerInfoRequestEvent());


        System.out.println("IS TEST ENABLED = " + PRConfig.Test.ENABLED.get());
        if (PRConfig.Test.ENABLED.get()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.TEST,
                    "Proxy is running in test mode. Test infrastructure will be initialized."
            );
            this.proxyTestInfrastructure = new ProxyTestInfrastructure(this);
            try {
                this.proxyTestInfrastructure.initialize();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void initializeManagers() {
        this.gameServerManager = new GameServerManager();
        this.proxyPlayerManager = new PRProxyPlayerManager(this.mongoDatastore);
        this.auctionHouseManager = new AuctionHouseManager(this.mongoDatastore);
        this.auctionHistoryManager = new AuctionHistoryManager(this.mongoDatastore);
        this.globalBoosterManager = new GlobalBoosterManager(this.mongoDatastore);
        this.playerConnectionRouter = new PlayerConnectionRouter(this.gameServerManager);
        this.proxyPlanetManager = new ProxyPlanetManager();
        this.gameServerPingManager = new GameServerPingManager(this.gameServerManager);
        this.playerConnectionQueueManager = new PlayerConnectionQueueManager(this.server);
        this.proxyTradeManager = new ProxyTradeManager();
        this.commandForwardsManager = new CommandForwardsManager(this);
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        this.announcementTask.stop();
        if (this.auctionExpiryTask != null) this.auctionExpiryTask.cancel();
        if (this.auctionHistoryExpiryTask != null) this.auctionHistoryExpiryTask.cancel();
        if (this.boosterExpiryTask != null) this.boosterExpiryTask.cancel();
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

        this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);

        for (ProtocolEventBusType busType : ProtocolEventBusType.values())
            this.registerEventBus(busType, exceptionHandler);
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
        this.gameServerPingManager.startTask();
        this.playerConnectionQueueManager.startAll();
        this.announcementTask = new AnnouncementTask(this);
        this.announcementTask.start();
        this.auctionExpiryTask = this.server.getScheduler()
                .buildTask(this, new AuctionHouseItemExpiryTask(this.auctionHouseManager))
                .repeat(1L, TimeUnit.SECONDS)
                .schedule();
        this.auctionHistoryExpiryTask = this.server.getScheduler()
                .buildTask(this, new AuctionHistoryItemExpiryTask(this.auctionHistoryManager))
                .repeat(5L, TimeUnit.MINUTES)
                .schedule();
        this.boosterExpiryTask = this.server.getScheduler()
                .buildTask(this, new GlobalBoosterExpiryTask(this.globalBoosterManager))
                .repeat(30L, TimeUnit.SECONDS)
                .schedule();
    }
    
    private void loadData() {
        this.commandForwardsManager.loadAction(true);
        if (!this.auctionHouseManager.loadAction() || !this.auctionHistoryManager.loadAction()
                || !this.globalBoosterManager.loadAction())
            throw new IllegalStateException("Failed to load persistent auction or global booster state on the proxy.");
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
