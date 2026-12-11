package me.rexsystems.rexQuests.config;

import java.util.List;

/**
 * The quest menu layout from the {@code menu} section of config.yml.
 */
public record MenuSpec(
        String title,
        int rows,
        String filler,
        List<Integer> dailySlots,
        List<Integer> weeklySlots,
        Button dailyHeader,
        Button weeklyHeader,
        Button stats,
        Button close,
        String questName,
        List<String> questLore,
        String statusOpen,
        String statusClaim,
        String statusDone,
        String completedMaterial,
        boolean glowDone,
        String moneyLine
) {

    public MenuSpec {
        rows = Math.max(1, Math.min(6, rows));
        dailySlots = dailySlots == null ? List.of() : List.copyOf(dailySlots);
        weeklySlots = weeklySlots == null ? List.of() : List.copyOf(weeklySlots);
        questLore = questLore == null ? List.of() : List.copyOf(questLore);
    }

    public int size() {
        return rows * 9;
    }

    public record Button(int slot, String material, String name, List<String> lore) {
        public Button {
            lore = lore == null ? List.of() : List.copyOf(lore);
        }
    }

    public static MenuSpec defaults() {
        return new MenuSpec(
                "<dark_gray>Quests",
                6,
                "BLACK_STAINED_GLASS_PANE",
                List.of(10, 11, 12, 13, 14, 15, 16),
                List.of(28, 29, 30, 31, 32, 33, 34),
                new Button(4, "CLOCK", "<yellow>Daily quests",
                        List.of("<gray>Finished: <white>{completed}/{total}", "<gray>New quests in <white>{reset}")),
                new Button(22, "NETHER_STAR", "<light_purple>Weekly quests",
                        List.of("<gray>Finished: <white>{completed}/{total}", "<gray>New quests in <white>{reset}")),
                new Button(45, "PLAYER_HEAD", "<gold>{player}",
                        List.of("<gray>Daily quests finished: <white>{daily}",
                                "<gray>Weekly quests finished: <white>{weekly}",
                                "<gray>All quests finished: <white>{total}")),
                new Button(49, "BARRIER", "<red>Close", List.of()),
                "{name}",
                List.of("{description}", "", "<gray>Progress: <white>{progress}/{goal} <dark_gray>({percent}%)", "{bar}",
                        "", "<gray>Rewards:", "{rewards}", "", "{status}"),
                "<yellow>In progress",
                "<green>Click to claim your reward",
                "<green>Finished",
                "",
                true,
                "<gold>{money}"
        );
    }
}
