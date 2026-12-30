package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;

public final class MissionListener implements Listener {

    private final CynthiStuff plugin;
    private final MissionService missions;
    private final PlacedBlockTracker tracker;

    public MissionListener(CynthiStuff plugin, MissionService missions, PlacedBlockTracker tracker) {
        this.plugin = plugin;
        this.missions = missions;
        this.tracker = tracker;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        boolean placed = tracker.consume(block);
        if (block.getBlockData() instanceof Ageable crop) {
            if (crop.getAge() < crop.getMaximumAge()) {
                return;
            }
        } else if (placed) {
            return;
        }
        missions.add(event.getPlayer(), MissionType.ROMPER, block.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();
        if (killer == null || entity instanceof Player) {
            return;
        }
        SpawnReason reason = entity.getEntitySpawnReason();
        boolean fromSpawner = reason == SpawnReason.SPAWNER || reason == SpawnReason.TRIAL_SPAWNER
                || reason == SpawnReason.SPAWNER_EGG;
        if (fromSpawner && !plugin.getConfig().getBoolean("misiones.contar-mobs-de-generador", false)) {
            return;
        }
        missions.add(killer, MissionType.MATAR, entity.getType().name(), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH) {
            missions.add(event.getPlayer(), MissionType.PESCAR, null, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || !missions.canProgress(player)) {
            return;
        }
        ItemStack result = event.getCurrentItem();
        if (result == null || result.getType().isAir()) {
            return;
        }
        Material type = result.getType();
        ItemStack sample = result.clone();
        int amount = result.getAmount();
        ClickType click = event.getClick();

        if (click.isShiftClick()) {
            // Fabricacion multiple: se cuenta lo que realmente llega al inventario.
            int before = count(player, sample);
            plugin.getServer().getScheduler().runTask(plugin, () ->
                    missions.add(player, MissionType.FABRICAR, type.name(), count(player, sample) - before));
            return;
        }

        ItemStack cursor = event.getCursor();
        boolean cursorEmpty = cursor.getType().isAir();
        boolean crafted = switch (click) {
            case LEFT, RIGHT -> cursorEmpty || (cursor.isSimilar(sample)
                    && cursor.getAmount() + amount <= cursor.getMaxStackSize());
            case NUMBER_KEY -> {
                ItemStack slot = player.getInventory().getItem(event.getHotbarButton());
                yield slot == null || slot.getType().isAir();
            }
            case SWAP_OFFHAND -> player.getInventory().getItemInOffHand().getType().isAir();
            case DROP, CONTROL_DROP -> cursorEmpty;
            default -> false;
        };
        if (crafted) {
            missions.add(player, MissionType.FABRICAR, type.name(), amount);
        }
    }

    private static int count(Player player, ItemStack sample) {
        int total = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.isSimilar(sample)) {
                total += item.getAmount();
            }
        }
        return total;
    }
}
