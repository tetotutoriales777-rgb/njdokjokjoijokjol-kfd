package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.data.PlayerData;
import com.cynthistuff.data.PlayerDataStore;
import com.cynthistuff.util.Messages;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Avance, finalizacion y recompensas de las misiones. */
public final class MissionService {

    private final CynthiStuff plugin;
    private final MissionRegistry registry;
    private final PlayerDataStore store;
    private final DailyRotation rotation;

    public MissionService(CynthiStuff plugin, MissionRegistry registry, PlayerDataStore store) {
        this.plugin = plugin;
        this.registry = registry;
        this.store = store;
        this.rotation = new DailyRotation(plugin, registry);
    }

    public void tick() {
        if (!plugin.featureEnabled("misiones")) {
            return;
        }
        DailyRotation.Change change = rotation.update();
        if (change != DailyRotation.Change.NONE
                && plugin.getConfig().getBoolean("misiones.anunciar-rotacion", true)) {
            String key = change == DailyRotation.Change.REST ? "descanso" : "rotacion";
            plugin.getServer().getOnlinePlayers()
                    .forEach(player -> plugin.messages().send(player, key));
        }
    }

    public boolean dailyActive() {
        return rotation.active();
    }

    /** Solo se avanza en supervivencia o aventura y en mundos del Overworld permitidos. */
    public boolean canProgress(Player player) {
        if (!plugin.featureEnabled("misiones") || !player.hasPermission("cynthistuff.misiones")) {
            return false;
        }
        GameMode mode = player.getGameMode();
        if (mode != GameMode.SURVIVAL && mode != GameMode.ADVENTURE) {
            return false;
        }
        World world = player.getWorld();
        List<String> worlds = plugin.getConfig().getStringList("misiones.mundos");
        return world.getEnvironment() == World.Environment.NORMAL
                && (worlds.isEmpty() || worlds.contains(world.getName()));
    }

    public List<Mission> activeDaily() {
        return rotation.missions();
    }

    public long millisLeft() {
        return rotation.millisLeft();
    }

    public PlayerData data(Player player) {
        PlayerData data = store.get(player.getUniqueId());
        data.syncRotation(rotation.id());
        return data;
    }

    /** Recorre las misiones que este jugador aun puede completar. */
    private void forEachOpen(Player player, MissionType type, Predicate<Mission> filter,
                             Consumer<Mission> action) {
        if (!canProgress(player)) {
            return;
        }
        PlayerData data = data(player);
        List<Mission> candidates = new ArrayList<>(rotation.missions());
        candidates.addAll(registry.general().values());
        for (Mission mission : candidates) {
            if (mission.type() == type && filter.test(mission)
                    && !data.progress(mission.daily(), mission.id()).completed()) {
                action.accept(mission);
            }
        }
    }

    /** target puede ser null en PESCAR y CAMINAR. */
    public void add(Player player, MissionType type, String target, int amount) {
        if (amount <= 0) {
            return;
        }
        forEachOpen(player, type, m -> target == null || m.matches(target), mission -> {
            PlayerData data = data(player);
            PlayerData.Progress progress = data.progress(mission.daily(), mission.id());
            data.add(progress, amount, mission.amount());
            checkCompleted(player, data, mission, progress);
        });
    }

    public void visitBiome(Player player, String biome) {
        forEachOpen(player, MissionType.EXPLORAR, m -> m.targets().isEmpty() || m.matches(biome), mission -> {
            PlayerData data = data(player);
            PlayerData.Progress progress = data.progress(mission.daily(), mission.id());
            if (data.visit(progress, biome)) {
                data.add(progress, 1, mission.amount());
                checkCompleted(player, data, mission, progress);
            }
        });
    }

    private void checkCompleted(Player player, PlayerData data, Mission mission, PlayerData.Progress progress) {
        if (progress.amount() < mission.amount()) {
            return;
        }
        data.complete(progress, mission.daily());
        // Se guarda antes de entregar para que un fallo no permita cobrar dos veces.
        store.save(data);

        plugin.messages().send(player, "mision-completada", "{mision}", mission.name());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.0f);
        give(player, mission.reward().items().stream().map(ItemStack::clone).toList());

        int needed = plugin.getConfig().getInt("misiones.premio-especial.misiones-necesarias", 100);
        if (mission.daily() && !data.specialRewardGiven() && data.dailyCompleted() >= needed) {
            data.markSpecialRewardGiven();
            store.save(data);
            give(player, List.of(specialBook()));
            plugin.getServer().broadcast(plugin.messages().prefixed(plugin.messages().raw("premio-especial",
                    "{player}", player.getName(), "{total}", String.valueOf(data.dailyCompleted()))));
        }
    }

    private ItemStack specialBook() {
        int level = Math.max(1, Math.min(255,
                plugin.getConfig().getInt("misiones.premio-especial.nivel-filo", 6)));
        ItemStack book = new ItemStack(Material.ENCHANTED_BOOK);
        EnchantmentStorageMeta meta = (EnchantmentStorageMeta) book.getItemMeta();
        // true: permite superar el nivel maximo normal (V). Ver AnvilListener.
        meta.addStoredEnchant(Enchantment.SHARPNESS, level, true);
        meta.displayName(Messages.item("&bLibro de las Misiones"));
        book.setItemMeta(meta);
        return book;
    }

    private void give(Player player, List<ItemStack> items) {
        boolean dropped = false;
        for (ItemStack item : items) {
            // Se reparte en pilas del tamano maximo de cada objeto.
            int left = item.getAmount();
            while (left > 0) {
                ItemStack stack = item.clone();
                stack.setAmount(Math.min(left, item.getMaxStackSize()));
                left -= stack.getAmount();
                for (ItemStack extra : player.getInventory().addItem(stack).values()) {
                    player.getWorld().dropItem(player.getLocation(), extra,
                            entity -> entity.setOwner(player.getUniqueId()));
                    dropped = true;
                }
            }
        }
        if (dropped) {
            plugin.messages().send(player, "recompensa-suelo");
        }
    }
}
