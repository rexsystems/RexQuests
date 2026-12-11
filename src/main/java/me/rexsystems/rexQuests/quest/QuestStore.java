package me.rexsystems.rexQuests.quest;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * One YAML file per player in {@code playerdata/}. Writes go to a temp file first, then replace the old file.
 */
public final class QuestStore {

    private final File folder;
    private final Logger logger;

    public QuestStore(File folder, Logger logger) {
        this.folder = folder;
        this.logger = logger;
    }

    private File file(UUID id) {
        return new File(folder, id + ".yml");
    }

    public PlayerQuests load(UUID id, String name) {
        PlayerQuests data = new PlayerQuests(id, name);
        File file = file(id);
        if (!file.exists()) {
            return data;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (name == null || name.isBlank()) {
            data.name(yaml.getString("name", "?"));
        }
        for (QuestPeriod period : QuestPeriod.values()) {
            ConfigurationSection section = yaml.getConfigurationSection(period.key());
            if (section == null) {
                continue;
            }
            List<ActiveQuest> list = new ArrayList<>();
            ConfigurationSection active = section.getConfigurationSection("quests");
            if (active != null) {
                for (String questId : active.getKeys(false)) {
                    ConfigurationSection q = active.getConfigurationSection(questId);
                    if (q == null) {
                        continue;
                    }
                    list.add(new ActiveQuest(questId, Math.max(0L, q.getLong("progress", 0L)),
                            q.getBoolean("completed", false), q.getBoolean("claimed", false)));
                }
            }
            data.restore(period, section.getString("period", ""), list,
                    section.getBoolean("bonus", false), section.getInt("lifetime", 0));
        }
        data.takeDirty();
        return data;
    }

    /**
     * Turns the player's state into file text. Cheap, so it can run on the thread that owns the data.
     */
    public static String snapshot(PlayerQuests data) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", data.name());
        for (QuestPeriod period : QuestPeriod.values()) {
            String base = period.key();
            yaml.set(base + ".period", data.key(period));
            yaml.set(base + ".bonus", data.bonusGiven(period));
            yaml.set(base + ".lifetime", data.lifetime(period));
            yaml.createSection(base + ".quests");
            for (ActiveQuest quest : data.quests(period)) {
                String path = base + ".quests." + quest.id();
                yaml.set(path + ".progress", quest.progress());
                yaml.set(path + ".completed", quest.completed());
                yaml.set(path + ".claimed", quest.claimed());
            }
        }
        return yaml.saveToString();
    }

    public void write(UUID id, String text) {
        synchronized (this) {
            try {
                if (!folder.exists() && !folder.mkdirs()) {
                    throw new IOException("Could not create " + folder);
                }
                File file = file(id);
                Path temp = new File(folder, file.getName() + ".tmp").toPath();
                Files.writeString(temp, text, StandardCharsets.UTF_8);
                try {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (IOException atomicFailed) {
                    Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException ex) {
                logger.warning("Could not save quests for " + id + ": " + ex.getMessage());
            }
        }
    }
}
