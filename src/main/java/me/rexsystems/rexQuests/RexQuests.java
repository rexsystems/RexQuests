package me.rexsystems.rexQuests;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.rexsystems.rexQuests.command.QuestCommand;
import me.rexsystems.rexQuests.config.ConfigManager;
import me.rexsystems.rexQuests.economy.VaultHook;
import me.rexsystems.rexQuests.menu.MenuListener;
import me.rexsystems.rexQuests.papi.RexQuestsPlaceholders;
import me.rexsystems.rexQuests.quest.PlacedBlocks;
import me.rexsystems.rexQuests.quest.QuestListener;
import me.rexsystems.rexQuests.quest.QuestManager;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.QuestService;
import me.rexsystems.rexQuests.quest.QuestStore;
import me.rexsystems.rexQuests.quest.QuestType;
import me.rexsystems.rexQuests.util.SchedulerUtils;
import org.bstats.bukkit.Metrics;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class RexQuests extends JavaPlugin {

    private static final int BSTATS_PLUGIN_ID = 36009;
    private static final long MINUTE_TICKS = 20L * 60L;
    private static final long CLEANUP_TICKS = MINUTE_TICKS * 5L;

    private ConfigManager configManager;
    private QuestManager quests;
    private QuestService service;
    private QuestListener listener;
    private final List<ScheduledTask> tasks = new ArrayList<>();

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.configManager.load();

        this.quests = new QuestManager(this, new QuestStore(new File(getDataFolder(), "playerdata"), getLogger()));
        this.service = new QuestService(this, quests);
        this.listener = new QuestListener(this, new PlacedBlocks());

        getServer().getPluginManager().registerEvents(listener, this);
        getServer().getPluginManager().registerEvents(new MenuListener(this), this);

        QuestCommand command = new QuestCommand(this);
        PluginCommand pluginCommand = getCommand("rexquests");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new RexQuestsPlaceholders(this).register();
        }

        // Players already online after a reload need their data too.
        for (Player player : getServer().getOnlinePlayers()) {
            quests.load(player.getUniqueId(), player.getName(),
                    data -> SchedulerUtils.runForPlayer(this, player, () -> service.refresh(player, Instant.now())));
        }

        startTasks();
        new Metrics(this, BSTATS_PLUGIN_ID);

        // Vault economies often register late, so check once the server has finished starting.
        SchedulerUtils.runSyncLater(this, () -> {
            if (!VaultHook.available()) {
                getLogger().info("No Vault economy found. Quest money rewards are skipped; command rewards still work.");
            }
        }, 20L);

        getLogger().info("RexQuests enabled with " + configManager.quests().count(QuestPeriod.DAILY) + " daily and "
                + configManager.quests().count(QuestPeriod.WEEKLY) + " weekly quests.");
    }

    private void startTasks() {
        // Play time and resets are checked once a minute, on each player's own thread.
        tasks.add(SchedulerUtils.runSyncRepeating(this, () -> {
            Instant now = Instant.now();
            for (Player player : getServer().getOnlinePlayers()) {
                SchedulerUtils.runForPlayer(this, player, () -> {
                    service.refresh(player, now);
                    service.progress(player, QuestType.PLAY_TIME, null, 1);
                });
            }
        }, MINUTE_TICKS, MINUTE_TICKS));

        long saveTicks = MINUTE_TICKS * configManager.settings().saveIntervalMinutes();
        tasks.add(SchedulerUtils.runSyncRepeating(this, () -> quests.saveChanged(), saveTicks, saveTicks));
        tasks.add(SchedulerUtils.runSyncRepeating(this, () -> listener.cleanup(), CLEANUP_TICKS, CLEANUP_TICKS));
    }

    @Override
    public void onDisable() {
        for (ScheduledTask task : tasks) {
            if (task != null) {
                task.cancel();
            }
        }
        tasks.clear();
        if (quests != null) {
            quests.shutdown();
        }
        getLogger().info("RexQuests disabled.");
    }

    public void reloadPlugin() {
        configManager.reload();
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public QuestManager quests() {
        return quests;
    }

    public QuestService service() {
        return service;
    }
}
