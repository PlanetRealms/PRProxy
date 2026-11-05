# PRProxy messaging

## Production traffic

PRProxy uses the typed `ProxyCommunicator` from PRProtocol; production
notifications and RPCs do not go through the test bus.

- `broadcast(notification)` sends to backends.
- `notifyBackend(backendId, notification)` targets one backend.
- `requestBackend(backendId, request)` sends a typed RPC.
- `onFromBackend(...)` receives backend notifications.
- `handleFromBackend(...)` handles backend requests.

`PRCommunicationReflection.registerProxy(...)` discovers the production
handlers annotated with `@PRNotificationListener` / `@PRRequestListener`.
The production consumer starts after managers and persistent auction/booster
state have initialized.

Production exchange configuration:

```yaml
rabbitmq:
  events-exchange: planetrealms.proxy.events
```

## Test traffic

The test infrastructure stays on its **separate** RabbitMQ exchange
(`test.exchange` in `config.yml`) using PREvents'
`RabbitMessageBus<RabbitMessage>`. It is not part of the production
`PRCommunication` hierarchy.

PRProxy registers the following **shared PRTestEvents-proxy** request classes
directly on the test bus:

- `GetPlayerServerRequest`
- `GetRegisteredServersRequest`
- `SendPlayerToServerRequest`

All three are `RPCRequest<R>` implementations in the
`com.planetrealms.testevents.proxy.request` package. Request message types
are their class names and reply types are provided by `getResponseType()`.
PREvents handles RabbitMQ headers, correlation IDs, async handlers and typed
replies. No proxy-specific wire adapters, `WIRE_TYPE` constants or custom
deserializers are necessary.

## Build and deployment order

1. Build/publish **PREvents** (already migrated to `RabbitMessageBus`).
2. Build/publish **PRProtocol-all** (typed communicators).
3. Merge/build/publish **PRTestEvents PR #6**.
4. Build/deploy **PRProxy PR #37**.
5. Build/run **PRTestOrchestrator PR #27** using fresh matching JARs.

Local Gradle dependency: `PRTestEvents-proxy:0.1-SNAPSHOT`. Replace stale
Maven Local and test orchestrator `libs/` artifacts before building. This is
a coordinated breaking migration; mixed old/new test messages are unsupported.

The existing typed production auction, booster, trade and planet communication
is unchanged by the test-only migration.
