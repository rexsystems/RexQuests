package me.rexsystems.rexQuests.config;

import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.ResetSchedule;
import me.rexsystems.rexQuests.quest.Reward;
import me.rexsystems.rexQuests.util.Money;
import me.rexsystems.rexQuests.util.ProgressBar;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One immutable read of config.yml. A reload swaps in a new instance.
 */
public record Settings(
        boolean compactNumbers,
        String currencyFormat,
        boolean autoClaim,
        boolean progressActionbar,
        List<String> disabledWorlds,
        boolean ignoreCreative,
        boolean broadcastComplete,
        int saveIntervalMinutes,
        int dailyAmount,
        int weeklyAmount,
        ResetSchedule schedule,
        boolean ignorePlacedBlocks,
        int placedBlockMemoryMinutes,
        boolean countSpawnerMobs,
        int playerKillCooldownSeconds,
        boolean walkOnFootOnly,
        Map<QuestPeriod, Reward> bonus,
        int barLength,
        String barSymbol,
        String barDone,
        String barLeft,
        MenuSpec menu,
        Map<String, SoundSpec> sounds,
        Map<String, String> messages,
        List<String> help,
        List<String> adminHelp
) {

    public int amount(QuestPeriod period) {
        return period == QuestPeriod.DAILY ? dailyAmount : weeklyAmount;
    }

    public Reward bonus(QuestPeriod period) {
        return bonus.getOrDefault(period, Reward.NONE);
    }

    public String money(BigDecimal amount) {
        String number = Money.format(amount, compactNumbers);
        String format = currencyFormat == null || currencyFormat.isBlank() ? "{amount}" : currencyFormat;
        return format.replace("{amount}", number);
    }

    public String bar(long progress, long goal) {
        return ProgressBar.render(progress, goal, barLength, barSymbol, barDone, barLeft);
    }

    public boolean worldDisabled(String world) {
        if (world == null) {
            return false;
        }
        for (String name : disabledWorlds) {
            if (name != null && name.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    public SoundSpec sound(String key) {
        return sounds.get(key.toLowerCase(Locale.ROOT));
    }

    public String message(String path) {
        return messages.getOrDefault(path, "");
    }

    public String prefix() {
        return message("prefix");
    }

    public String prefixed(String path) {
        return message(path).replace("<prefix>", prefix()).replace("{prefix}", prefix());
    }

    public String periodName(QuestPeriod period) {
        String name = message("period-" + period.key());
        return name.isBlank() ? period.key() : name;
    }
}
