package me.rexsystems.rexQuests.quest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerQuestsTest {

    private PlayerQuests fresh() {
        PlayerQuests data = new PlayerQuests(UUID.randomUUID(), "Alex");
        data.assign(QuestPeriod.DAILY, "2026-12-11", List.of("miner", "fisher"));
        return data;
    }

    @Test
    void progressStopsAtTheGoalAndCompletesOnce() {
        PlayerQuests data = fresh();
        PlayerQuests.Step first = data.add(QuestPeriod.DAILY, "miner", 7, 10);
        assertEquals(7, first.quest().progress());
        assertFalse(first.completedNow());

        PlayerQuests.Step second = data.add(QuestPeriod.DAILY, "miner", 7, 10);
        assertEquals(10, second.quest().progress());
        assertTrue(second.completedNow());

        assertNull(data.add(QuestPeriod.DAILY, "miner", 1, 10));
        assertEquals(1, data.lifetime(QuestPeriod.DAILY));
        assertEquals(1, data.completed(QuestPeriod.DAILY));
    }

    @Test
    void unknownQuestGetsNoProgress() {
        assertNull(fresh().add(QuestPeriod.DAILY, "nope", 5, 10));
        assertNull(fresh().add(QuestPeriod.WEEKLY, "miner", 5, 10));
    }

    @Test
    void claimOnlyAfterFinishingAndOnlyOnce() {
        PlayerQuests data = fresh();
        assertFalse(data.claim(QuestPeriod.DAILY, "miner"));
        data.complete(QuestPeriod.DAILY, "miner", 10);
        assertTrue(data.claim(QuestPeriod.DAILY, "miner"));
        assertFalse(data.claim(QuestPeriod.DAILY, "miner"));
    }

    @Test
    void bonusNeedsEveryQuestAndIsGivenOnce() {
        PlayerQuests data = fresh();
        data.complete(QuestPeriod.DAILY, "miner", 10);
        data.claim(QuestPeriod.DAILY, "miner");
        assertFalse(data.takeBonus(QuestPeriod.DAILY, true));
        data.complete(QuestPeriod.DAILY, "fisher", 5);
        assertFalse(data.takeBonus(QuestPeriod.DAILY, true));
        data.claim(QuestPeriod.DAILY, "fisher");
        assertTrue(data.takeBonus(QuestPeriod.DAILY, true));
        assertFalse(data.takeBonus(QuestPeriod.DAILY, true));
    }

    @Test
    void newPeriodClearsQuestsButKeepsLifetime() {
        PlayerQuests data = fresh();
        data.complete(QuestPeriod.DAILY, "miner", 10);
        data.assign(QuestPeriod.DAILY, "2026-12-12", List.of("baker"));
        assertEquals(0, data.completed(QuestPeriod.DAILY));
        assertEquals(1, data.size(QuestPeriod.DAILY));
        assertEquals(1, data.lifetimeTotal());
        assertEquals("2026-12-12", data.key(QuestPeriod.DAILY));
    }

    @Test
    void walkingKeepsTheLeftoverFraction() {
        PlayerQuests data = fresh();
        assertEquals(0, data.addWalk(0.6));
        assertEquals(1, data.addWalk(0.6));
        assertEquals(2, data.addWalk(1.9));
        assertEquals(0, data.addWalk(Double.NaN));
    }

    @Test
    void dirtyFlagIsClearedOnTake() {
        PlayerQuests data = fresh();
        assertTrue(data.takeDirty());
        assertFalse(data.takeDirty());
        data.add(QuestPeriod.DAILY, "miner", 1, 10);
        assertTrue(data.dirty());
    }
}
