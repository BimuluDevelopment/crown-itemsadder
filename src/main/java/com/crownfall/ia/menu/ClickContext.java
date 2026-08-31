package com.crownfall.ia.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable click snapshot handed to slot handlers. Do not retain it past the call.
 */
public final class ClickContext {

    private final Player player;
    private final int slot;
    private final int rawSlot;
    private final ClickType clickType;
    private final ItemStack clickedItem;
    private final ItemStack cursorItem;
    private final InventoryClickEvent event;
    private final IAMenu<?> menu;

    public ClickContext(@NotNull InventoryClickEvent event, @NotNull IAMenu<?> menu) {
        this.event = event;
        this.menu = menu;
        this.player = (Player) event.getWhoClicked();
        this.slot = event.getSlot();
        this.rawSlot = event.getRawSlot();
        this.clickType = event.getClick();
        this.clickedItem = event.getCurrentItem();
        this.cursorItem = event.getCursor();
    }

    @NotNull
    public Player getPlayer() {
        return player;
    }

    public int getSlot() {
        return slot;
    }

    public int getRawSlot() {
        return rawSlot;
    }

    @NotNull
    public ClickType getClickType() {
        return clickType;
    }

    @Nullable
    public ItemStack getClickedItem() {
        return clickedItem;
    }

    @Nullable
    public ItemStack getCursorItem() {
        return cursorItem;
    }

    @NotNull
    public InventoryClickEvent getEvent() {
        return event;
    }

    @NotNull
    public IAMenu<?> getMenu() {
        return menu;
    }

    public boolean isLeftClick() {
        return clickType.isLeftClick();
    }

    public boolean isRightClick() {
        return clickType.isRightClick();
    }

    public boolean isShiftClick() {
        return clickType.isShiftClick();
    }

    public boolean isMiddleClick() {
        return clickType == ClickType.MIDDLE;
    }

    public boolean isTopInventory() {
        return rawSlot < menu.getInventorySize();
    }

    public boolean isBottomInventory() {
        return !isTopInventory();
    }

    /** Closes at the end of the tick — closing inside a click handler corrupts the view. */
    public void close() {
        menu.closeLater();
    }

    public void refresh() {
        menu.refresh();
    }
}
