package me.rexsystems.rexQuests.quest;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestDefinitionTest {

    private static QuestDefinition quest(QuestType type, Set<String> targets, List<String> worlds) {
        return new QuestDefinition("q", QuestPeriod.DAILY, type, targets, 5, 1, "Q", List.of(), "STONE", null, worlds, null);
    }

    @Test
    void emptyTargetsMatchAnything() {
        assertTrue(quest(QuestType.KILL_MOB, Set.of(), List.of()).matches("ZOMBIE"));
    }

    @Test
    void exactAndWildcardTargets() {
        QuestDefinition logs = quest(QuestType.BREAK_BLOCK, Set.of("*_LOG", "STONE"), List.of());
        assertTrue(logs.matches("OAK_LOG"));
        assertTrue(logs.matches("stripped_birch_log"));
        assertTrue(logs.matches("STONE"));
        assertFalse(logs.matches("OAK_PLANKS"));
        assertFalse(logs.matches("STONE_BRICKS"));
        assertFalse(logs.matches(null));

        QuestDefinition middle = quest(QuestType.BREAK_BLOCK, Set.of("DEEPSLATE_*_ORE"), List.of());
        assertTrue(middle.matches("DEEPSLATE_DIAMOND_ORE"));
        assertFalse(middle.matches("DIAMOND_ORE"));
    }

    @Test
    void untargetedTypesIgnoreTargets() {
        assertTrue(quest(QuestType.WALK, Set.of("STONE"), List.of()).matches(null));
    }

    @Test
    void worldFilter() {
        QuestDefinition q = quest(QuestType.FISH, Set.of(), List.of("world"));
        assertTrue(q.allowedIn("WORLD"));
        assertFalse(q.allowedIn("world_nether"));
        assertTrue(quest(QuestType.FISH, Set.of(), List.of()).allowedIn("anything"));
    }

    @Test
    void typeAliases() {
        assertEquals(QuestType.BREAK_BLOCK, QuestType.parse("mine"));
        assertEquals(QuestType.PLAY_TIME, QuestType.parse("playtime"));
        assertEquals(QuestType.KILL_MOB, QuestType.parse("kill-mob"));
        assertEquals(QuestType.GAIN_XP, QuestType.parse("xp"));
        assertNull(QuestType.parse("dance"));
        assertEquals(QuestPeriod.WEEKLY, QuestPeriod.parse("Week"));
    }

    @Test
    void amountIsAtLeastOne() {
        QuestDefinition q = new QuestDefinition("q", QuestPeriod.DAILY, QuestType.FISH, null, 0, 1, "Q", null, "STONE", null, null, null);
        assertEquals(1, q.amount());
        assertTrue(q.reward().empty());
    }
}
