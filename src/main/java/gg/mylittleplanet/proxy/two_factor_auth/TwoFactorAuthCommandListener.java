package gg.mylittleplanet.proxy.two_factor_auth;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;

public class TwoFactorAuthCommandListener {

    @Subscribe(priority = 32_767)
    private void onCommand(CommandExecuteEvent event) {
        // CHECK IF PLAYER HAS 2FA SETUP ON NOW AND BLOCK THE EVENT
        event.setResult(CommandExecuteEvent.CommandResult.denied());
    }
}
