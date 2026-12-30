package com.cynthistuff.potion;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.data.PlayerData;
import com.cynthistuff.data.PlayerDataStore;
import com.cynthistuff.util.Messages;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bebida, efectos, contador en pantalla y enfriamiento de las pociones propias. */
public final class Potions implements Listener {

    private final CynthiStuff plugin;
    private final PlayerDataStore store;
    /** Barras visibles de cada jugador; cada uno solo ve las suyas. */
    private final Map<UUID, Map<PotionType, BossBar>> bars = new HashMap<>();

    public Potions(CynthiStuff plugin, PlayerDataStore store) {
        this.plugin = plugin;
        this.store = store;
    }

    private int setting(PotionType type, String name, int fallback) {
        return Math.max(0, plugin.getConfig().getInt("pociones." + type.id + "." + name, fallback));
    }

    private int duration(PotionType type) {
        return setting(type, "duracion-segundos", type.defaultDuration);
    }

    /** El enfriamiento se cuenta desde que se bebe y nunca es menor que la duracion. */
    private int cooldown(PotionType type) {
        return Math.max(duration(type), setting(type, "enfriamiento-segundos", type.defaultCooldown));
    }

    private int radius(PotionType type) {
        return setting(type, "radio", type.defaultRadius);
    }

    private NamespacedKey key(PotionType type) {
        return new NamespacedKey(plugin, type.id);
    }

    public ItemStack create(PotionType type) {
        ItemStack item = new ItemStack(Material.POTION);
        // Sin tipo base: el soporte para pociones no puede transformarla.
        item.editMeta(PotionMeta.class, meta -> {
            meta.displayName(Messages.item(type.colorCode + type.displayName));
            List<String> lines = new ArrayList<>();
            for (String line : type.effect) {
                lines.add("&7" + line);
            }
            lines.add("&7Radio: &f" + radius(type) + " bloques");
            lines.add("&7Duración: &f" + time(duration(type)));
            lines.add("&7Enfriamiento: &f" + time(cooldown(type)));
            meta.lore(lines.stream().map(Messages::item).toList());
            meta.setColor(type.color);
            meta.getPersistentDataContainer().set(key(type), PersistentDataType.BOOLEAN, true);
        });
        return item;
    }

    private static String time(long seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    private PotionType typeOf(ItemStack item) {
        if (!item.hasItemMeta()) {
            return null;
        }
        for (PotionType type : PotionType.values()) {
            if (item.getItemMeta().getPersistentDataContainer().has(key(type))) {
                return type;
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrink(PlayerItemConsumeEvent event) {
        PotionType type = typeOf(event.getItem());
        if (type == null) {
            return;
        }
        Player player = event.getPlayer();
        PlayerData data = store.get(player.getUniqueId());
        long now = System.currentTimeMillis();
        long wait = data.potionReadyAt(type.id) - now;
        if (wait > 0) {
            // Cancelar evita gastar la pocion durante el enfriamiento.
            event.setCancelled(true);
            plugin.messages().send(player, "pocion-enfriamiento", "{tiempo}", time((wait + 999) / 1000));
            return;
        }
        int duration = duration(type);
        data.startPotion(type.id, now + duration * 1000L, now + cooldown(type) * 1000L);
        store.save(data);

        player.showTitle(Title.title(
                Messages.color(type.colorCode + "¡" + type.shortName + " activada!"),
                Messages.color("&7Dura &f" + time(duration)),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(2), Duration.ofMillis(500))));
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.8f, 1.2f);
        plugin.messages().send(player, "pocion-activada",
                "{pocion}", type.shortName, "{tiempo}", time(duration));
        update(player);
    }

    /** Se llama dos veces por segundo: contadores y rayos contra phantoms. */
    public void tick() {
        plugin.getServer().getOnlinePlayers().forEach(this::update);
    }

    private void update(Player player) {
        PlayerData data = store.get(player.getUniqueId());
        long now = System.currentTimeMillis();
        for (PotionType type : PotionType.values()) {
            long left = data.potionActiveUntil(type.id) - now;
            Map<PotionType, BossBar> own = bars.get(player.getUniqueId());
            BossBar bar = own == null ? null : own.get(type);
            if (left <= 0) {
                if (bar != null) {
                    player.hideBossBar(bar);
                    own.remove(type);
                    plugin.messages().send(player, "pocion-terminada", "{pocion}", type.shortName);
                }
                continue;
            }
            float progress = Math.max(0f, Math.min(1f, left / (Math.max(1, duration(type)) * 1000f)));
            var name = Messages.color(type.colorCode + type.shortName + " &f" + time((left + 999) / 1000));
            if (bar == null) {
                bar = BossBar.bossBar(name, progress, type.barColor, BossBar.Overlay.PROGRESS);
                bars.computeIfAbsent(player.getUniqueId(), id -> new EnumMap<>(PotionType.class))
                        .put(type, bar);
                player.showBossBar(bar);
            } else {
                bar.name(name);
                bar.progress(progress);
            }
            if (type == PotionType.PHANTOM && !player.isDead()) {
                strikePhantoms(player);
            }
        }
    }

    private void strikePhantoms(Player player) {
        double radius = radius(PotionType.PHANTOM);
        for (Phantom phantom : player.getWorld().getNearbyEntitiesByType(Phantom.class,
                player.getLocation(), radius)) {
            if (phantom.getHealth() > 0) {
                // Rayo solo visual: no hace dano ni prende fuego.
                phantom.getWorld().strikeLightningEffect(phantom.getLocation());
                phantom.setHealth(0);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        // Solo apariciones del mundo: generadores, huevos y comandos siguen igual.
        boolean natural = switch (event.getSpawnReason()) {
            case NATURAL, PATROL, REINFORCEMENTS, JOCKEY, NETHER_PORTAL -> true;
            default -> false;
        };
        if (!natural || !(event.getEntity() instanceof Enemy)) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Player player : event.getLocation().getWorld().getPlayers()) {
            PlayerData data = store.get(player.getUniqueId());
            double distance = player.getLocation().distanceSquared(event.getLocation());
            for (PotionType type : PotionType.values()) {
                if (type == PotionType.PHANTOM && event.getEntityType() != EntityType.PHANTOM) {
                    continue;
                }
                double radius = radius(type);
                if (distance <= radius * radius && data.potionActiveUntil(type.id) > now) {
                    event.setCancelled(true);
                    return;
                }
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        hide(event.getPlayer());
    }

    private void hide(Player player) {
        Map<PotionType, BossBar> own = bars.remove(player.getUniqueId());
        if (own != null) {
            own.values().forEach(player::hideBossBar);
        }
    }

    public void hideAll() {
        plugin.getServer().getOnlinePlayers().forEach(this::hide);
    }
}
