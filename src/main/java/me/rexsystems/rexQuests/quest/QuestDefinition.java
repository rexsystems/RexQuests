package me.rexsystems.rexQuests.quest;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * One quest from quests.yml.
 *
 * @param targets upper-case material or entity names. Empty means anything counts. A {@code *} matches any text,
 *                so {@code *_LOG} matches every log.
 * @param worlds  worlds where progress counts. Empty means every world.
 */
public record QuestDefinition(
        String id,
        QuestPeriod period,
        QuestType type,
        Set<String> targets,
        long amount,
        int weight,
        String name,
        List<String> description,
        String icon,
        String permission,
        List<String> worlds,
        Reward reward
) {

    private static final ConcurrentHashMap<String, Pattern> GLOBS = new ConcurrentHashMap<>();

    public QuestDefinition {
        targets = targets == null ? Set.of() : Set.copyOf(targets);
        amount = Math.max(1L, amount);
        description = description == null ? List.of() : List.copyOf(description);
        worlds = worlds == null ? List.of() : List.copyOf(worlds);
        reward = reward == null ? Reward.NONE : reward;
        permission = permission == null ? "" : permission.trim();
    }

    public boolean matches(String target) {
        if (!type.targeted() || targets.isEmpty()) {
            return true;
        }
        if (target == null) {
            return false;
        }
        String value = target.toUpperCase(Locale.ROOT);
        for (String pattern : targets) {
            if (glob(pattern, value)) {
                return true;
            }
        }
        return false;
    }

    public boolean allowedIn(String world) {
        if (worlds.isEmpty()) {
            return true;
        }
        if (world == null) {
            return false;
        }
        for (String name : worlds) {
            if (name != null && name.equalsIgnoreCase(world)) {
                return true;
            }
        }
        return false;
    }

    static boolean glob(String pattern, String value) {
        if (pattern == null || pattern.isEmpty()) {
            return false;
        }
        if (pattern.indexOf('*') < 0) {
            return pattern.equals(value);
        }
        return GLOBS.computeIfAbsent(pattern, QuestDefinition::compile).matcher(value).matches();
    }

    private static Pattern compile(String pattern) {
        StringBuilder regex = new StringBuilder();
        for (String part : pattern.split("\\*", -1)) {
            if (!regex.isEmpty()) {
                regex.append(".*");
            }
            regex.append(Pattern.quote(part));
        }
        return Pattern.compile(regex.toString());
    }
}
