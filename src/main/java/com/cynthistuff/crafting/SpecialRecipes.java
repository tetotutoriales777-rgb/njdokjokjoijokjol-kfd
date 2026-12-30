package com.cynthistuff.crafting;

import com.cynthistuff.CynthiStuff;
import com.cynthistuff.potion.PotionType;
import com.cynthistuff.potion.Potions;
import com.cynthistuff.util.Messages;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.CrafterCraftEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Crafteos propios: elitros con Proteccion II y las pociones. */
public final class SpecialRecipes implements Listener {

    /**
     * Una receta de 3x3. bookEnchantment es null si no usa libro; si lo usa, va en
     * el centro y debe tener solo ese encantamiento y nivel.
     */
    public record Special(NamespacedKey key, String name, Material[] grid, Enchantment bookEnchantment,
                          int bookLevel, Supplier<ItemStack> result, String requirement,
                          List<String> description) {

        /** El objeto de una casilla tal como se muestra en el menu. */
        public ItemStack ingredient(int slot) {
            ItemStack item = new ItemStack(grid[slot]);
            if (grid[slot] == Material.ENCHANTED_BOOK && bookEnchantment != null) {
                item.editMeta(EnchantmentStorageMeta.class,
                        meta -> meta.addStoredEnchant(bookEnchantment, bookLevel, true));
            }
            return item;
        }

        private boolean acceptsBook(ItemStack item) {
            return item != null && item.getItemMeta() instanceof EnchantmentStorageMeta meta
                    && meta.getStoredEnchants().equals(Map.of(bookEnchantment, bookLevel));
        }
    }

    private final CynthiStuff plugin;
    private final List<Special> recipes = new ArrayList<>();

    public SpecialRecipes(CynthiStuff plugin, Potions potions) {
        this.plugin = plugin;
        Material diamondBlock = Material.DIAMOND_BLOCK;
        Material ingot = Material.NETHERITE_INGOT;
        Material apple = Material.ENCHANTED_GOLDEN_APPLE;
        Material amethyst = Material.AMETHYST_BLOCK;
        Material goldenApple = Material.GOLDEN_APPLE;
        Material echo = Material.ECHO_SHARD;
        Material membrane = Material.PHANTOM_MEMBRANE;
        Material rod = Material.LIGHTNING_ROD;
        Material diamond = Material.DIAMOND;
        Material bottle = Material.GLASS_BOTTLE;

        recipes.add(new Special(new NamespacedKey(plugin, "elitros_proteccion"), "Élitros con Protección II",
                new Material[] {
                        diamondBlock, ingot, diamondBlock,
                        apple, Material.ENCHANTED_BOOK, apple,
                        diamondBlock, ingot, diamondBlock},
                Enchantment.PROTECTION, 2, SpecialRecipes::elytra,
                "Centro: libro con solo Protección II",
                List.of("Permiten planear y protegen", "como una armadura encantada.")));
        recipes.add(potionRecipe("pocion_tranquilidad", PotionType.TRANQUILITY, potions,
                new Material[] {
                        amethyst, goldenApple, amethyst,
                        echo, bottle, echo,
                        amethyst, goldenApple, amethyst},
                List.of("Al beberla no aparecen monstruos", "nuevos cerca de ti.")));
        recipes.add(potionRecipe("pocion_fantasmas", PotionType.PHANTOM, potions,
                new Material[] {
                        membrane, rod, membrane,
                        diamond, bottle, diamond,
                        membrane, rod, membrane},
                List.of("Al beberla no aparecen phantoms y", "un rayo elimina a los cercanos.")));
    }

    private Special potionRecipe(String key, PotionType type, Potions potions, Material[] grid,
                                 List<String> description) {
        return new Special(new NamespacedKey(plugin, key), type.displayName(), grid, null, 0,
                () -> potions.create(type), "Bébela para activar su efecto", description);
    }

    private static ItemStack elytra() {
        ItemStack item = new ItemStack(Material.ELYTRA);
        item.editMeta(meta -> {
            // Los elitros no admiten Proteccion en el juego normal: se fuerza.
            meta.addEnchant(Enchantment.PROTECTION, 2, true);
            meta.displayName(Messages.item("&bÉlitros protegidos"));
        });
        return item;
    }

    /** Registra las recetas (o las quita si la funcion esta desactivada). */
    public void register() {
        unregister();
        if (!plugin.featureEnabled("crafteos")) {
            return;
        }
        for (Special special : recipes) {
            ShapedRecipe recipe = new ShapedRecipe(special.key(), special.result().get());
            recipe.shape("abc", "def", "ghi");
            for (int i = 0; i < 9; i++) {
                recipe.setIngredient((char) ('a' + i), new RecipeChoice.MaterialChoice(special.grid()[i]));
            }
            plugin.getServer().addRecipe(recipe);
        }
    }

    public void unregister() {
        recipes.forEach(special -> plugin.getServer().removeRecipe(special.key()));
    }

    public List<Special> recipes() {
        return recipes;
    }

    private Special find(Recipe recipe) {
        if (recipe instanceof Keyed keyed) {
            for (Special special : recipes) {
                if (special.key().equals(keyed.getKey())) {
                    return special;
                }
            }
        }
        return null;
    }

    @EventHandler
    public void onPrepare(PrepareItemCraftEvent event) {
        Special special = find(event.getRecipe());
        if (special == null || special.bookEnchantment() == null) {
            return;
        }
        ItemStack[] matrix = event.getInventory().getMatrix();
        if (matrix.length != 9 || !special.acceptsBook(matrix[4])) {
            event.getInventory().setResult(null);
        }
    }

    /** El fabricador automatico no comprueba el libro: esas recetas se bloquean en el. */
    @EventHandler(ignoreCancelled = true)
    public void onCrafter(CrafterCraftEvent event) {
        Special special = find(event.getRecipe());
        if (special != null && special.bookEnchantment() != null) {
            event.setCancelled(true);
        }
    }
}
