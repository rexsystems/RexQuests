package me.rexsystems.rexQuests.quest;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestPoolTest {

    private static QuestDefinition quest(String id, int weight) {
        return new QuestDefinition(id, QuestPeriod.DAILY, QuestType.BREAK_BLOCK, Set.of(), 10, weight,
                id, List.of(), "STONE", "", List.of(), Reward.NONE);
    }

    @Test
    void picksDifferentQuests() {
        List<QuestDefinition> pool = List.of(quest("a", 1), quest("b", 1), quest("c", 1), quest("d", 1));
        for (int seed = 0; seed < 50; seed++) {
            List<QuestDefinition> picked = QuestPool.pick(pool, 3, new Random(seed));
            assertEquals(3, picked.size());
            Set<String> ids = new HashSet<>();
            for (QuestDefinition q : picked) {
                ids.add(q.id());
            }
            assertEquals(3, ids.size());
        }
    }

    @Test
    void neverPicksZeroWeight() {
        List<QuestDefinition> pool = List.of(quest("a", 5), quest("never", 0), quest("b", 5));
        for (int seed = 0; seed < 50; seed++) {
            for (QuestDefinition q : QuestPool.pick(pool, 3, new Random(seed))) {
                assertFalse(q.id().equals("never"));
            }
        }
    }

    @Test
    void returnsFewerWhenPoolIsSmall() {
        assertEquals(2, QuestPool.pick(List.of(quest("a", 1), quest("b", 1)), 5, new Random(1)).size());
        assertTrue(QuestPool.pick(List.of(), 3, new Random(1)).isEmpty());
    }

    @Test
    void heavierQuestsComeUpMoreOften() {
        List<QuestDefinition> pool = List.of(quest("heavy", 90), quest("light", 10));
        Random random = new Random(42);
        int heavy = 0;
        for (int i = 0; i < 2000; i++) {
            if (QuestPool.pick(pool, 1, random).get(0).id().equals("heavy")) {
                heavy++;
            }
        }
        assertTrue(heavy > 1600 && heavy < 1950, "heavy picked " + heavy + " times");
    }
}
