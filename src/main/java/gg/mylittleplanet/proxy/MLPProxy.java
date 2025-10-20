package gg.mylittleplanet.proxy;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.commons.MLPCommons;
import gg.mylittleplanet.commons.file.FileLoader;
import gg.mylittleplanet.event.EventSubscription;
import gg.mylittleplanet.event.bus.EventBus;
import gg.mylittleplanet.event.bus.SimpleEventBus;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitListener;
import gg.mylittleplanet.event.impl.rabbitmq.RabbitManager;
import gg.mylittleplanet.event.registry.EventRegistry;
import gg.mylittleplanet.event.registry.SimpleEventRegistry;
import gg.mylittleplanet.proxy.config.ConfigManager;
import gg.mylittleplanet.proxy.skyblock.listener.PlayerConnectionListener;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import gg.mylittleplanet.proxy.core.ProxyEvent;
import gg.mylittleplanet.proxy.core.ProxyEventBus;
import gg.mylittleplanet.proxy.two_factor_auth.event.Proxy2FAVerifyStartEvent;
import gg.mylittleplanet.proxy.two_factor_auth.event.Proxy2FAVerifySuccessEvent;
import gg.mylittleplanet.proxy.two_factor_auth.listener.Proxy2FAVerifyStartListener;
import gg.mylittleplanet.proxy.two_factor_auth.listener.Proxy2FAVerifySuccessListener;
import gg.mylittleplanet.proxy.two_factor_auth.listener.TwoFactorAuthCommandListener;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.spongepowered.configurate.ConfigurationNode;

import java.io.IOException;
import java.nio.file.Path;
import java.util.UUID;

@Plugin(id = "mlpproxy", name = "MLPProxy", version = BuildConstants.VERSION)
@Getter
public class MLPProxy {
    public static MLPProxy INSTANCE;
    public static MLPCommons COMMONS;

    private final String serverId = "proxy";
    private final ProxyServer proxy;
    private final Path dataDir;
    private final Logger logger;
    private Gson gson;
    private FileLoader fileLoader;
    private ConfigManager configManager;
    private ConfigurationNode config;

    private final EventRegistry<ProxyEvent> localEventRegistry = new SimpleEventRegistry<>(ProxyEvent.class);
    private RabbitManager rabbitManager;
    private EventBus<ProxyEvent> localEventBus;
    private ProxyEventBus proxyEventBus;
    private ProxyEventBus skyblockEventBus;
    private RabbitListener<ProxyEvent> rabbitListener;

    private final TwoFactorAuthManager twoFactorAuthManager = new TwoFactorAuthManager();

    @Inject
    public MLPProxy(ProxyServer proxy, @DataDirectory Path dataDir, Logger logger) {
        this.proxy = proxy;
        this.dataDir = dataDir;
        this.logger = logger;
        INSTANCE = this;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        COMMONS = MLPCommons.init(new MLPCommons(Runnable::run));
        this.gson = new GsonBuilder()
                .serializeNulls()
                .enableComplexMapKeySerialization()
                .create();
        this.fileLoader = new FileLoader(dataDir.toFile(), this.getClass().getClassLoader());
        this.configManager = new ConfigManager(fileLoader);
        this.config = configManager.getConfig(dataDir.resolve("config.yml").toFile());

        this.initializeMessageQueue();

        proxy.getEventManager().register(this, new TwoFactorAuthCommandListener(twoFactorAuthManager));
        proxy.getEventManager().register(this, new PlayerConnectionListener());
    }

    private void initializeMessageQueue() {
        final ConfigurationNode rabbitConfig = config.node("rabbitmq");
        this.rabbitManager = new RabbitManager(
                rabbitConfig.node("username").getString(),
                rabbitConfig.node("password").getString(),
                rabbitConfig.node("host").getString(),
                rabbitConfig.node("port").getInt()
        );

        this.rabbitManager.initializeConnection();

        final EventBus.EventExceptionHandler exceptionHandler = new EventBus.EventExceptionHandler() {
            @Override
            public <E> void eventExceptionCaught(@NotNull EventBus<? super E> eventBus, @NotNull EventSubscription<? super E> eventSubscription, @NotNull E e, @NotNull Throwable throwable) {
                logger.error("Error dispatching event: {}", e, throwable);
            }
        };
        this.localEventBus = new SimpleEventBus<>(localEventRegistry, exceptionHandler);

        final String exchange = rabbitConfig.node("events-exchange").getString();
        this.proxyEventBus = new ProxyEventBus(exchange, gson, rabbitManager.getChannel(), serverId);

        final String skyblockExchange = rabbitConfig.node("skyblock-events-exchange").getString();
        this.skyblockEventBus = new ProxyEventBus(skyblockExchange, gson, rabbitManager.getChannel(), serverId);


        this.rabbitListener = new RabbitListener<>(rabbitManager.getChannel(), gson, localEventBus, serverId);

        this.localEventRegistry.subscribe(Proxy2FAVerifyStartEvent.class, new Proxy2FAVerifyStartListener(twoFactorAuthManager));
        this.localEventRegistry.subscribe(Proxy2FAVerifySuccessEvent.class, new Proxy2FAVerifySuccessListener(twoFactorAuthManager));

        this.rabbitListener.registerEventConstructor("2fa_verify_start", data ->
                new Proxy2FAVerifyStartEvent(
                        UUID.fromString(JsonParser.parseString(data).getAsJsonObject().get("playerId").getAsString())
                )
        );
        this.rabbitListener.registerEventConstructor("2fa_verify_success", data -> new Proxy2FAVerifySuccessEvent(
                UUID.fromString(JsonParser.parseString(data).getAsJsonObject().get("playerId").getAsString())
        ));

        try {
            // FIXME make a common method
            final String queueName = serverId + ".2fa_events";
            this.rabbitManager.declareAndBindEphemeralQueue(queueName, exchange);
            // all events will also be run asynchronously in their respective listeners
            this.rabbitListener.startListening(queueName);

            final String skyblockQueueName = serverId + ".proxy_events";
            this.rabbitManager.declareAndBindEphemeralQueue(skyblockQueueName, skyblockExchange);
            this.rabbitListener.startListening(skyblockQueueName);
        } catch (IOException e) {
            logger.error("Error initializing RabbitMQ", e);
        }
    }
}
