package me.rexsystems.rexQuests.command;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.QuestCatalog;
import me.rexsystems.rexQuests.config.Settings;
import me.rexsystems.rexQuests.menu.QuestMenu;
import me.rexsystems.rexQuests.quest.ActiveQuest;
import me.rexsystems.rexQuests.quest.PlayerQuests;
import me.rexsystems.rexQuests.quest.QuestDefinition;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.QuestService;
import me.rexsystems.rexQuests.util.MessageService;
import me.rexsystems.rexQuests.util.SchedulerUtils;
import me.rexsystems.rexQuests.util.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class QuestCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN = "rexquests.admin";

    private final RexQuests plugin;

    public QuestCommand(RexQuests plugin) {
        this.plugin = plugin;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            return sender instanceof Player player ? open(player) : help(sender);
        }
        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "menu", "gui", "open" -> sender instanceof Player player ? open(player) : help(sender);
            case "list" -> list(sender);
            case "reset", "reroll" -> reset(sender, args);
            case "complete", "finish" -> complete(sender, args);
            case "reload" -> reload(sender);
            default -> help(sender);
        };
    }

    private boolean help(CommandSender sender) {
        Settings s = settings();
        send(sender, "help-header", Map.of());
        for (String line : s.help()) {
            MessageService.send(sender, line);
        }
        if (sender.hasPermission(ADMIN)) {
            for (String line : s.adminHelp()) {
                MessageService.send(sender, line);
            }
        }
        return true;
    }

    private boolean open(Player player) {
        if (!player.hasPermission("rexquests.use")) {
            send(player, "no-permission", Map.of());
            return true;
        }
        plugin.service().refresh(player, Instant.now());
        QuestMenu.open(plugin, player);
        plugin.service().playSound(player, "open");
        return true;
    }

    private boolean list(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, "players-only", Map.of());
            return true;
        }
        if (!player.hasPermission("rexquests.use")) {
            send(player, "no-permission", Map.of());
            return true;
        }
        plugin.service().refresh(player, Instant.now());
        PlayerQuests data = plugin.quests().get(player.getUniqueId());
        if (data == null) {
            send(player, "loading", Map.of());
            return true;
        }
        Settings s = settings();
        QuestCatalog catalog = plugin.getConfigManager().quests();
        Instant now = Instant.now();
        for (QuestPeriod period : QuestPeriod.values()) {
            Duration left = Duration.between(now, s.schedule().nextReset(period, now).toInstant());
            send(player, "list-header", Map.of(
                    "period", s.periodName(period),
                    "reset", TimeFormat.format(left),
                    "completed", String.valueOf(data.completed(period)),
                    "total", String.valueOf(data.size(period))));
            for (ActiveQuest quest : data.quests(period)) {
                QuestDefinition def = catalog.get(period, quest.id());
                if (def == null) {
                    continue;
                }
                String status = !quest.completed() ? s.message("list-status-open")
                        : !quest.claimed() ? s.message("list-status-claim") : s.message("list-status-done");
                String line = QuestService.fill(s.message("list-line"), Map.of(
                        "name", def.name(),
                        "status", status,
                        "bar", s.bar(quest.progress(), def.amount())));
                MessageService.send(player, line, plugin.service().values(player, def, quest));
            }
        }
        return true;
    }

    private boolean reset(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length < 2) {
            send(sender, "usage-reset", Map.of());
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            send(sender, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        List<QuestPeriod> periods = new ArrayList<>();
        String which = args.length >= 3 ? args[2].toLowerCase(Locale.ROOT) : "all";
        if (which.equals("all") || which.equals("both")) {
            periods.addAll(List.of(QuestPeriod.values()));
        } else {
            QuestPeriod period = QuestPeriod.parse(which);
            if (period == null) {
                send(sender, "usage-reset", Map.of());
                return true;
            }
            periods.add(period);
        }
        SchedulerUtils.runForPlayer(plugin, target, () -> {
            PlayerQuests data = plugin.quests().get(target.getUniqueId());
            if (data == null) {
                send(sender, "unknown-player", Map.of("player", target.getName()));
                return;
            }
            Instant now = Instant.now();
            for (QuestPeriod period : periods) {
                plugin.quests().reroll(target, data, period, now);
                send(sender, "admin-reset", Map.of("player", target.getName(), "period", settings().periodName(period)));
                send(target, "new-quests-" + period.key(), Map.of("player", target.getName()));
            }
        });
        return true;
    }

    private boolean complete(CommandSender sender, String[] args) {
        if (!sender.hasPermission(ADMIN)) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        if (args.length < 3) {
            send(sender, "usage-complete", Map.of());
            return true;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            send(sender, "unknown-player", Map.of("player", args[1]));
            return true;
        }
        String questId = args[2].toLowerCase(Locale.ROOT);
        SchedulerUtils.runForPlayer(plugin, target, () -> {
            PlayerQuests data = plugin.quests().get(target.getUniqueId());
            QuestDefinition def = data == null ? null : findOpen(data, questId);
            Map<String, String> values = Map.of("player", target.getName(), "quest", questId);
            if (def == null || !plugin.service().forceComplete(target, def)) {
                send(sender, "admin-no-quest", values);
                return;
            }
            send(sender, "admin-complete", values);
        });
        return true;
    }

    private QuestDefinition findOpen(PlayerQuests data, String questId) {
        for (QuestPeriod period : QuestPeriod.values()) {
            ActiveQuest quest = data.get(period, questId);
            if (quest != null && !quest.completed()) {
                return plugin.getConfigManager().quests().get(period, questId);
            }
        }
        return null;
    }

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission(ADMIN)) {
            send(sender, "no-permission", Map.of());
            return true;
        }
        plugin.reloadPlugin();
        QuestCatalog catalog = plugin.getConfigManager().quests();
        send(sender, "reload", Map.of(
                "daily", String.valueOf(catalog.count(QuestPeriod.DAILY)),
                "weekly", String.valueOf(catalog.count(QuestPeriod.WEEKLY))));
        return true;
    }

    private void send(CommandSender sender, String key, Map<String, String> values) {
        MessageService.send(sender, settings().prefixed(key), values);
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> options = new ArrayList<>();
        boolean admin = sender.hasPermission(ADMIN);
        if (args.length == 1) {
            options.addAll(List.of("help", "list"));
            if (admin) {
                options.addAll(List.of("reset", "complete", "reload"));
            }
        } else if (admin && args.length == 2 && (args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("complete"))) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                options.add(online.getName());
            }
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("reset")) {
            options.addAll(List.of("daily", "weekly", "all"));
        } else if (admin && args.length == 3 && args[0].equalsIgnoreCase("complete")) {
            Player target = Bukkit.getPlayerExact(args[1]);
            PlayerQuests data = target == null ? null : plugin.quests().get(target.getUniqueId());
            if (data != null) {
                for (QuestPeriod period : QuestPeriod.values()) {
                    for (ActiveQuest quest : data.quests(period)) {
                        if (!quest.completed()) {
                            options.add(quest.id());
                        }
                    }
                }
            }
        }
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(typed)) {
                out.add(option);
            }
        }
        return out;
    }
}
