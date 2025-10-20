package gg.mylittleplanet.proxy.skyblock.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import gg.mylittleplanet.proxy.skyblock.event.ProxyPlayerNetworkJoinEvent;
import gg.mylittleplanet.proxy.skyblock.event.ProxyPlayerNetworkQuitEvent;

import static gg.mylittleplanet.proxy.MLPProxy.INSTANCE;

public class PlayerConnectionListener {

    @Subscribe
    public void onNetworkJoin(ServerPreConnectEvent event) {
        if (event.getPreviousServer() != null) return;

        final Player player = event.getPlayer();
        INSTANCE.getSkyblockEventBus().post(new ProxyPlayerNetworkJoinEvent(player.getUniqueId(), player.getUsername()));
    }

    @Subscribe
    public void onNetworkQuit(DisconnectEvent event) {
        final Player player = event.getPlayer();
        INSTANCE.getSkyblockEventBus().post(new ProxyPlayerNetworkQuitEvent(player.getUniqueId(), player.getUsername()));
    }
}
