package gg.mylittleplanet.proxy.logger;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Enum representing various debug sources within the MLPProxy plugin which might need to be logged or debugged.
 *
 * @implNote There should preferably be as much separation of concerns as possible, so each source should represent a distinct module or feature.
 * Try to avoid combining multiple functionalities into a single sourc.
 */
@RequiredArgsConstructor
@Getter
public enum DebugSource implements gg.mylittleplanet.commons.logger.DebugSource {
    RABBITMQ("rabbitmq"),
    UNKNOWN("unknown"),
    REFLECTION("reflection"),
    BACKEND_PING("backend-ping"),
    PLAYER_DATA("player-data"),
    SERVER_CONNECTION("server-connection"),
    LOBBY_BALANCING("lobby-balancing"),
    PLANET_BALANCING("planet-balancing"),
    PROXY_EVENT_BUS("proxy-event-bus"),
    PLANET_EVENTS("planet-events");

    private final @NotNull String id;
}
