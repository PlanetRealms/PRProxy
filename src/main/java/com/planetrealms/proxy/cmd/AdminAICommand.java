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
import dev.jorel.commandapi.executors.CommandArguments;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
                .thenNested(
                        new LiteralArgument("chat"),
                        new LiteralArgument("usage")
                                .executes(this::showChatUsage)
                );
    }

    private void showChatUsage(CommandSource sender, CommandArguments args) {
        final List<GameServer> servers = INSTANCE.getGameServerManager().getValues().stream()
                .filter(server -> server.getServerStatus() == GameServerStatus.AVAILABLE)
                .toList();

        if (servers.isEmpty()) {
            sender.sendMessage(ColorUtils.color("<red>No available backend servers to query."));
            return;
        }

        sender.sendMessage(ColorUtils.color(
                "<gray>Collecting AI chat usage from <yellow><servers><gray> backend server(s)...",
                Placeholder.parsed("servers", String.valueOf(servers.size()))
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

        final List<String> lines = new ArrayList<>(List.of(
                "<gold><b>AI Chat Usage</b>",
                "<gray>Backend responses: <white><responses>/<servers>",
                "<gray>AI requests: <white><ai_requests>",
                "<gray>Completed requests: <white><completed_requests>",
                "<gray>Local filter matches: <white><local_matches>",
                "<gray>AI violations: <white><ai_violations>",
                "<gray>API errors: <white><api_errors>",
                "<gray>Input tokens: <white><input_tokens>",
                "<gray>Cached input tokens: <white><cached_input_tokens> <dark_gray>(<cache_percentage>%)",
                "<gray>Output tokens: <white><output_tokens>",
                "<gray>Average AI latency: <white><average_latency>ms",
                "<gray>Learned filters: <white><learned_filters>"
        ));

        if (minLearnedFilters != maxLearnedFilters)
            lines.add("<yellow>Learned filter caches differ between servers: <min_filters>-<max_filters>");

        final List<String> failedServers = results.stream()
                .filter(result -> result.usage() == null)
                .map(ServerUsageResult::serverId)
                .toList();
        if (!failedServers.isEmpty())
            lines.add("<yellow>No usage response from: <failed_servers>");

        sender.sendMessage(Component.join(
                JoinConfiguration.newlines(),
                ColorUtils.color(
                        lines,
                        Placeholder.parsed("responses", String.valueOf(successful.size())),
                        Placeholder.parsed("servers", String.valueOf(results.size())),
                        Placeholder.parsed("ai_requests", format(aiRequests)),
                        Placeholder.parsed("completed_requests", format(completedRequests)),
                        Placeholder.parsed("local_matches", format(localMatches)),
                        Placeholder.parsed("ai_violations", format(aiViolations)),
                        Placeholder.parsed("api_errors", format(apiErrors)),
                        Placeholder.parsed("input_tokens", format(inputTokens)),
                        Placeholder.parsed("cached_input_tokens", format(cachedInputTokens)),
                        Placeholder.parsed("cache_percentage", String.format(Locale.US, "%.1f", cachePercentage)),
                        Placeholder.parsed("output_tokens", format(outputTokens)),
                        Placeholder.parsed("average_latency", format(averageLatencyMillis)),
                        Placeholder.parsed("learned_filters", format(maxLearnedFilters)),
                        Placeholder.parsed("min_filters", format(minLearnedFilters)),
                        Placeholder.parsed("max_filters", format(maxLearnedFilters)),
                        Placeholder.parsed("failed_servers", String.join(", ", failedServers))
                )
        ));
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
