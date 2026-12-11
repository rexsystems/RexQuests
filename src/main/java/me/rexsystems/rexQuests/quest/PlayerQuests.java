package me.rexsystems.rexQuests.quest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.UUID;

/**
 * One player's quests and lifetime counts. Every method locks this object, because progress can arrive from
 * several region threads at once on Folia.
 */
public final class PlayerQuests {

    private final UUID id;
    private volatile String name;
    private final EnumMap<QuestPeriod, String> keys = new EnumMap<>(QuestPeriod.class);
    private final EnumMap<QuestPeriod, List<ActiveQuest>> quests = new EnumMap<>(QuestPeriod.class);
    private final EnumMap<QuestPeriod, Boolean> bonus = new EnumMap<>(QuestPeriod.class);
    private final EnumMap<QuestPeriod, Integer> lifetime = new EnumMap<>(QuestPeriod.class);
    private double walked;
    private boolean dirty;

    public PlayerQuests(UUID id, String name) {
        this.id = id;
        this.name = name == null ? "?" : name;
        for (QuestPeriod period : QuestPeriod.values()) {
            keys.put(period, "");
            quests.put(period, new ArrayList<>());
            bonus.put(period, false);
            lifetime.put(period, 0);
        }
    }

    /**
     * Result of adding progress to one quest.
     *
     * @param completedNow true only on the update that finished the quest
     */
    public record Step(ActiveQuest quest, boolean completedNow) {
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public void name(String value) {
        if (value != null && !value.equals(name)) {
            this.name = value;
            markDirty();
        }
    }

    public synchronized String key(QuestPeriod period) {
        return keys.get(period);
    }

    public synchronized void assign(QuestPeriod period, String key, List<String> ids) {
        List<ActiveQuest> list = new ArrayList<>();
        for (String questId : ids) {
            list.add(new ActiveQuest(questId, 0L, false, false));
        }
        keys.put(period, key == null ? "" : key);
        quests.put(period, list);
        bonus.put(period, false);
        dirty = true;
    }

    /**
     * Loads stored state without marking the player as changed.
     */
    public synchronized void restore(QuestPeriod period, String key, List<ActiveQuest> list, boolean bonusGiven, int completedEver) {
        keys.put(period, key == null ? "" : key);
        quests.put(period, new ArrayList<>(list));
        bonus.put(period, bonusGiven);
        lifetime.put(period, Math.max(0, completedEver));
    }

    public synchronized List<ActiveQuest> quests(QuestPeriod period) {
        return List.copyOf(quests.get(period));
    }

    public synchronized ActiveQuest get(QuestPeriod period, String questId) {
        for (ActiveQuest quest : quests.get(period)) {
            if (quest.id().equalsIgnoreCase(questId)) {
                return quest;
            }
        }
        return null;
    }

    /**
     * Adds progress to an open quest. The value never goes past {@code goal}.
     *
     * @return null when the player doesn't have that quest open
     */
    public synchronized Step add(QuestPeriod period, String questId, long amount, long goal) {
        if (amount <= 0) {
            return null;
        }
        List<ActiveQuest> list = quests.get(period);
        for (int i = 0; i < list.size(); i++) {
            ActiveQuest quest = list.get(i);
            if (!quest.id().equalsIgnoreCase(questId) || quest.completed()) {
                continue;
            }
            long value = Math.min(goal, quest.progress() + amount);
            ActiveQuest updated = value >= goal ? quest.complete(goal) : quest.withProgress(value);
            list.set(i, updated);
            dirty = true;
            if (updated.completed()) {
                lifetime.merge(period, 1, Integer::sum);
            }
            return new Step(updated, updated.completed());
        }
        return null;
    }

    public synchronized Step complete(QuestPeriod period, String questId, long goal) {
        ActiveQuest quest = get(period, questId);
        if (quest == null || quest.completed()) {
            return null;
        }
        return add(period, questId, Math.max(1L, goal - quest.progress()), goal);
    }

    /**
     * Marks a finished quest as paid out.
     *
     * @return false when the quest is not finished or was already claimed
     */
    public synchronized boolean claim(QuestPeriod period, String questId) {
        List<ActiveQuest> list = quests.get(period);
        for (int i = 0; i < list.size(); i++) {
            ActiveQuest quest = list.get(i);
            if (quest.id().equalsIgnoreCase(questId) && quest.completed() && !quest.claimed()) {
                list.set(i, quest.claim());
                dirty = true;
                return true;
            }
        }
        return false;
    }

    /**
     * Hands out the bonus for finishing every quest of a period, once.
     *
     * @param needClaimed also require every quest to be claimed
     */
    public synchronized boolean takeBonus(QuestPeriod period, boolean needClaimed) {
        List<ActiveQuest> list = quests.get(period);
        if (list.isEmpty() || bonus.get(period)) {
            return false;
        }
        for (ActiveQuest quest : list) {
            if (!quest.completed() || needClaimed && !quest.claimed()) {
                return false;
            }
        }
        bonus.put(period, true);
        dirty = true;
        return true;
    }

    public synchronized boolean bonusGiven(QuestPeriod period) {
        return bonus.get(period);
    }

    public synchronized int completed(QuestPeriod period) {
        int count = 0;
        for (ActiveQuest quest : quests.get(period)) {
            if (quest.completed()) {
                count++;
            }
        }
        return count;
    }

    public synchronized int size(QuestPeriod period) {
        return quests.get(period).size();
    }

    public synchronized int lifetime(QuestPeriod period) {
        return lifetime.get(period);
    }

    public synchronized int lifetimeTotal() {
        int total = 0;
        for (int value : lifetime.values()) {
            total += value;
        }
        return total;
    }

    /**
     * Collects walked distance and hands back whole blocks, keeping the leftover fraction.
     */
    public synchronized long addWalk(double distance) {
        if (distance <= 0 || Double.isNaN(distance) || Double.isInfinite(distance)) {
            return 0L;
        }
        walked += distance;
        long whole = (long) walked;
        walked -= whole;
        return whole;
    }

    public synchronized void markDirty() {
        dirty = true;
    }

    public synchronized boolean dirty() {
        return dirty;
    }

    /**
     * @return true when there were unsaved changes, and clears the flag
     */
    public synchronized boolean takeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }
}
