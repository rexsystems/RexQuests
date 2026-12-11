package me.rexsystems.rexQuests.menu;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.util.SchedulerUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

public final class MenuListener implements Listener {

    private final RexQuests plugin;

    public MenuListener(RexQuests plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof QuestMenu menu)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() == null || event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getRawSlot();
        // Opening or closing a window inside a click event is unsafe, so it waits for the player's next tick.
        if (slot == menu.spec().close().slot()) {
            SchedulerUtils.runForPlayerLater(plugin, player, player::closeInventory, 1L);
            return;
        }
        QuestMenu.Slot quest = menu.questAt(slot);
        if (quest == null) {
            return;
        }
        if (plugin.service().claim(player, quest.period(), quest.questId())) {
            SchedulerUtils.runForPlayerLater(plugin, player, () -> QuestMenu.open(plugin, player), 1L);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof QuestMenu) {
            event.setCancelled(true);
        }
    }
}
