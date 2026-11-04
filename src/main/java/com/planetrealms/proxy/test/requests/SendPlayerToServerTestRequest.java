package com.planetrealms.proxy.test.requests;

import com.google.gson.annotations.SerializedName;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCRequest;
import com.planetrealms.protocol.server.ProtocolServerType;
import com.planetrealms.testevents.proxy.ProxyServer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;

/** Proxy-side wire adapter until PRTestEvents migrates to the new PREvents request API. */
@Getter
@RequiredArgsConstructor
public final class SendPlayerToServerTestRequest implements RPCRequest<ProxyServer> {
    public static final String WIRE_TYPE = "com.planetrealms.testevents.proxy.impl.SendPlayerToServerEvent";

    @SerializedName(value = "originInstanceId", alternate = {"originServerId"})
    private final @NotNull String originInstanceId;
    private final @NotNull String playerName;
    private final @NotNull ProtocolServerType targetServerType;

    @Override
    public @NotNull String getMessageType() {
        return WIRE_TYPE;
    }

    @Override
    public @NotNull Type getResponseType() {
        return ProxyServer.class;
    }
}
