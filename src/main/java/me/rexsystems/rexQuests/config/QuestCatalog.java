package me.rexsystems.rexQuests.config;

import me.rexsystems.rexQuests.quest.QuestDefinition;
import me.rexsystems.rexQuests.quest.QuestPeriod;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every quest from quests.yml, by period and id.
 */
public final class QuestCatalog {

    private final Map<QuestPeriod, Map<String, QuestDefinition>> quests;

    public QuestCatalog(Map<QuestPeriod, Map<String, QuestDefinition>> quests) {
        EnumMap<QuestPeriod, Map<String, QuestDefinition>> copy = new EnumMap<>(QuestPeriod.class);
        for (QuestPeriod period : QuestPeriod.values()) {
            Map<String, QuestDefinition> source = quests.get(period);
            copy.put(period, source == null ? Map.of() : java.util.Collections.unmodifiableMap(new LinkedHashMap<>(source)));
        }
        this.quests = copy;
    }

    public static QuestCatalog empty() {
        return new QuestCatalog(Map.of());
    }

    public Collection<QuestDefinition> all(QuestPeriod period) {
        return quests.get(period).values();
    }

    public QuestDefinition get(QuestPeriod period, String id) {
        return id == null ? null : quests.get(period).get(id.toLowerCase(Locale.ROOT));
    }

    public int count(QuestPeriod period) {
        return quests.get(period).size();
    }

    public List<String> ids(QuestPeriod period) {
        return List.copyOf(quests.get(period).keySet());
    }
}
