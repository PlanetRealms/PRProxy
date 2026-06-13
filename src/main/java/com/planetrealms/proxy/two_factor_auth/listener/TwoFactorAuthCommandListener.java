package com.planetrealms.proxy.two_factor_auth.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.proxy.Player;
import com.planetrealms.proxy.PRProxy;
import com.planetrealms.protocol.annotation.PRListener;

@PRListener
public class TwoFactorAuthCommandListener {

    @Subscribe(priority = 32_767)
    private void onCommand(CommandExecuteEvent event) {
        if (!(event.getCommandSource() instanceof Player player)) return;
        if (!PRProxy.INSTANCE.getTwoFactorAuthManager().has(player.getUniqueId())) return;

        // ALLOW 2FA COMMANDS
        if (event.getCommand().startsWith("2fa")) return;

        // CHECK IF PLAYER HAS 2FA SETUP ON NOW AND BLOCK THE EVENT
        event.setResult(CommandExecuteEvent.CommandResult.denied());
    }
}
