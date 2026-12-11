package me.rexsystems.rexQuests.quest;

/**
 * A quest a player has this period, and how far they got.
 */
public record ActiveQuest(String id, long progress, boolean completed, boolean claimed) {

    public ActiveQuest withProgress(long value) {
        return new ActiveQuest(id, value, completed, claimed);
    }

    public ActiveQuest complete(long goal) {
        return new ActiveQuest(id, Math.max(progress, goal), true, claimed);
    }

    public ActiveQuest claim() {
        return new ActiveQuest(id, progress, completed, true);
    }
}
