package com.cynthistuff.listener;

import com.cynthistuff.util.Messages;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;

import java.util.List;

/**
 * El yunque normal recorta Proteccion a IV y Filo a V. Aqui se conservan los niveles
 * superiores de los libros especiales (y de los objetos que ya los tengan).
 */
public final class AnvilListener implements Listener {

    /** Coste en niveles si el yunque normal no calculo ninguno. */
    private static final int DEFAULT_COST = 8;

    @EventHandler(priority = EventPriority.HIGH)
    public void onPrepare(PrepareAnvilEvent event) {
        AnvilView view = event.getView();
        ItemStack left = view.getTopInventory().getItem(0);
        ItemStack right = view.getTopInventory().getItem(1);
        if (left == null || right == null || left.getType().isAir() || right.getType().isAir()) {
            return;
        }
        for (Enchantment enchantment : List.of(Enchantment.PROTECTION, Enchantment.SHARPNESS)) {
            keepLevel(event, view, left, right, enchantment);
        }
    }

    private void keepLevel(PrepareAnvilEvent event, AnvilView view, ItemStack left, ItemStack right,
                           Enchantment enchantment) {
        int wanted = Math.max(level(left, enchantment), level(right, enchantment));
        // Hasta el maximo normal se encarga el juego.
        if (wanted <= enchantment.getMaxLevel()) {
            return;
        }
        if (left.getItemMeta() instanceof EnchantmentStorageMeta) {
            // Unir un libro especial con otro del mismo encantamiento lo bajaria: se impide.
            if (level(right, enchantment) > 0) {
                event.setResult(null);
            }
            return;
        }
        if (!enchantment.canEnchantItem(left)) {
            return;
        }
        // La otra pieza debe ser un libro o el mismo tipo de objeto.
        if (!(right.getItemMeta() instanceof EnchantmentStorageMeta) && right.getType() != left.getType()) {
            return;
        }
        // Encantamientos incompatibles (p. ej. Golpeo con Filo).
        for (Enchantment other : left.getEnchantments().keySet()) {
            if (!other.equals(enchantment) && other.conflictsWith(enchantment)) {
                return;
            }
        }

        ItemStack vanilla = event.getResult();
        boolean hasVanilla = vanilla != null && !vanilla.getType().isAir();
        // Si no habria ningun cambio, no se gasta el libro.
        if (!hasVanilla && level(left, enchantment) >= wanted) {
            return;
        }
        ItemStack result = (hasVanilla ? vanilla : left).clone();
        ItemMeta meta = result.getItemMeta();
        meta.addEnchant(enchantment, wanted, true);
        String name = view.getRenameText();
        if (!hasVanilla && name != null && !name.isBlank()) {
            meta.displayName(Messages.item(name.replace("&", "")));
        }
        result.setItemMeta(meta);
        event.setResult(result);
        if (view.getRepairCost() <= 0) {
            view.setRepairCost(DEFAULT_COST);
        }
    }

    /** Nivel de un objeto, tanto aplicado como guardado en un libro. */
    private static int level(ItemStack item, Enchantment enchantment) {
        if (item.getItemMeta() instanceof EnchantmentStorageMeta book) {
            return book.getStoredEnchantLevel(enchantment);
        }
        return item.getEnchantmentLevel(enchantment);
    }
}
