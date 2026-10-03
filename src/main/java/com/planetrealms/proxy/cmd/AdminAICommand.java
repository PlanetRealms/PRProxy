package com.planetrealms.proxy.cmd;

import com.planetrealms.commons.utils.ColorUtils;
import com.planetrealms.protocol.ai.chat.ProtocolAiChatUsageData;
import com.planetrealms.protocol.annotation.PRCommand;
import com.planetrealms.protocol.event.ai.DownstreamAiChatUsageRequestEvent;
import com.planetrealms.proxy.ProtocolEventBusType;
import com.planetrealms.proxy.server.downstream.GameServer;
import com.planetrealms.proxy.server.downstream.GameServerStatus;
import com.velocitypowered.api.command.CommandSource;
import dev.jorel.commandapi.arguments.LiteralArgument;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import static com.planetrealms.proxy.PRProxy.INSTANCE;

@PRCommand
public class AdminAICommand extends VelocityUsageCommandTree {

    public AdminAICommand() {
        super("adminai");

        this.withPermission("pr.admin.command.adminai")
                .then(new LiteralArgument("chat")
                        .then(new LiteralArgument("usage")
                                .executes((sender, args) -> this.showChatUsage(sender))
                        )
                );
    }

    private void showChatUsage(@NotNull final CommandSource sender) {
        final List<GameServer> servers = INSTANCE.getGameServerManager().getValues().stream()
                .filter(server -> server.getServerStatus() == GameServerStatus.AVAILABLE)
                .toList();

        if (servers.isEmpty()) {
            sender.sendMessage(ColorUtils.color("<red>No available backend servers to query."));
            return;
        }

        sender.sendMessage(ColorUtils.color(
                "<gray>Collecting AI chat usage from <yellow>" + servers.size() + "<gray> backend server(s)..."
        ));

        final List<CompletableFuture<ServerUsageResult>> requests = servers.stream()
                .map(this::requestUsage)
                .toList();

        CompletableFuture.allOf(requests.toArray(CompletableFuture[]::new))
                .thenRun(() -> this.sendUsage(sender, requests));
    }

    private @NotNull CompletableFuture<ServerUsageResult> requestUsage(@NotNull final GameServer server) {
        return INSTANCE.getBus(ProtocolEventBusType.SKYBLOCK)
                .postToServerAndWaitForResponse(
                        new DownstreamAiChatUsageRequestEvent(),
                        server.getServerId()
                )
                .handle((usage, throwable) -> new ServerUsageResult(
                        server.getServerId(),
                        usage,
                        throwable
                ));
    }

    private void sendUsage(
            @NotNull final CommandSource sender,
            @NotNull final List<@NotNull CompletableFuture<ServerUsageResult>> requests
    ) {
        final List<ServerUsageResult> results = requests.stream()
                .map(CompletableFuture::join)
                .toList();
        final List<ProtocolAiChatUsageData> successful = results.stream()
                .map(ServerUsageResult::usage)
                .filter(Objects::nonNull)
                .toList();

        if (successful.isEmpty()) {
            sender.sendMessage(ColorUtils.color("<red>Unable to retrieve AI chat usage from any backend server."));
            return;
        }

        long aiRequests = 0;
        long completedRequests = 0;
        long localMatches = 0;
        long aiViolations = 0;
        long apiErrors = 0;
        long inputTokens = 0;
        long cachedInputTokens = 0;
        long outputTokens = 0;
        long totalLatencyMillis = 0;
        int minLearnedFilters = Integer.MAX_VALUE;
        int maxLearnedFilters = 0;

        for (final ProtocolAiChatUsageData usage : successful) {
            aiRequests += usage.aiRequests();
            completedRequests += usage.completedRequests();
            localMatches += usage.localMatches();
            aiViolations += usage.aiViolations();
            apiErrors += usage.apiErrors();
            inputTokens += usage.inputTokens();
            cachedInputTokens += usage.cachedInputTokens();
            outputTokens += usage.outputTokens();
            totalLatencyMillis += usage.totalLatencyMillis();
            minLearnedFilters = Math.min(minLearnedFilters, usage.learnedFilterCount());
            maxLearnedFilters = Math.max(maxLearnedFilters, usage.learnedFilterCount());
        }

        final long averageLatencyMillis = completedRequests == 0
                ? 0
                : totalLatencyMillis / completedRequests;
        final double cachePercentage = inputTokens == 0
                ? 0D
                : cachedInputTokens * 100D / inputTokens;

        final List<String> lines = new ArrayList<>();
        lines.add("<gold><b>AI Chat Usage</b>");
        lines.add("<gray>Backend responses: <white>" + successful.size() + "/" + results.size());
        lines.add("<gray>AI requests: <white>" + format(aiRequests));
        lines.add("<gray>Completed requests: <white>" + format(completedRequests));
        lines.add("<gray>Local filter matches: <white>" + format(localMatches));
        lines.add("<gray>AI violations: <white>" + format(aiViolations));
        lines.add("<gray>API errors: <white>" + format(apiErrors));
        lines.add("<gray>Input tokens: <white>" + format(inputTokens));
        lines.add("<gray>Cached input tokens: <white>" + format(cachedInputTokens)
                + " <dark_gray>(" + String.format(Locale.US, "%.1f", cachePercentage) + "%)");
        lines.add("<gray>Output tokens: <white>" + format(outputTokens));
        lines.add("<gray>Average AI latency: <white>" + format(averageLatencyMillis) + "ms");
        lines.add("<gray>Learned filters: <white>" + format(maxLearnedFilters));

        if (minLearnedFilters != maxLearnedFilters)
            lines.add("<yellow>Learned filter caches differ between servers: "
                    + minLearnedFilters + "-" + maxLearnedFilters);

        final List<String> failedServers = results.stream()
                .filter(result -> result.usage() == null)
                .map(ServerUsageResult::serverId)
                .toList();
        if (!failedServers.isEmpty())
            lines.add("<yellow>No usage response from: " + String.join(", ", failedServers));

        lines.forEach(line -> sender.sendMessage(ColorUtils.color(line)));
    }

    private static @NotNull String format(final long value) {
        return String.format(Locale.US, "%,d", value);
    }

    private record ServerUsageResult(
            @NotNull String serverId,
            ProtocolAiChatUsageData usage,
            Throwable throwable
    ) {
    }
}
