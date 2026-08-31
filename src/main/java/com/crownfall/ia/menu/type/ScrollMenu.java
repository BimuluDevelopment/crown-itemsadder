package com.crownfall.ia.menu.type;

import com.crownfall.ia.layout.Viewport;
import com.crownfall.ia.menu.IAMenu;
import com.crownfall.ia.menu.slot.MenuSlot;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Abstract scrolling menu. Only the visible viewport is rendered.
 */
public abstract class ScrollMenu<T extends ScrollMenu<T>> extends IAMenu<T> {

    protected final List<MenuSlot> contentItems = new ArrayList<>();
    protected int scrollOffset;
    protected int viewportStartRow;
    protected int viewportEndRow;
    protected int viewportStartCol;
    protected int viewportEndCol = 8;
    protected int[] viewportSlots = new int[0];
    protected int scrollUpSlot = -1;
    protected int scrollDownSlot = -1;
    protected ItemStack scrollUpItem;
    protected ItemStack scrollDownItem;
    protected BiConsumer<Player, Integer> onScroll;

    protected ScrollMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
        this.viewportEndRow = rows - 1;
        rebuildViewport();
    }

    @NotNull
    public T viewport(int startRow, int endRow, int startCol, int endCol) {
        this.viewportStartRow = Math.max(0, startRow);
        this.viewportEndRow = Math.min(rows - 1, endRow);
        this.viewportStartCol = Math.max(0, startCol);
        this.viewportEndCol = Math.min(8, endCol);
        rebuildViewport();
        return self();
    }

    @NotNull
    public T items(@NotNull List<MenuSlot> items) {
        contentItems.clear();
        contentItems.addAll(items);
        return self();
    }

    @NotNull
    public <E> T items(@NotNull List<E> items, @NotNull Function<E, MenuSlot> renderer) {
        contentItems.clear();
        for (E item : items) {
            contentItems.add(renderer.apply(item));
        }
        return self();
    }

    @NotNull
    public T addItem(@NotNull MenuSlot item) {
        contentItems.add(item);
        return self();
    }

    @NotNull
    public T supply(@NotNull List<MenuSlot> items) {
        items(items);
        if (inventory != null) {
            refresh();
        }
        return self();
    }

    @NotNull
    public T scrollUpButton(int slot, @NotNull ItemStack item) {
        this.scrollUpSlot = slot;
        this.scrollUpItem = item;
        return self();
    }

    @NotNull
    public T scrollDownButton(int slot, @NotNull ItemStack item) {
        this.scrollDownSlot = slot;
        this.scrollDownItem = item;
        return self();
    }

    @NotNull
    public T onScroll(@NotNull BiConsumer<Player, Integer> callback) {
        this.onScroll = callback;
        return self();
    }

    protected int getViewportWidth() {
        return Viewport.width(viewportStartCol, viewportEndCol);
    }

    protected int getViewportHeight() {
        return Viewport.height(viewportStartRow, viewportEndRow);
    }

    @NotNull
    protected int[] getViewportSlots() {
        return viewportSlots;
    }

    private void rebuildViewport() {
        this.viewportSlots = Viewport.slots(viewportStartRow, viewportEndRow, viewportStartCol, viewportEndCol);
    }

    public abstract int getMaxOffset();

    public void scroll(int delta) {
        int max = getMaxOffset();
        int next = Viewport.clampOffset(scrollOffset + delta, max);
        if (next != scrollOffset) {
            scrollOffset = next;
            refresh();
            if (onScroll != null && viewer != null) {
                onScroll.accept(viewer, scrollOffset);
            }
        }
    }

    public void scrollUp() {
        scroll(-1);
    }

    public void scrollDown() {
        scroll(1);
    }

    public int getScrollOffset() {
        return scrollOffset;
    }

    protected void placeScrollButtons() {
        if (scrollUpSlot >= 0 && scrollUpItem != null) {
            slot(scrollUpSlot, MenuSlot.of(scrollUpItem).onClick(ctx -> {
                if (scrollOffset > 0) {
                    scrollUp();
                }
            }));
        }
        if (scrollDownSlot >= 0 && scrollDownItem != null) {
            slot(scrollDownSlot, MenuSlot.of(scrollDownItem).onClick(ctx -> {
                if (scrollOffset < getMaxOffset()) {
                    scrollDown();
                }
            }));
        }
    }

    protected void clearViewport() {
        for (int slot : viewportSlots) {
            clearButton(slot);
        }
    }
}
