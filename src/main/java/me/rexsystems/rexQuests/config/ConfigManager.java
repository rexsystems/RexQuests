package me.rexsystems.rexQuests.config;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.ResetSchedule;
import me.rexsystems.rexQuests.quest.Reward;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigManager {

    private final RexQuests plugin;
    private Settings settings;
    private QuestCatalog quests = QuestCatalog.empty();

    public ConfigManager(RexQuests plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        new ConfigAutoUpdater(plugin).update();
        plugin.reloadConfig();
        this.settings = read(plugin.getConfig());
        this.quests = new QuestLoader(plugin).load();
    }

    public void reload() {
        load();
    }

    public Settings settings() {
        return settings;
    }

    public QuestCatalog quests() {
        return quests;
    }

    private Settings read(FileConfiguration config) {
        Map<String, String> messages = new HashMap<>();
        ConfigurationSection messageSection = config.getConfigurationSection("messages");
        if (messageSection != null) {
            for (String key : messageSection.getKeys(false)) {
                if (messageSection.isString(key)) {
                    messages.put(key, messageSection.getString(key, ""));
                }
            }
        }
        messages.putIfAbsent("prefix", "<gray>[<gold>Quests</gold>]</gray> ");

        String format = config.getString("settings.number-format", "short");
        boolean compact = format == null || !format.equalsIgnoreCase("full");

        ResetSchedule schedule = new ResetSchedule(
                zone(config.getString("settings.timezone", "")),
                time(config.getString("daily.reset-time", "00:00"), "daily.reset-time"),
                day(config.getString("weekly.reset-day", "MONDAY")),
                time(config.getString("weekly.reset-time", "00:00"), "weekly.reset-time"));

        Map<QuestPeriod, Reward> bonus = new EnumMap<>(QuestPeriod.class);
        for (QuestPeriod period : QuestPeriod.values()) {
            ConfigurationSection section = config.getConfigurationSection("bonus." + period.key());
            bonus.put(period, section == null ? Reward.NONE : readReward(section));
        }

        return new Settings(
                compact,
                config.getString("settings.currency-format", "${amount}"),
                config.getBoolean("settings.auto-claim", true),
                config.getBoolean("settings.progress-actionbar", true),
                config.getStringList("settings.disabled-worlds"),
                config.getBoolean("settings.ignore-creative", true),
                config.getBoolean("settings.broadcast-complete", false),
                Math.max(1, config.getInt("settings.save-interval-minutes", 5)),
                Math.max(0, config.getInt("daily.amount", 3)),
                Math.max(0, config.getInt("weekly.amount", 3)),
                schedule,
                config.getBoolean("anti-abuse.ignore-placed-blocks", true),
                Math.max(1, config.getInt("anti-abuse.placed-block-memory-minutes", 120)),
                config.getBoolean("anti-abuse.count-spawner-mobs", true),
                Math.max(0, config.getInt("anti-abuse.player-kill-cooldown-seconds", 300)),
                config.getBoolean("anti-abuse.walk-on-foot-only", true),
                Map.copyOf(bonus),
                Math.max(1, config.getInt("progress-bar.length", 10)),
                config.getString("progress-bar.symbol", "■"),
                config.getString("progress-bar.done-color", "<green>"),
                config.getString("progress-bar.left-color", "<dark_gray>"),
                readMenu(config),
                readSounds(config),
                Map.copyOf(messages),
                config.getStringList("messages.help"),
                config.getStringList("messages.admin-help")
        );
    }

    /**
     * Reads money, commands and display lines from a rewards-like section.
     */
    public static Reward readReward(ConfigurationSection section) {
        BigDecimal money;
        Object raw = section.get("money");
        try {
            money = raw == null ? BigDecimal.ZERO : new BigDecimal(raw.toString().trim());
        } catch (NumberFormatException ex) {
            money = BigDecimal.ZERO;
        }
        return new Reward(money, section.getStringList("commands"), section.getStringList("display"));
    }

    private MenuSpec readMenu(FileConfiguration config) {
        MenuSpec d = MenuSpec.defaults();
        int rows = Math.max(1, Math.min(6, config.getInt("menu.rows", d.rows())));
        int size = rows * 9;
        List<Integer> daily = slots(config.getIntegerList("menu.daily-slots"), d.dailySlots(), size);
        List<Integer> weekly = slots(config.getIntegerList("menu.weekly-slots"), d.weeklySlots(), size);
        return new MenuSpec(
                text(config, "menu.title", d.title()),
                rows,
                config.getString("menu.filler", d.filler()),
                daily,
                weekly,
                button(config, "menu.daily-header", d.dailyHeader(), size),
                button(config, "menu.weekly-header", d.weeklyHeader(), size),
                button(config, "menu.stats", d.stats(), size),
                button(config, "menu.close", d.close(), size),
                text(config, "menu.quest.name", d.questName()),
                config.isList("menu.quest.lore") ? config.getStringList("menu.quest.lore") : d.questLore(),
                text(config, "menu.quest.status-open", d.statusOpen()),
                text(config, "menu.quest.status-claim", d.statusClaim()),
                text(config, "menu.quest.status-done", d.statusDone()),
                config.getString("menu.quest.completed-material", d.completedMaterial()),
                config.getBoolean("menu.quest.glow-when-done", d.glowDone()),
                text(config, "menu.quest.money-line", d.moneyLine())
        );
    }

    private static MenuSpec.Button button(FileConfiguration config, String path, MenuSpec.Button fallback, int size) {
        if (!config.isConfigurationSection(path)) {
            return fallback;
        }
        int slot = config.getInt(path + ".slot", fallback.slot());
        if (slot >= size) {
            slot = -1;
        }
        return new MenuSpec.Button(
                slot,
                config.getString(path + ".material", fallback.material()),
                text(config, path + ".name", fallback.name()),
                config.isList(path + ".lore") ? config.getStringList(path + ".lore") : fallback.lore());
    }

    private static List<Integer> slots(List<Integer> values, List<Integer> fallback, int size) {
        List<Integer> source = values == null || values.isEmpty() ? fallback : values;
        List<Integer> out = new ArrayList<>();
        for (Integer slot : source) {
            if (slot != null && slot >= 0 && slot < size && !out.contains(slot)) {
                out.add(slot);
            }
        }
        return out;
    }

    private Map<String, SoundSpec> readSounds(FileConfiguration config) {
        Map<String, SoundSpec> sounds = new LinkedHashMap<>();
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return sounds;
        }
        for (String key : section.getKeys(false)) {
            ConfigurationSection child = section.getConfigurationSection(key);
            if (child == null) {
                continue;
            }
            sounds.put(key.toLowerCase(Locale.ROOT), new SoundSpec(
                    child.getBoolean("enabled", false),
                    child.getString("sound", "ui.button.click"),
                    (float) child.getDouble("volume", 1.0),
                    (float) child.getDouble("pitch", 1.0)
            ));
        }
        return Map.copyOf(sounds);
    }

    private ZoneId zone(String raw) {
        if (raw == null || raw.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(raw.trim());
        } catch (DateTimeException ex) {
            plugin.getLogger().warning("Unknown settings.timezone '" + raw + "'. Using the server's time zone.");
            return ZoneId.systemDefault();
        }
    }

    private LocalTime time(String raw, String path) {
        try {
            return LocalTime.parse(raw == null ? "00:00" : raw.trim());
        } catch (DateTimeParseException ex) {
            plugin.getLogger().warning(path + " '" + raw + "' is not a time like 06:30. Using 00:00.");
            return LocalTime.MIDNIGHT;
        }
    }

    private DayOfWeek day(String raw) {
        try {
            return DayOfWeek.valueOf(raw == null ? "MONDAY" : raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            plugin.getLogger().warning("weekly.reset-day '" + raw + "' is not a day like MONDAY. Using MONDAY.");
            return DayOfWeek.MONDAY;
        }
    }

    private static String text(FileConfiguration config, String path, String fallback) {
        String value = config.getString(path);
        return value == null ? fallback : value;
    }
}
