package me.rexsystems.rexQuests.papi;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.Settings;
import me.rexsystems.rexQuests.quest.ActiveQuest;
import me.rexsystems.rexQuests.quest.PlayerQuests;
import me.rexsystems.rexQuests.quest.QuestDefinition;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.util.ProgressBar;
import me.rexsystems.rexQuests.util.TimeFormat;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * %rexquests_daily_completed%, %rexquests_daily_1_progress% and the rest. See docs/reference/placeholders.md.
 */
public final class RexQuestsPlaceholders extends PlaceholderExpansion {

    private final RexQuests plugin;

    public RexQuestsPlaceholders(RexQuests plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rexquests";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RexSystems";
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        Settings s = plugin.getConfigManager().settings();
        String key = params.toLowerCase(Locale.ROOT);
        Instant now = Instant.now();

        for (QuestPeriod period : QuestPeriod.values()) {
            if (key.equals(period.key() + "_reset")) {
                return TimeFormat.format(Duration.between(now, s.schedule().nextReset(period, now).toInstant()));
            }
            if (key.equals(period.key() + "_reset_seconds")) {
                return String.valueOf(Math.max(0L,
                        Duration.between(now, s.schedule().nextReset(period, now).toInstant()).getSeconds()));
            }
        }

        PlayerQuests data = player == null ? null : plugin.quests().get(player.getUniqueId());
        if (data == null) {
            return key.endsWith("_name") || key.endsWith("_bar") || key.endsWith("_status") ? "" : "0";
        }

        switch (key) {
            case "completed_total" -> {
                return String.valueOf(data.lifetimeTotal());
            }
            case "completed_daily" -> {
                return String.valueOf(data.lifetime(QuestPeriod.DAILY));
            }
            case "completed_weekly" -> {
                return String.valueOf(data.lifetime(QuestPeriod.WEEKLY));
            }
            default -> {
            }
        }

        for (QuestPeriod period : QuestPeriod.values()) {
            String prefix = period.key() + "_";
            if (!key.startsWith(prefix)) {
                continue;
            }
            String rest = key.substring(prefix.length());
            switch (rest) {
                case "done" -> {
                    return String.valueOf(data.completed(period));
                }
                case "total" -> {
                    return String.valueOf(data.size(period));
                }
                case "all_done" -> {
                    return String.valueOf(data.size(period) > 0 && data.completed(period) == data.size(period));
                }
                default -> {
                }
            }
            return slot(period, rest, data, s);
        }
        return null;
    }

    /**
     * &lt;n&gt;_name, &lt;n&gt;_id, &lt;n&gt;_progress, &lt;n&gt;_goal, &lt;n&gt;_percent, &lt;n&gt;_bar, &lt;n&gt;_completed, &lt;n&gt;_status
     */
    private String slot(QuestPeriod period, String rest, PlayerQuests data, Settings s) {
        String[] parts = rest.split("_", 2);
        if (parts.length < 2) {
            return null;
        }
        int position;
        try {
            position = Integer.parseInt(parts[0]);
        } catch (NumberFormatException ex) {
            return null;
        }
        List<ActiveQuest> quests = data.quests(period);
        ActiveQuest quest = position >= 1 && position <= quests.size() ? quests.get(position - 1) : null;
        QuestDefinition def = quest == null ? null : plugin.getConfigManager().quests().get(period, quest.id());
        if (quest == null || def == null) {
            return switch (parts[1]) {
                case "progress", "goal", "percent" -> "0";
                case "completed" -> "false";
                default -> "";
            };
        }
        return switch (parts[1]) {
            case "name" -> def.name();
            case "id" -> def.id();
            case "progress" -> String.valueOf(quest.progress());
            case "goal" -> String.valueOf(def.amount());
            case "percent" -> String.valueOf(ProgressBar.percent(quest.progress(), def.amount()));
            case "bar" -> s.bar(quest.progress(), def.amount());
            case "completed" -> String.valueOf(quest.completed());
            case "status" -> !quest.completed() ? s.message("list-status-open")
                    : !quest.claimed() ? s.message("list-status-claim") : s.message("list-status-done");
            default -> null;
        };
    }
}
