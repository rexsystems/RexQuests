package me.rexsystems.rexQuests.menu;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.MenuSpec;
import me.rexsystems.rexQuests.config.Settings;
import me.rexsystems.rexQuests.quest.ActiveQuest;
import me.rexsystems.rexQuests.quest.PlayerQuests;
import me.rexsystems.rexQuests.quest.QuestDefinition;
import me.rexsystems.rexQuests.quest.QuestPeriod;
import me.rexsystems.rexQuests.quest.QuestService;
import me.rexsystems.rexQuests.util.MessageService;
import me.rexsystems.rexQuests.util.TimeFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The quest menu. The holder remembers which quest sits in which slot.
 */
public final class QuestMenu implements InventoryHolder {

    public record Slot(QuestPeriod period, String questId) {
    }

    private final RexQuests plugin;
    private final MenuSpec spec;
    private final Map<Integer, Slot> quests = new HashMap<>();
    private final Inventory inventory;

    private QuestMenu(RexQuests plugin, Player player, PlayerQuests data) {
        this.plugin = plugin;
        Settings settings = plugin.getConfigManager().settings();
        this.spec = settings.menu();
        this.inventory = Bukkit.createInventory(this, spec.size(),
                MessageService.parse(spec.title(), Map.of("player", player.getName())));

        ItemStack filler = item(spec.filler(), " ", List.of(), Map.of());
        if (filler != null) {
            for (int slot = 0; slot < spec.size(); slot++) {
                inventory.setItem(slot, filler);
            }
        }

        Instant now = Instant.now();
        placeHeader(spec.dailyHeader(), QuestPeriod.DAILY, data, settings, now);
        placeHeader(spec.weeklyHeader(), QuestPeriod.WEEKLY, data, settings, now);
        placeQuests(QuestPeriod.DAILY, spec.dailySlots(), player, data, settings);
        placeQuests(QuestPeriod.WEEKLY, spec.weeklySlots(), player, data, settings);

        MenuSpec.Button stats = spec.stats();
        if (stats.slot() >= 0) {
            Map<String, String> values = Map.of(
                    "player", player.getName(),
                    "daily", String.valueOf(data.lifetime(QuestPeriod.DAILY)),
                    "weekly", String.valueOf(data.lifetime(QuestPeriod.WEEKLY)),
                    "total", String.valueOf(data.lifetimeTotal()));
            ItemStack head = item(stats.material(), stats.name(), stats.lore(), values);
            if (head != null && head.getItemMeta() instanceof SkullMeta skull) {
                skull.setOwningPlayer(player);
                head.setItemMeta(skull);
            }
            inventory.setItem(stats.slot(), head);
        }
        MenuSpec.Button close = spec.close();
        if (close.slot() >= 0) {
            inventory.setItem(close.slot(), item(close.material(), close.name(), close.lore(), Map.of()));
        }
    }

    public static void open(RexQuests plugin, Player player) {
        PlayerQuests data = plugin.quests().get(player.getUniqueId());
        if (data == null) {
            MessageService.send(player, plugin.getConfigManager().settings().prefixed("loading"));
            return;
        }
        player.openInventory(new QuestMenu(plugin, player, data).getInventory());
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    public MenuSpec spec() {
        return spec;
    }

    public Slot questAt(int slot) {
        return quests.get(slot);
    }

    private void placeHeader(MenuSpec.Button button, QuestPeriod period, PlayerQuests data, Settings settings, Instant now) {
        if (button.slot() < 0) {
            return;
        }
        Duration left = Duration.between(now, settings.schedule().nextReset(period, now).toInstant());
        Map<String, String> values = Map.of(
                "completed", String.valueOf(data.completed(period)),
                "total", String.valueOf(data.size(period)),
                "reset", TimeFormat.format(left),
                "period", settings.periodName(period));
        inventory.setItem(button.slot(), item(button.material(), button.name(), button.lore(), values));
    }

    private void placeQuests(QuestPeriod period, List<Integer> slots, Player player, PlayerQuests data, Settings settings) {
        List<ActiveQuest> active = new ArrayList<>();
        for (ActiveQuest quest : data.quests(period)) {
            if (plugin.getConfigManager().quests().get(period, quest.id()) != null) {
                active.add(quest);
            }
        }
        int shown = Math.min(active.size(), slots.size());
        // Centre the quests in their row when there are fewer quests than slots.
        int offset = (slots.size() - shown) / 2;
        for (int i = 0; i < shown; i++) {
            ActiveQuest quest = active.get(i);
            QuestDefinition def = plugin.getConfigManager().quests().get(period, quest.id());
            int slot = slots.get(offset + i);
            inventory.setItem(slot, questItem(player, def, quest, settings));
            quests.put(slot, new Slot(period, quest.id()));
        }
    }

    private ItemStack questItem(Player player, QuestDefinition def, ActiveQuest quest, Settings settings) {
        Map<String, String> values = plugin.service().values(player, def, quest);
        String status;
        if (!quest.completed()) {
            status = spec.statusOpen();
        } else if (!quest.claimed()) {
            status = spec.statusClaim();
        } else {
            status = spec.statusDone();
        }
        Map<String, String> raw = Map.of(
                "name", def.name(),
                "bar", settings.bar(quest.progress(), def.amount()),
                "status", status);

        List<String> lore = new ArrayList<>();
        for (String line : spec.questLore()) {
            String trimmed = line.trim();
            if (trimmed.equals("{description}")) {
                lore.addAll(def.description());
            } else if (trimmed.equals("{rewards}")) {
                lore.addAll(rewardLines(def, settings));
            } else {
                lore.add(QuestService.fill(line, raw));
            }
        }
        String material = quest.completed() && spec.completedMaterial() != null && !spec.completedMaterial().isBlank()
                ? spec.completedMaterial() : def.icon();
        ItemStack item = item(material, QuestService.fill(spec.questName(), raw), lore, values);
        if (item == null) {
            item = new ItemStack(Material.PAPER);
        }
        if (quest.completed() && spec.glowDone()) {
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setEnchantmentGlintOverride(true);
                item.setItemMeta(meta);
            }
        }
        return item;
    }

    private List<String> rewardLines(QuestDefinition def, Settings settings) {
        if (!def.reward().display().isEmpty()) {
            return def.reward().display();
        }
        if (def.reward().money().signum() > 0) {
            return List.of(spec.moneyLine().replace("{money}", settings.money(def.reward().money())));
        }
        return List.of();
    }

    private static ItemStack item(String materialName, String name, List<String> lore, Map<String, String> values) {
        Material material = materialName == null || materialName.isBlank() ? null : Material.matchMaterial(materialName);
        if (material == null || !material.isItem() || material.isAir()) {
            return null;
        }
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plain(MessageService.parse(name, values)));
            List<Component> lines = new ArrayList<>();
            for (String line : lore) {
                lines.add(plain(MessageService.parse(line, values)));
            }
            meta.lore(lines);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
            item.setItemMeta(meta);
        }
        return item;
    }

    private static Component plain(Component component) {
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
