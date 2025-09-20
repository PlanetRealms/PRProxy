package gg.mylittleplanet.proxy.two_factor_auth.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.proxy.Player;
import gg.mylittleplanet.proxy.two_factor_auth.TwoFactorAuthManager;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class TwoFactorAuthCommandListener {
    private final TwoFactorAuthManager manager;

    @Subscribe(priority = 32_767)
    private void onCommand(CommandExecuteEvent event) {
        System.out.println("EVENT");
        if (!(event.getCommandSource() instanceof Player player)) return;
        System.out.println("PLAYER");
        if (!manager.has(player.getUniqueId())) return;
        System.out.println("IS IN 2FA SETUP");
        // CHECK IF PLAYER HAS 2FA SETUP ON NOW AND BLOCK THE EVENT
        event.setResult(CommandExecuteEvent.CommandResult.denied());
    }
}
