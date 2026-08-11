package com.planetrealms.proxy.balancing.impl;

import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.planetrealms.protocol.DebugSourceImpl;
import com.planetrealms.protocol.server.ProtocolServerData;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.proxy.PRConfig.LobbyBalance;
import com.planetrealms.proxy.balancing.BalancedServerFinder;
import com.planetrealms.proxy.player.PRProxyPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.planetrealms.proxy.PRProxy.DEBUG_LOGGER;
import static com.planetrealms.proxy.PRProxy.INSTANCE;

public class SocialBalancedServerFinder implements BalancedServerFinder {
    private final @NotNull ProtocolServerType type;
    private final @NotNull JoinActivityTracker activity = new JoinActivityTracker();
    private final @NotNull SocialServerStateManager states = new SocialServerStateManager();

    public SocialBalancedServerFinder(@NotNull ProtocolServerType type) {
        this.type = type;
    }

    public void register(@NotNull String serverId) {
        states.register(serverId);
    }

    public void remove(@NotNull String serverId) {
        states.remove(serverId);
    }

    @Override
    public @Nullable RegisteredServer findServer(
            @NotNull PRProxyPlayer player,
            @NotNull List<@NotNull ProtocolServerData> servers
    ) {
        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "SocialBalancedServerFinder#findServer called for player "
                        + player.getPlayerId() + " type=" + type
                        + ", candidate servers="
                        + servers.stream().map(ProtocolServerData::serverId).toList()
        );

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Current social server states: " + states.getStates()
        );

        activity.record();
        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Recorded join activity for " + player.getPlayerId()
                        + "; current join rate=" + activity.getRate()
        );

        List<Info> infos = servers.stream()
                .map(data -> {
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "Evaluating candidate server " + data.serverId()
                    );
                    return create(data.serverId());
                })
                .flatMap(Optional::stream)
                .filter(info -> {
                    SocialServerState state = states.get(info.serverId());
                    boolean include = state != SocialServerState.RESERVE;
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "Server " + info.serverId() + " state=" + state
                                    + (include ? " -> included" : " -> excluded (RESERVE)")
                    );
                    return include;
                })
                .toList();

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Active/Seeding candidates after filtering: "
                        + infos.stream().map(Info::serverId).toList()
        );

        if (infos.isEmpty()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "No active/seeding candidates; checking RESERVE servers for promotion"
            );

            Optional<Info> reserve = servers.stream()
                    .map(data -> {
                        DEBUG_LOGGER.info(
                                DebugSourceImpl.SOCIAL_BALANCING,
                                "Inspecting RESERVE candidate " + data.serverId()
                        );
                        return create(data.serverId());
                    })
                    .flatMap(Optional::stream)
                    .filter(info -> {
                        boolean isReserve = states.get(info.serverId()) == SocialServerState.RESERVE;
                        DEBUG_LOGGER.info(
                                DebugSourceImpl.SOCIAL_BALANCING,
                                "Server " + info.serverId() + " is RESERVE=" + isReserve
                        );
                        return isReserve;
                    })
                    .min(Comparator.comparingInt(Info::players));

            if (reserve.isPresent()) {
                String promotedId = reserve.get().serverId();
                DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "Promoting RESERVE server " + promotedId + " to SEEDING"
                );
                states.set(promotedId, SocialServerState.SEEDING);
                infos = List.of(reserve.get());
                DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "New active candidate list after promotion: "
                                + infos.stream().map(Info::serverId).toList()
                );
            } else {
                DEBUG_LOGGER.info(
                        DebugSourceImpl.SOCIAL_BALANCING,
                        "No RESERVE servers available to promote; will return null"
                );
            }
        }

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Searching for SEEDING server with players < "
                        + LobbyBalance.SEEDING_TARGET.get()
        );

        Optional<Info> seeding = infos.stream()
                .filter(info -> {
                    SocialServerState state = states.get(info.serverId());
                    boolean isSeeding = state == SocialServerState.SEEDING;
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "Server " + info.serverId() + " state=" + state
                                    + ", isSeeding=" + isSeeding
                                    + ", players=" + info.players()
                    );
                    return isSeeding;
                })
                .filter(info -> {
                    boolean belowTarget = info.players() < LobbyBalance.SEEDING_TARGET.get();
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "Server " + info.serverId()
                                    + " players=" + info.players()
                                    + " < SEEDING_TARGET=" + LobbyBalance.SEEDING_TARGET.get()
                                    + " -> " + (belowTarget ? "below" : "at/above") + " target"
                    );
                    return belowTarget;
                })
                .min(Comparator.comparingInt(Info::players));

        if (seeding.isPresent()) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Found SEEDING server: " + seeding.get().serverId()
                            + " with " + seeding.get().players() + " players"
            );
        } else {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "No suitable SEEDING server found"
            );
        }

        final List<Info> finalInfos = infos;

        DEBUG_LOGGER.info(
                DebugSourceImpl.SOCIAL_BALANCING,
                "Attempting selection: SEEDING -> fullest below SOFT_CAP -> least loaded"
        );

        Optional<Info> selected = seeding
                .or(() -> {
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "No SEEDING server; searching for fullest server below SOFT_CAP="
                                    + LobbyBalance.SOFT_CAP.get()
                    );
                    return finalInfos.stream()
                            .filter(info -> {
                                boolean belowSoftCap = info.players() < LobbyBalance.SOFT_CAP.get();
                                DEBUG_LOGGER.info(
                                        DebugSourceImpl.SOCIAL_BALANCING,
                                        "Server " + info.serverId()
                                                + " players=" + info.players()
                                                + " < SOFT_CAP=" + LobbyBalance.SOFT_CAP.get()
                                                + " -> " + (belowSoftCap ? "below" : "at/above") + " soft cap"
                                );
                                return belowSoftCap;
                            })
                            .max(Comparator.comparingInt(Info::players));
                })
                .or(() -> {
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "No server below SOFT_CAP; searching for least loaded server below HARD_CAP="
                                    + LobbyBalance.HARD_CAP.get()
                    );

                    return finalInfos.stream()
                            .filter(info -> {
                                boolean belowMax = info.players() < LobbyBalance.HARD_CAP.get();
                                DEBUG_LOGGER.info(
                                        DebugSourceImpl.SOCIAL_BALANCING,
                                        "Server " + info.serverId()
                                                + " players=" + info.players()
                                                + " < HARD_CAP=" + LobbyBalance.HARD_CAP.get()
                                                + " -> " + (belowMax ? "below" : "at/above") + " hard cap"
                                );
                                return belowMax;
                            })
                            .min(Comparator.comparingInt(Info::players));
                });

        RegisteredServer result = selected
                .flatMap(info -> {
                    DEBUG_LOGGER.info(
                            DebugSourceImpl.SOCIAL_BALANCING,
                            "Resolving RegisteredServer for selected Info: serverId="
                                    + info.serverId()
                    );
                    return resolve(info.serverId());
                })
                .orElse(null);

        if (result != null) {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "Selected " + result.getServerInfo().getName() + " for "
                            + player.getPlayerId()
                            + " type=" + type
                            + " joinRate=" + activity.getRate()
            );
        } else {
            DEBUG_LOGGER.info(
                    DebugSourceImpl.SOCIAL_BALANCING,
                    "No server available for player " + player.getPlayerId()
                            + ": all candidates are at or above HARD_CAP="
                            + LobbyBalance.HARD_CAP.get()
            );
        }

        return result;
    }

    private Optional<Info> create(String serverId) {
        return resolve(serverId).map(server -> new Info(serverId, server.getPlayersConnected().size()));
    }

    private Optional<RegisteredServer> resolve(String serverId) {
        return INSTANCE.getServer().getServer(serverId);
    }

    private record Info(String serverId, int players) {
    }
}