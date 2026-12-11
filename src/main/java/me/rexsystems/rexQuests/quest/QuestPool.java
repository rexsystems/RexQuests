package me.rexsystems.rexQuests.quest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/**
 * Weighted random picks without repeats.
 */
public final class QuestPool {

    private QuestPool() {
    }

    /**
     * Picks up to {@code count} different quests. A quest with weight 10 is picked twice as often as one with
     * weight 5. Quests with weight 0 or less are never picked.
     */
    public static List<QuestDefinition> pick(Collection<QuestDefinition> candidates, int count, Random random) {
        List<QuestDefinition> left = new ArrayList<>();
        for (QuestDefinition quest : candidates) {
            if (quest != null && quest.weight() > 0) {
                left.add(quest);
            }
        }
        List<QuestDefinition> picked = new ArrayList<>();
        while (picked.size() < count && !left.isEmpty()) {
            long total = 0;
            for (QuestDefinition quest : left) {
                total += quest.weight();
            }
            long roll = (long) (random.nextDouble() * total);
            int index = 0;
            long running = 0;
            for (int i = 0; i < left.size(); i++) {
                running += left.get(i).weight();
                if (roll < running) {
                    index = i;
                    break;
                }
            }
            picked.add(left.remove(index));
        }
        return picked;
    }
}
