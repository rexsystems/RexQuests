package me.rexsystems.rexQuests.quest;

import java.math.BigDecimal;
import java.util.List;

/**
 * What a player gets for a quest. {@code display} is only shown in the menu and messages.
 */
public record Reward(BigDecimal money, List<String> commands, List<String> display) {

    public static final Reward NONE = new Reward(BigDecimal.ZERO, List.of(), List.of());

    public Reward {
        money = money == null || money.signum() < 0 ? BigDecimal.ZERO : money;
        commands = commands == null ? List.of() : List.copyOf(commands);
        display = display == null ? List.of() : List.copyOf(display);
    }

    public boolean empty() {
        return money.signum() == 0 && commands.isEmpty();
    }
}
