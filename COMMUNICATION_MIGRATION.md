# PRProxy communication migration

Branch: `feature/proxy-owned-auctions`

This update migrates PRProxy's production message traffic from the old `ProtocolEventBus`
to PRProtocol's typed `ProxyCommunicator`, and updates its test-only traffic to
PREvents' `RabbitMessageBus`.

## Required local dependencies

This branch requires the **new PRProtocol communication package** on
`feature/proxy-owned-auctions` and the **breaking PREvents refactor** in PR #9.
Build/publish those dependencies first; the existing `0.1-SNAPSHOT` local artifacts
containing the old `RabbitEventBus` API will not work.

No old wire compatibility is provided; migrate your backend code before running a mixed network.

## Production API

- `INSTANCE.getCommunicator().broadcast(notification)` for proxy-to-backend notifications.
- `INSTANCE.getCommunicator().notifyBackend(id, notification)` for a single backend.
- `INSTANCE.getCommunicator().requestBackend(id, request)` for one typed RPC.
- Incoming notifications: `onFromBackend(Message.class, handler)`.
- Incoming requests: `handleFromBackend(Request.class, handler)`, returning `CompletionStage<R>`.

`PRCommunicationReflection.registerProxy(...)` discovers and registers all 23 production
handlers through classpath reflection during startup. Each handler implements
`NotificationHandler<E>` or `RequestHandler<Q, R>` and declares a matching
`@PRNotificationListener` or `@PRRequestListener` annotation. Invalid direction,
message type and response type contracts are rejected before consumption starts.
The old manual `ProxyCommunicationHandlers` list is removed.

**Dependency:** Add `PRProtocol_Reflection_Listeners.zip` to PRProtocol
(`feature/proxy-owned-auctions`) and publish its updated artifact before compiling
PRProxy. Do not build PRProxy against the older protocol artifact.

The RabbitMQ consumer starts only after persistent auction/booster state is loaded,
all managers exist and all handlers have been registered.

## RabbitMQ config change

The one-entry `ProtocolEventBusType.SKYBLOCK` map has been removed.
Update any existing external `config.yml` from:

```yaml
rabbitmq:
  events-exchange:
    SKYBLOCK: planetrealms.proxy.events
```

to:

```yaml
rabbitmq:
  events-exchange: planetrealms.proxy.events
```

The queue remains `proxy.proxy.events` and retains broadcast and proxy-ID routing.
The exchange value remains the same by default.

## Payload / response changes

- `PlayerUnloadRequest` now yields `PlayerUnloadResult` (a record), so its
  planet ID is accessed with `response.lastPlanetId()`.
- `PlanetLoadRequest` now yields `PlanetLoadResult`, not an event object.
- Server startup returns `ServerStartupData` directly.
- Trade/auction/booster request handlers return typed `CompletableFuture<R>` directly.
- Notification payloads use the renamed PRProtocol communication classes
  without `Upstream`/`Downstream` prefixes.

## Test infrastructure

The `test` exchange remains separate from PRProtocol communication.
`ProxyTestRequestRegistrations` registers three typed test RPC handlers.

PRProxy now registers the shared `PRTestEvents-proxy` `RPCRequest<R>` classes
directly. The three temporary proxy-owned test wire adapter classes and their
custom message-ID deserializers have been removed. Requests use the class name
as the message type, and PREvents handles the RPC envelopes and responses.

**Dependency order:** PREvents (new `RabbitMessageBus`), PRProtocol,
PRTestEvents PR #6, then PRProxy and PRTestOrchestrator. Refresh the local
`PRTestEvents-proxy:0.1-SNAPSHOT` artifact before building; old RPCEvent
artifacts are incompatible. Production `ProxyCommunicator` traffic is unchanged.

## Scope

This repository changes only PRProxy. The shared test request contracts are
updated separately in PRTestEvents PR #6 and consumed by PRTestOrchestrator PR #27.
PREvents already provides the new transport API.
No mixed-version deployment is supported.
