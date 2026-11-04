package com.planetrealms.proxy.test.requests;

import com.google.gson.reflect.TypeToken;
import com.google.gson.annotations.SerializedName;
import com.planetrealms.event.impl.rabbitmq.rpc.RPCRequest;
import com.planetrealms.protocol.server.ProtocolServerType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Set;

/** Proxy-side wire adapter until PRTestEvents migrates to the new PREvents request API. */
@Getter
@RequiredArgsConstructor
public final class GetRegisteredServersTestRequest implements RPCRequest<Set<String>> {
    public static final String WIRE_TYPE = "com.planetrealms.testevents.proxy.impl.GetRegisteredServersEvent";

    @SerializedName(value = "originInstanceId", alternate = {"originServerId"})
    private final @NotNull String originInstanceId;
    private final @Nullable List<ProtocolServerType> serverTypes;

    @Override
    public @NotNull String getMessageType() {
        return WIRE_TYPE;
    }

    @Override
    public @NotNull Type getResponseType() {
        return new TypeToken<Set<String>>() { }.getType();
    }
}
