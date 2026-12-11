package me.rexsystems.rexQuests.quest;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.QuestCatalog;
import me.rexsystems.rexQuests.config.Settings;
import me.rexsystems.rexQuests.config.SoundSpec;
import me.rexsystems.rexQuests.economy.VaultHook;
import me.rexsystems.rexQuests.util.MessageService;
import me.rexsystems.rexQuests.util.SchedulerUtils;
import me.rexsystems.rexQuests.util.TextParser;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Turns game actions into quest progress, and pays out rewards.
 */
public final class QuestService {

    private final RexQuests plugin;
    private final QuestManager manager;
    private volatile boolean warnedNoEconomy;

    public QuestService(RexQuests plugin, QuestManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private QuestCatalog catalog() {
        return plugin.getConfigManager().quests();
    }

    /**
     * Adds progress to every open quest of that type the player has.
     *
     * @param target material or entity type name, or null for types without targets
     */
    public void progress(Player player, QuestType type, String target, long amount) {
        if (player == null || amount <= 0) {
            return;
        }
        Settings s = settings();
        String world = player.getWorld().getName();
        if (s.worldDisabled(world)) {
            return;
        }
        if (s.ignoreCreative() && (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR)) {
            return;
        }
        PlayerQuests data = manager.get(player.getUniqueId());
        if (data == null) {
            return;
        }
        for (QuestPeriod period : QuestPeriod.values()) {
            for (ActiveQuest quest : data.quests(period)) {
                if (quest.completed()) {
                    continue;
                }
                QuestDefinition def = catalog().get(period, quest.id());
                if (def == null || def.type() != type || !def.matches(target) || !def.allowedIn(world)) {
                    continue;
                }
                PlayerQuests.Step step = data.add(period, quest.id(), amount, def.amount());
                if (step == null) {
                    continue;
                }
                if (step.completedNow()) {
                    completed(player, data, def);
                } else if (s.progressActionbar()) {
                    Map<String, String> values = values(player, def, step.quest());
                    MessageService.actionBar(player, raw(s.message("progress-actionbar"), def), values);
                }
            }
        }
    }

    /**
     * Finishes a quest right away, for /quests complete.
     */
    public boolean forceComplete(Player player, QuestDefinition def) {
        PlayerQuests data = manager.get(player.getUniqueId());
        if (data == null) {
            return false;
        }
        PlayerQuests.Step step = data.complete(def.period(), def.id(), def.amount());
        if (step == null) {
            return false;
        }
        completed(player, data, def);
        return true;
    }

    private void completed(Player player, PlayerQuests data, QuestDefinition def) {
        Settings s = settings();
        ActiveQuest quest = data.get(def.period(), def.id());
        Map<String, String> values = values(player, def, quest);
        String key = s.autoClaim() || def.reward().empty() ? "quest-complete" : "quest-complete-claim";
        feedback(player, s.prefixed(key), def, values, "complete");
        if (s.broadcastComplete()) {
            String line = raw(s.prefixed("quest-complete-broadcast"), def);
            for (Player online : Bukkit.getOnlinePlayers()) {
                MessageService.send(online, line, values);
            }
        }
        if (s.autoClaim() || def.reward().empty()) {
            claim(player, data, def, false);
        }
    }

    /**
     * Pays out a finished quest.
     *
     * @return false when the quest isn't finished or was already claimed
     */
    public boolean claim(Player player, QuestPeriod period, String questId) {
        PlayerQuests data = manager.get(player.getUniqueId());
        QuestDefinition def = catalog().get(period, questId);
        if (data == null || def == null) {
            return false;
        }
        return claim(player, data, def, true);
    }

    private boolean claim(Player player, PlayerQuests data, QuestDefinition def, boolean announce) {
        if (!data.claim(def.period(), def.id())) {
            return false;
        }
        Settings s = settings();
        Map<String, String> values = values(player, def, data.get(def.period(), def.id()));
        give(player, def.reward(), values);
        if (announce && !def.reward().empty()) {
            feedback(player, s.prefixed("reward-claimed"), def, values, "claim");
        }
        if (data.takeBonus(def.period(), true)) {
            Reward bonus = s.bonus(def.period());
            give(player, bonus, values);
            feedback(player, s.prefixed("bonus-" + def.period().key()), def, values, "bonus");
        }
        return true;
    }

    /**
     * Gives money and runs reward commands on the global thread, where Folia allows console commands.
     */
    private void give(Player player, Reward reward, Map<String, String> values) {
        if (reward == null || reward.empty()) {
            return;
        }
        UUID id = player.getUniqueId();
        String name = player.getName();
        List<String> commands = reward.commands();
        SchedulerUtils.runSync(plugin, () -> {
            if (reward.money().signum() > 0) {
                if (!VaultHook.deposit(Bukkit.getOfflinePlayer(id), reward.money())) {
                    if (!warnedNoEconomy) {
                        warnedNoEconomy = true;
                        plugin.getLogger().warning("Could not pay quest money to " + name
                                + ". Is Vault installed with an economy plugin?");
                    }
                }
            }
            for (String command : commands) {
                if (command == null || command.isBlank()) {
                    continue;
                }
                String line = command.trim();
                if (line.startsWith("/")) {
                    line = line.substring(1);
                }
                for (Map.Entry<String, String> entry : values.entrySet()) {
                    line = line.replace("{" + entry.getKey() + "}", entry.getValue());
                }
                try {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
                } catch (Exception ex) {
                    plugin.getLogger().warning("Reward command failed: " + line + " (" + ex.getMessage() + ")");
                }
            }
        });
    }

    /**
     * Checks every period, hands out new quests where one started, and tells the player.
     */
    public void refresh(Player player, Instant now) {
        PlayerQuests data = manager.get(player.getUniqueId());
        if (data == null) {
            return;
        }
        List<QuestPeriod> changed = manager.refresh(player, data, now);
        Settings s = settings();
        for (QuestPeriod period : changed) {
            if (data.size(period) == 0) {
                continue;
            }
            MessageService.send(player, s.prefixed("new-quests-" + period.key()), Map.of("player", player.getName()));
            playSound(player, "reset");
        }
    }

    private void feedback(Player player, String message, QuestDefinition def, Map<String, String> values, String sound) {
        MessageService.send(player, raw(message, def), values);
        playSound(player, sound);
    }

    public void playSound(Player player, String key) {
        SoundSpec spec = settings().sound(key);
        if (spec == null) {
            return;
        }
        SchedulerUtils.runForPlayer(plugin, player, () -> spec.play(player));
    }

    /**
     * Puts the quest name in as MiniMessage. Admin text keeps its colors; player names stay escaped.
     */
    public static String raw(String message, QuestDefinition def) {
        if (message == null) {
            return "";
        }
        return message.replace("{name}", def.name()).replace("{quest_name}", def.name());
    }

    public Map<String, String> values(Player player, QuestDefinition def, ActiveQuest quest) {
        Settings s = settings();
        long progress = quest == null ? 0L : quest.progress();
        Map<String, String> values = new HashMap<>();
        values.put("player", player.getName());
        values.put("uuid", player.getUniqueId().toString());
        values.put("quest", def.id());
        values.put("period", s.periodName(def.period()));
        values.put("progress", String.valueOf(progress));
        values.put("goal", String.valueOf(def.amount()));
        values.put("amount", String.valueOf(def.amount()));
        values.put("percent", String.valueOf(me.rexsystems.rexQuests.util.ProgressBar.percent(progress, def.amount())));
        values.put("money", s.money(def.reward().money()));
        return values;
    }

    /**
     * Applies raw MiniMessage tokens first, then escaped ones. Kept here so the menu and chat list agree.
     */
    public static String fill(String line, Map<String, String> rawValues) {
        return TextParser.applyRaw(line, rawValues);
    }
}
