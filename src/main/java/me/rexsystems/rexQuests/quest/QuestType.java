package me.rexsystems.rexQuests.quest;

import java.util.Locale;

/**
 * What a quest counts. Types with targets compare them against a material or entity type name.
 */
public enum QuestType {
    BREAK_BLOCK(true),
    PLACE_BLOCK(true),
    KILL_MOB(true),
    KILL_PLAYER(false),
    FISH(true),
    CRAFT(true),
    SMELT(true),
    ENCHANT(true),
    BREED(true),
    TAME(true),
    SHEAR(true),
    CONSUME(true),
    WALK(false),
    PLAY_TIME(false),
    GAIN_XP(false);

    private final boolean targeted;

    QuestType(boolean targeted) {
        this.targeted = targeted;
    }

    /**
     * @return true when the quest's {@code targets} list narrows what counts.
     */
    public boolean targeted() {
        return targeted;
    }

    public static QuestType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String key = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return switch (key) {
            case "BREAK", "MINE", "BREAK_BLOCKS", "MINE_BLOCK" -> BREAK_BLOCK;
            case "PLACE", "PLACE_BLOCKS", "BUILD" -> PLACE_BLOCK;
            case "KILL", "KILL_MOBS", "KILL_ENTITY" -> KILL_MOB;
            case "KILL_PLAYERS", "PVP" -> KILL_PLAYER;
            case "FISHING", "CATCH_FISH" -> FISH;
            case "SMELT_ITEM", "COOK" -> SMELT;
            case "ENCHANT_ITEM" -> ENCHANT;
            case "BREED_ANIMAL", "BREED_ANIMALS" -> BREED;
            case "TAME_ANIMAL" -> TAME;
            case "SHEAR_SHEEP" -> SHEAR;
            case "EAT", "DRINK" -> CONSUME;
            case "DISTANCE", "TRAVEL", "MOVE" -> WALK;
            case "PLAYTIME", "PLAY", "ONLINE_TIME" -> PLAY_TIME;
            case "XP", "EXPERIENCE", "GAIN_EXPERIENCE" -> GAIN_XP;
            default -> {
                try {
                    yield QuestType.valueOf(key);
                } catch (IllegalArgumentException ex) {
                    yield null;
                }
            }
        };
    }
}
