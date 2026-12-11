package me.rexsystems.rexQuests.quest;

import java.util.Locale;

public enum QuestPeriod {
    DAILY,
    WEEKLY;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static QuestPeriod parse(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "daily", "day", "d" -> DAILY;
            case "weekly", "week", "w" -> WEEKLY;
            default -> null;
        };
    }
}
