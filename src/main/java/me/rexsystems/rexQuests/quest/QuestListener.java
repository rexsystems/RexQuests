package me.rexsystems.rexQuests.quest;

import me.rexsystems.rexQuests.RexQuests;
import me.rexsystems.rexQuests.config.Settings;
import me.rexsystems.rexQuests.util.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTameEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerShearEntityEvent;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Listens for the actions quests count, and loads and saves player data on join and quit.
 */
public final class QuestListener implements Listener {

    /** Longest step one move event may add, so a lag spike or odd movement doesn't count as a long walk. */
    private static final double MAX_STEP = 10.0D;

    private final RexQuests plugin;
    private final PlacedBlocks placed;
    private final Map<String, Long> recentKills = new ConcurrentHashMap<>();

    public QuestListener(RexQuests plugin, PlacedBlocks placed) {
        this.plugin = plugin;
        this.placed = placed;
    }

    private Settings settings() {
        return plugin.getConfigManager().settings();
    }

    private QuestService service() {
        return plugin.service();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.quests().load(player.getUniqueId(), player.getName(),
                data -> SchedulerUtils.runForPlayer(plugin, player, () -> service().refresh(player, Instant.now())));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        plugin.quests().unload(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        String key = PlacedBlocks.key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
        boolean wasPlaced = placed.consume(key);
        BlockData data = block.getBlockData();
        if (data instanceof Ageable crop) {
            // Crops grow from placed seeds, so only ripe crops count and the placed check is skipped.
            if (crop.getAge() < crop.getMaximumAge()) {
                return;
            }
        } else if (wasPlaced && settings().ignorePlacedBlocks()) {
            return;
        }
        service().progress(event.getPlayer(), QuestType.BREAK_BLOCK, block.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Block block = event.getBlockPlaced();
        if (settings().ignorePlacedBlocks()) {
            placed.mark(PlacedBlocks.key(block.getWorld().getName(), block.getX(), block.getY(), block.getZ()),
                    System.currentTimeMillis());
        }
        service().progress(event.getPlayer(), QuestType.PLACE_BLOCK, block.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer == null || killer.equals(dead)) {
            return;
        }
        if (dead instanceof Player victim) {
            int cooldown = settings().playerKillCooldownSeconds();
            if (cooldown > 0) {
                String pair = killer.getUniqueId() + ":" + victim.getUniqueId();
                long now = System.currentTimeMillis();
                Long last = recentKills.put(pair, now);
                if (last != null && now - last < cooldown * 1000L) {
                    return;
                }
            }
            service().progress(killer, QuestType.KILL_PLAYER, null, 1);
            return;
        }
        if (!settings().countSpawnerMobs() && dead.fromMobSpawner()) {
            return;
        }
        service().progress(killer, QuestType.KILL_MOB, dead.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) {
            return;
        }
        String target = null;
        int amount = 1;
        if (event.getCaught() instanceof Item item) {
            target = item.getItemStack().getType().name();
            amount = Math.max(1, item.getItemStack().getAmount());
        }
        service().progress(event.getPlayer(), QuestType.FISH, target, amount);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        ItemStack result = event.getRecipe().getResult();
        int crafts = 1;
        if (event.isShiftClick()) {
            int fewest = Integer.MAX_VALUE;
            for (ItemStack ingredient : event.getInventory().getMatrix()) {
                if (ingredient != null && !ingredient.getType().isAir()) {
                    fewest = Math.min(fewest, ingredient.getAmount());
                }
            }
            crafts = fewest == Integer.MAX_VALUE ? 1 : fewest;
        }
        service().progress(player, QuestType.CRAFT, result.getType().name(), (long) crafts * Math.max(1, result.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSmelt(FurnaceExtractEvent event) {
        service().progress(event.getPlayer(), QuestType.SMELT, event.getItemType().name(), event.getItemAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEnchant(EnchantItemEvent event) {
        service().progress(event.getEnchanter(), QuestType.ENCHANT, event.getItem().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreed(EntityBreedEvent event) {
        if (event.getBreeder() instanceof Player player) {
            service().progress(player, QuestType.BREED, event.getEntity().getType().name(), 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTame(EntityTameEvent event) {
        if (event.getOwner() instanceof Player player) {
            service().progress(player, QuestType.TAME, event.getEntity().getType().name(), 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShear(PlayerShearEntityEvent event) {
        Entity entity = event.getEntity();
        service().progress(event.getPlayer(), QuestType.SHEAR, entity.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        service().progress(event.getPlayer(), QuestType.CONSUME, event.getItem().getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onExp(PlayerExpChangeEvent event) {
        if (event.getAmount() > 0) {
            service().progress(event.getPlayer(), QuestType.GAIN_XP, null, event.getAmount());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld() != to.getWorld()) {
            return;
        }
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        if (dx == 0 && dz == 0) {
            return;
        }
        Player player = event.getPlayer();
        if (settings().walkOnFootOnly() && (player.isFlying() || player.isGliding() || player.isInsideVehicle())) {
            return;
        }
        double step = Math.sqrt(dx * dx + dz * dz);
        if (step > MAX_STEP) {
            return;
        }
        PlayerQuests data = plugin.quests().get(player.getUniqueId());
        if (data == null) {
            return;
        }
        long blocks = data.addWalk(step);
        if (blocks > 0) {
            service().progress(player, QuestType.WALK, null, blocks);
        }
    }

    /**
     * Forgets old placed blocks and old player kills. Runs every few minutes.
     */
    public void cleanup() {
        long now = System.currentTimeMillis();
        placed.purge(now, settings().placedBlockMemoryMinutes() * 60_000L);
        long cooldown = settings().playerKillCooldownSeconds() * 1000L;
        recentKills.entrySet().removeIf(entry -> now - entry.getValue() >= cooldown);
    }
}
