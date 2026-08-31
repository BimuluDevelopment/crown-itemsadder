package com.crownfall.ia.menu;

import com.crownfall.ia.IAApi;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Routes inventory events to the open {@link IAMenu}. Registered once by {@link IAApi#init}.
 */
public final class MenuListener implements Listener {

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInventoryClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        IAMenu<?> menu = menuOf(event.getView().getTopInventory(), player);
        if (menu == null) {
            return;
        }
        if (!IAApi.get().allowClick(player, menu)) {
            event.setCancelled(true);
            return;
        }
        menu.handleClick(event);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onInventoryDrag(@NotNull InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        IAMenu<?> menu = menuOf(event.getView().getTopInventory(), player);
        if (menu == null) {
            return;
        }
        menu.handleDrag(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(@NotNull InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        IAMenu<?> menu = menuOf(event.getView().getTopInventory(), player);
        if (menu == null) {
            return;
        }
        menu.handleClose(event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(@NotNull PlayerQuitEvent event) {
        IAApi.ifPresent(api -> api.onQuit(event.getPlayer()));
    }

    @Nullable
    private static IAMenu<?> menuOf(@Nullable Inventory inventory, @NotNull Player player) {
        if (inventory == null || inventory.getType() == InventoryType.PLAYER) {
            return null;
        }
        InventoryHolder holder = inventory.getHolder();
        if (holder instanceof MenuHolder menuHolder) {
            return menuHolder.menu();
        }
        IAMenu<?> tracked = IAMenu.getOpenMenu(player);
        if (tracked != null && tracked.getInventory() == inventory) {
            return tracked;
        }
        return null;
    }
}
