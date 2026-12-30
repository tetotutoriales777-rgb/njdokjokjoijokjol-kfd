package com.cynthistuff.mission;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.crafting.SpecialRecipes;
import com.cynthistuff.data.PlayerData;
import com.cynthistuff.util.Messages;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Menu tipo cofre con tres pestanas: diarias, generales y crafteos. */
public final class MissionMenu implements Listener {

    private enum Tab { DAILY, GENERAL, RECIPES }

    private static final int SIZE = 54;
    private static final int TITLE = 4;
    private static final int[] DAILY_SLOTS = {20, 22, 24};
    private static final int SPECIAL = 40;
    private static final int GENERAL_START = 9;
    private static final int PER_PAGE = 36;
    private static final int[] GRID_SLOTS = {12, 13, 14, 21, 22, 23, 30, 31, 32};
    private static final int RECIPE_ARROW = 24;
    private static final int RECIPE_RESULT = 25;
    private static final int[] RECIPE_SELECTOR = {39, 40, 41};
    private static final int PREVIOUS = 45;
    private static final int TAB_DAILY = 47;
    private static final int TAB_GENERAL = 49;
    private static final int TAB_RECIPES = 51;
    private static final int NEXT = 53;

    private static final class Holder implements InventoryHolder {
        private Inventory inventory;
        private Tab tab = Tab.DAILY;
        private int page;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final CynthiStuff plugin;
    private final MissionRegistry registry;
    private final MissionService missions;
    private final SpecialRecipes recipes;

    public MissionMenu(CynthiStuff plugin, MissionRegistry registry, MissionService missions,
                       SpecialRecipes recipes) {
        this.plugin = plugin;
        this.registry = registry;
        this.missions = missions;
        this.recipes = recipes;
    }

    public void open(Player player) {
        Holder holder = new Holder();
        holder.inventory = plugin.getServer().createInventory(holder, SIZE, Messages.color("&5Misiones"));
        render(player, holder);
        player.openInventory(holder.inventory);
    }

    private void render(Player player, Holder holder) {
        Inventory inventory = holder.inventory;
        inventory.clear();
        PlayerData data = missions.data(player);
        int pages = switch (holder.tab) {
            case DAILY -> 1;
            case GENERAL -> Math.max(1, (registry.general().size() + PER_PAGE - 1) / PER_PAGE);
            case RECIPES -> recipes.recipes().size();
        };
        holder.page = Math.max(0, Math.min(holder.page, pages - 1));

        switch (holder.tab) {
            case DAILY -> renderDaily(inventory, data);
            case GENERAL -> renderGeneral(inventory, data, holder.page);
            case RECIPES -> renderRecipe(inventory, holder.page);
        }

        inventory.setItem(TAB_DAILY, tab(Material.CLOCK, "&bDiarias", holder.tab == Tab.DAILY));
        inventory.setItem(TAB_GENERAL, tab(Material.BOOK, "&dGenerales", holder.tab == Tab.GENERAL));
        if (plugin.featureEnabled("crafteos")) {
            inventory.setItem(TAB_RECIPES, tab(Material.CRAFTING_TABLE, "&6Crafteos", holder.tab == Tab.RECIPES));
        }
        if (holder.page > 0) {
            inventory.setItem(PREVIOUS, button(Material.ARROW, "&e← Anterior"));
        }
        if (holder.page < pages - 1) {
            inventory.setItem(NEXT, button(Material.ARROW, "&eSiguiente →"));
        }
    }

    private void renderDaily(Inventory inventory, PlayerData data) {
        if (missions.dailyActive()) {
            inventory.setItem(TITLE, button(Material.CLOCK, "&bMisiones diarias",
                    "&7Cambian en &f" + time(missions.millisLeft())));
            List<Mission> daily = missions.activeDaily();
            for (int i = 0; i < daily.size() && i < DAILY_SLOTS.length; i++) {
                inventory.setItem(DAILY_SLOTS[i], icon(daily.get(i), data));
            }
        } else {
            inventory.setItem(22, button(Material.RED_BED, "&cHoy tocan descanso",
                    "&7Las diarias vuelven en", "&f" + time(missions.millisLeft())));
        }
        int needed = plugin.getConfig().getInt("misiones.premio-especial.misiones-necesarias", 100);
        inventory.setItem(SPECIAL, button(Material.ENCHANTED_BOOK, "&bPremio especial",
                "&7Diarias completadas: &f" + data.dailyCompleted() + "&7/&f" + needed,
                bar(data.dailyCompleted(), needed),
                data.specialRewardGiven() ? "&a¡Ya lo has recibido!" : "&7Libro de Filo especial para yunque"));
    }

    private void renderGeneral(Inventory inventory, PlayerData data, int page) {
        inventory.setItem(TITLE, button(Material.BOOK, "&dMisiones generales", "&7Siempre disponibles"));
        List<Mission> general = new ArrayList<>(registry.general().values());
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < general.size(); i++) {
            inventory.setItem(GENERAL_START + i, icon(general.get(page * PER_PAGE + i), data));
        }
    }

    private void renderRecipe(Inventory inventory, int page) {
        SpecialRecipes.Special recipe = recipes.recipes().get(page);
        List<String> info = new ArrayList<>();
        recipe.description().forEach(line -> info.add("&f" + line));
        info.add("");
        info.add("&7Se hace en la mesa de trabajo.");
        info.add("&7" + recipe.requirement());
        inventory.setItem(TITLE, button(Material.CRAFTING_TABLE, "&6" + recipe.name(),
                info.toArray(String[]::new)));
        // Accesos directos a todos los crafteos; el elegido brilla.
        for (int i = 0; i < recipes.recipes().size() && i < RECIPE_SELECTOR.length; i++) {
            ItemStack choice = recipes.recipes().get(i).result().get();
            if (i == page) {
                choice.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
            }
            inventory.setItem(RECIPE_SELECTOR[i], choice);
        }
        for (int i = 0; i < GRID_SLOTS.length; i++) {
            inventory.setItem(GRID_SLOTS[i], recipe.ingredient(i));
        }
        inventory.setItem(RECIPE_ARROW, button(Material.ARROW, "&7Resultado →"));
        inventory.setItem(RECIPE_RESULT, recipe.result().get());
    }

    private ItemStack icon(Mission mission, PlayerData data) {
        PlayerData.Progress progress = data.progress(mission.daily(), mission.id());
        List<String> lore = new ArrayList<>();
        lore.add("&7Dificultad: " + mission.difficulty().label());
        lore.add("&7Objetivo: &f" + mission.type().label() + " x" + mission.amount());
        if (!mission.targets().isEmpty()) {
            List<String> targets = mission.targets().stream().sorted().map(MissionMenu::pretty).toList();
            for (int i = 0; i < targets.size(); i += 3) {
                lore.add("&8" + String.join(", ", targets.subList(i, Math.min(i + 3, targets.size()))));
            }
        }
        if (progress.completed()) {
            lore.add("&a✔ Completada");
        } else {
            lore.add("&7Progreso: &f" + progress.amount() + "/" + mission.amount());
            lore.add(bar(progress.amount(), mission.amount()));
        }
        lore.add("");
        lore.add("&6Recompensa:");
        for (ItemStack item : mission.reward().items()) {
            lore.add("&7- " + item.getAmount() + "x " + pretty(item.getType().name()));
        }
        return button(progress.completed() ? Material.LIME_DYE : mission.icon(),
                "&f" + mission.name(), lore.toArray(String[]::new));
    }

    /** Barra de 20 tramos. */
    private static String bar(int value, int max) {
        int filled = (int) Math.max(0, Math.min(20, 20L * value / Math.max(1, max)));
        return "&a" + "|".repeat(filled) + "&8" + "|".repeat(20 - filled);
    }

    private static String pretty(String name) {
        return name.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static String time(long millis) {
        long seconds = millis / 1000;
        return String.format("%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    private static ItemStack tab(Material material, String name, boolean selected) {
        ItemStack item = button(material, name, selected ? "&aEstás aquí" : "&7Clic para abrir");
        if (selected) {
            item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        }
        return item;
    }

    private static ItemStack button(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Messages.item(name));
        List<Component> lines = new ArrayList<>();
        for (String line : lore) {
            lines.add(Messages.item(line));
        }
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        item.setItemMeta(meta);
        return item;
    }

    public void refreshOpenMenus() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Holder holder) {
                render(player, holder);
            }
        }
    }

    public void closeAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder(false) instanceof Holder) {
                player.closeInventory();
            }
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof Holder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        int slot = event.getRawSlot();
        // Los huecos sin boton no hacen nada.
        if (slot < 0 || slot >= SIZE || holder.inventory.getItem(slot) == null) {
            return;
        }
        switch (slot) {
            case TAB_DAILY -> show(holder, Tab.DAILY);
            case TAB_GENERAL -> show(holder, Tab.GENERAL);
            case TAB_RECIPES -> show(holder, Tab.RECIPES);
            case PREVIOUS -> holder.page--;
            case NEXT -> holder.page++;
            default -> {
                int choice = holder.tab == Tab.RECIPES ? recipeAt(slot) : -1;
                if (choice < 0) {
                    return;
                }
                holder.page = choice;
            }
        }
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.4f, 1.0f);
        render(player, holder);
    }

    private static int recipeAt(int slot) {
        for (int i = 0; i < RECIPE_SELECTOR.length; i++) {
            if (RECIPE_SELECTOR[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private static void show(Holder holder, Tab tab) {
        holder.tab = tab;
        holder.page = 0;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof Holder) {
            event.setCancelled(true);
        }
    }
}
