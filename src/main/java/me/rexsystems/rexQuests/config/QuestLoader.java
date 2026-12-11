package me.rexsystems.rexQuests.config;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.quest.QuestDefinition;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.QuestType;
import me.rexsystems.rexQuests.quest.Reward;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads the quest pool from quests.yml. That file is never auto-updated, so quests you delete stay deleted.
 */
final class QuestLoader {

    private final RexQuests plugin;

    QuestLoader(RexQuests plugin) {
        this.plugin = plugin;
    }

    QuestCatalog load() {
        File file = new File(plugin.getDataFolder(), "quests.yml");
        if (!file.exists()) {
            plugin.saveResource("quests.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        Map<QuestPeriod, Map<String, QuestDefinition>> all = new EnumMap<>(QuestPeriod.class);
        for (QuestPeriod period : QuestPeriod.values()) {
            Map<String, QuestDefinition> quests = new LinkedHashMap<>();
            ConfigurationSection section = yaml.getConfigurationSection(period.key());
            if (section != null) {
                for (String id : section.getKeys(false)) {
                    ConfigurationSection entry = section.getConfigurationSection(id);
                    if (entry == null) {
                        continue;
                    }
                    QuestDefinition quest = read(period, id, entry);
                    if (quest != null) {
                        quests.put(quest.id(), quest);
                    }
                }
            }
            if (quests.isEmpty()) {
                plugin.getLogger().warning("quests.yml has no " + period.key() + " quests.");
            }
            all.put(period, quests);
        }
        return new QuestCatalog(all);
    }

    private QuestDefinition read(QuestPeriod period, String rawId, ConfigurationSection entry) {
        String id = rawId.toLowerCase(Locale.ROOT);
        String where = period.key() + "." + rawId;
        QuestType type = QuestType.parse(entry.getString("type"));
        if (type == null) {
            plugin.getLogger().warning("Skipping quest " + where + ": unknown type '" + entry.getString("type") + "'.");
            return null;
        }
        long amount = entry.getLong("amount", 1L);
        if (amount <= 0) {
            plugin.getLogger().warning("Skipping quest " + where + ": amount must be above 0.");
            return null;
        }
        Set<String> targets = new LinkedHashSet<>();
        for (String target : entry.getStringList("targets")) {
            if (target != null && !target.isBlank()) {
                targets.add(target.trim().toUpperCase(Locale.ROOT));
            }
        }
        String single = entry.getString("target");
        if (single != null && !single.isBlank()) {
            targets.add(single.trim().toUpperCase(Locale.ROOT));
        }
        ConfigurationSection rewards = entry.getConfigurationSection("rewards");
        Reward reward = rewards == null ? Reward.NONE : ConfigManager.readReward(rewards);
        return new QuestDefinition(
                id,
                period,
                type,
                targets,
                amount,
                entry.getInt("weight", 10),
                entry.getString("name", "<white>" + rawId),
                entry.getStringList("description"),
                entry.getString("icon", "PAPER"),
                entry.getString("permission", ""),
                entry.getStringList("worlds"),
                reward
        );
    }
}
