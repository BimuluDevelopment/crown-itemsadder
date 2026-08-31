package com.crownfall.ia.menu.type;

import com.crownfall.ia.layout.SlotMask;
import com.crownfall.ia.layout.Slots;
import com.crownfall.ia.menu.ClickContext;
import com.crownfall.ia.menu.IAMenu;
import com.crownfall.ia.menu.slot.MenuSlot;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Storage GUI: players may place and take items in designated slots. Chrome stays locked.
 */
public class StorageMenu extends IAMenu<StorageMenu> {

    private SlotMask mask;
    private Predicate<ItemStack> itemFilter;
    private BiConsumer<Player, Map<Integer, ItemStack>> onSave;
    private Function<Player, Map<Integer, ItemStack>> contentLoader;
    private boolean saveOnClose = true;
    private boolean saved;

    protected StorageMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
        this.cancelClicksByDefault = false;
        this.cancelPlayerInventoryClicks = false;
        this.mask = SlotMask.locked(size);
    }

    @NotNull
    public static StorageMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new StorageMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static StorageMenu create(@NotNull Plugin plugin, int rows) {
        return new StorageMenu(plugin, rows, null);
    }

    @NotNull
    public StorageMenu storageSlots(int... slots) {
        this.mask = SlotMask.storage(size, slots);
        return this;
    }

    @NotNull
    public StorageMenu storageSlotRange(int from, int to) {
        return storageSlots(Slots.range(from, to));
    }

    @NotNull
    public StorageMenu itemFilter(@NotNull Predicate<ItemStack> filter) {
        this.itemFilter = filter;
        return this;
    }

    @NotNull
    public StorageMenu onSave(@NotNull BiConsumer<Player, Map<Integer, ItemStack>> callback) {
        this.onSave = callback;
        return this;
    }

    @NotNull
    public StorageMenu loadContents(@NotNull Function<Player, Map<Integer, ItemStack>> loader) {
        this.contentLoader = loader;
        return this;
    }

    @NotNull
    public StorageMenu saveOnClose(boolean save) {
        this.saveOnClose = save;
        return this;
    }

    @NotNull
    public Map<Integer, ItemStack> getContents() {
        Map<Integer, ItemStack> contents = new LinkedHashMap<>();
        if (inventory == null) {
            return contents;
        }
        for (int slot : mask.writableSlots()) {
            ItemStack item = inventory.getItem(slot);
            if (!IAUtil.isEmpty(item)) {
                contents.put(slot, item.clone());
            }
        }
        return contents;
    }

    @NotNull
    public List<ItemStack> getItemList() {
        List<ItemStack> items = new ArrayList<>();
        if (inventory == null) {
            return items;
        }
        for (int slot : mask.writableSlots()) {
            ItemStack item = inventory.getItem(slot);
            if (!IAUtil.isEmpty(item)) {
                items.add(item.clone());
            }
        }
        return items;
    }

    public void save() {
        if (onSave != null && viewer != null && !saved) {
            saved = true;
            onSave.accept(viewer, getContents());
        }
    }

    public int getOccupiedCount() {
        int count = 0;
        if (inventory == null) {
            return count;
        }
        for (int slot : mask.writableSlots()) {
            if (!IAUtil.isEmpty(inventory.getItem(slot))) {
                count++;
            }
        }
        return count;
    }

    public boolean isFull() {
        return getOccupiedCount() >= mask.writableCount();
    }

    @Override
    protected void populate(@NotNull Player player) {
        super.populate(player);
        saved = false;
        if (contentLoader == null) {
            return;
        }
        Map<Integer, ItemStack> loaded = contentLoader.apply(player);
        if (loaded == null) {
            return;
        }
        for (Map.Entry<Integer, ItemStack> entry : loaded.entrySet()) {
            if (mask.writable(entry.getKey()) && !IAUtil.isEmpty(entry.getValue())) {
                slot(entry.getKey(), MenuSlot.of(entry.getValue()).allowPickup(true).allowPlace(true));
            }
        }
    }

    @Override
    public void handleClick(@NotNull InventoryClickEvent event) {
        ClickContext context = new ClickContext(event, this);
        if (globalClickHandler != null) {
            globalClickHandler.accept(context);
        }
        int rawSlot = event.getRawSlot();
        if (rawSlot < size) {
            if (mask.writable(event.getSlot())) {
                if (itemFilter != null && !IAUtil.isEmpty(event.getCursor()) && !itemFilter.test(event.getCursor())) {
                    event.setCancelled(true);
                }
                return;
            }
            event.setCancelled(true);
            MenuSlot slot = buttonAt(event.getSlot());
            if (slot != null) {
                slot.handleClick(context);
            }
            return;
        }
        if (event.isShiftClick() && itemFilter != null && !IAUtil.isEmpty(event.getCurrentItem())
                && !itemFilter.test(event.getCurrentItem())) {
            event.setCancelled(true);
        }
    }

    @Override
    public void handleDrag(@NotNull InventoryDragEvent event) {
        for (int slot : event.getRawSlots()) {
            if (slot < size && mask.isLocked(slot)) {
                event.setCancelled(true);
                return;
            }
        }
        if (itemFilter != null && !IAUtil.isEmpty(event.getOldCursor()) && !itemFilter.test(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @Override
    public void handleClose(@NotNull InventoryCloseEvent event) {
        if (saveOnClose) {
            save();
        }
        super.handleClose(event);
    }
}
