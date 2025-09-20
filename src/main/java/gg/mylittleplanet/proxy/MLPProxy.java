package gg.mylittleplanet.proxy;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.proxy.ProxyServer;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthCommandListener;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(id = "mlpproxy", name = "MLPProxy", version = BuildConstants.VERSION)
public class MLPProxy {
    private final ProxyServer proxy;
    private final Path dataDir;
    private final Logger logger;

    @Inject
    public MLPProxy(ProxyServer proxy, Path dataDir, Logger logger) {
        this.proxy = proxy;
        this.dataDir = dataDir;
        this.logger = logger;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        proxy.getEventManager().register(this, new TwoFactorAuthCommandListener());
    }
}
