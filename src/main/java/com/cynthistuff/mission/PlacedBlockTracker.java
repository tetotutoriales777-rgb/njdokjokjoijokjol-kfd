package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.FallingBlock;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Marca en el chunk los bloques puestos por jugadores para que colocar y romper
 * el mismo bloque no cuente. La marca sobrevive a los reinicios.
 */
public final class PlacedBlockTracker implements Listener {

    private final CynthiStuff plugin;
    private final NamespacedKey fallingKey;

    public PlacedBlockTracker(CynthiStuff plugin) {
        this.plugin = plugin;
        this.fallingKey = new NamespacedKey(plugin, "colocado");
    }

    private NamespacedKey key(Block block) {
        return new NamespacedKey(plugin,
                "p_" + (block.getX() & 15) + "_" + block.getY() + "_" + (block.getZ() & 15));
    }

    private void mark(Block block) {
        block.getChunk().getPersistentDataContainer().set(key(block), PersistentDataType.BOOLEAN, true);
    }

    /** Quita la marca y devuelve true si el bloque la tenia. */
    boolean consume(Block block) {
        PersistentDataContainer container = block.getChunk().getPersistentDataContainer();
        NamespacedKey key = key(block);
        boolean marked = container.has(key);
        if (marked) {
            container.remove(key);
        }
        return marked;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        // Los cultivos se validan por su madurez, no por quien los planto.
        if (!(event.getBlockPlaced().getBlockData() instanceof Ageable)) {
            mark(event.getBlockPlaced());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExtend(BlockPistonExtendEvent event) {
        move(event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRetract(BlockPistonRetractEvent event) {
        move(event.getBlocks(), event.getDirection());
    }

    private void move(List<Block> blocks, BlockFace direction) {
        List<Block> moved = new ArrayList<>();
        for (Block block : blocks) {
            if (consume(block)) {
                moved.add(block.getRelative(direction));
            }
        }
        moved.forEach(this::mark);
    }

    /** Un arbol que crece sustituye al brote: sus troncos vuelven a ser naturales. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGrow(StructureGrowEvent event) {
        event.getBlocks().forEach(state -> consume(state.getBlock()));
    }

    /** Arena, grava, etc.: la marca viaja con el bloque mientras cae. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFall(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock falling)) {
            return;
        }
        if (event.getTo().isAir()) {
            if (consume(event.getBlock())) {
                falling.getPersistentDataContainer().set(fallingKey, PersistentDataType.BOOLEAN, true);
            }
        } else if (falling.getPersistentDataContainer().has(fallingKey)) {
            mark(event.getBlock());
        }
    }
}
