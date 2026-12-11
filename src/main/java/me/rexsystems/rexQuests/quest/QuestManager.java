package me.rexsystems.rexQuests.quest;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.QuestCatalog;
import me.rexsystems.rexQuests.config.Settings;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Keeps the quests of online players in memory and hands out new quests when a period starts.
 * File reads and writes run one at a time on a single thread, so a save always lands before the next load.
 */
public final class QuestManager {

    private final RexQuests plugin;
    private final QuestStore store;
    private final Map<UUID, PlayerQuests> players = new ConcurrentHashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "RexQuests-IO");
        thread.setDaemon(true);
        return thread;
    });

    public QuestManager(RexQuests plugin, QuestStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private QuestCatalog catalog() {
        return plugin.getConfigManager().quests();
    }

    public PlayerQuests get(UUID id) {
        return id == null ? null : players.get(id);
    }

    public Collection<PlayerQuests> loaded() {
        return players.values();
    }

    /**
     * Loads the player's file off the main thread, then calls {@code done} with the data.
     */
    public void load(UUID id, String name, Consumer<PlayerQuests> done) {
        io.execute(() -> {
            PlayerQuests data = store.load(id, name);
            data.name(name);
            players.put(id, data);
            if (done != null) {
                done.accept(data);
            }
        });
    }

    public void unload(UUID id) {
        PlayerQuests data = players.remove(id);
        if (data != null) {
            String text = QuestStore.snapshot(data);
            data.takeDirty();
            io.execute(() -> store.write(id, text));
        }
    }

    public void saveChanged() {
        for (PlayerQuests data : players.values()) {
            if (data.takeDirty()) {
                String text = QuestStore.snapshot(data);
                UUID id = data.id();
                io.execute(() -> store.write(id, text));
            }
        }
    }

    /**
     * Waits for queued writes, then saves everyone left in memory on the calling thread.
     */
    public void shutdown() {
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Quest saves took too long; writing the rest now.");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        for (PlayerQuests data : players.values()) {
            store.write(data.id(), QuestStore.snapshot(data));
        }
        players.clear();
    }

    /**
     * Gives new quests for every period that has started since the player's quests were picked.
     *
     * @return the periods that got new quests
     */
    public List<QuestPeriod> refresh(Player player, PlayerQuests data, Instant now) {
        List<QuestPeriod> changed = new ArrayList<>();
        for (QuestPeriod period : QuestPeriod.values()) {
            String key = settings().schedule().periodKey(period, now);
            if (!key.equals(data.key(period))) {
                data.assign(period, key, pick(player, period));
                changed.add(period);
            }
        }
        return changed;
    }

    /**
     * Throws away the player's current quests of that period and picks new ones.
     */
    public void reroll(Player player, PlayerQuests data, QuestPeriod period, Instant now) {
        data.assign(period, settings().schedule().periodKey(period, now), pick(player, period));
    }

    private List<String> pick(Player player, QuestPeriod period) {
        List<QuestDefinition> allowed = new ArrayList<>();
        for (QuestDefinition quest : catalog().all(period)) {
            if (quest.permission().isEmpty() || player == null || player.hasPermission(quest.permission())) {
                allowed.add(quest);
            }
        }
        List<String> ids = new ArrayList<>();
        for (QuestDefinition quest : QuestPool.pick(allowed, settings().amount(period), ThreadLocalRandom.current())) {
            ids.add(quest.id());
        }
        return ids;
    }
}
