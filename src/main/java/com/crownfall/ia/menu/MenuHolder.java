package com.crownfall.ia.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

/**
 * Carries the owning menu on the inventory itself. Click routing then costs one instanceof
 * and one field read, instead of a UUID map consulted on every InventoryClickEvent.
 */
public final class MenuHolder implements InventoryHolder {

    private final IAMenu<?> menu;

    MenuHolder(@NotNull IAMenu<?> menu) {
        this.menu = menu;
    }

    @NotNull
    public IAMenu<?> menu() {
        return menu;
    }

    @Override
    public @NotNull Inventory getInventory() {
        Inventory inventory = menu.getInventory();
        if (inventory == null) {
            throw new IllegalStateException("Menu inventory requested before it was opened");
        }
        return inventory;
    }
}
