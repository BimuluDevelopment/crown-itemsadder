package com.crownfall.ia.menu.type;

import com.crownfall.ia.layout.Pagination;
import com.crownfall.ia.layout.Slots;
import com.crownfall.ia.menu.ClickContext;
import com.crownfall.ia.menu.IAMenu;
import com.crownfall.ia.menu.slot.MenuSlot;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Paged list menu. The item list is a snapshot — flipping a page never re-queries a database.
 * Load asynchronously and call {@link #items(List)} / {@link #supply(List)} from the callback.
 */
public class PaginatedMenu extends IAMenu<PaginatedMenu> {

    private int[] contentSlots = new int[0];
    private final ArrayList<MenuSlot> contentItems = new ArrayList<>();
    private int currentPage;

    private int prevSlot = -1;
    private int nextSlot = -1;
    private int pageIndicatorSlot = -1;
    private ItemStack prevItem;
    private ItemStack nextItem;
    private BiFunction<Integer, Integer, ItemStack> pageIndicatorFactory;
    private BiConsumer<Player, Integer> onPageChange;

    protected PaginatedMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
    }

    @NotNull
    public static PaginatedMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new PaginatedMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static PaginatedMenu create(@NotNull Plugin plugin, int rows) {
        return new PaginatedMenu(plugin, rows, null);
    }

    @NotNull
    public PaginatedMenu contentSlots(int... slots) {
        this.contentSlots = slots.clone();
        return this;
    }

    @NotNull
    public PaginatedMenu contentSlotRange(int from, int to) {
        this.contentSlots = Slots.range(from, to);
        return this;
    }

    /** Default content area: the inner rectangle of a 3+ row chest. */
    @NotNull
    public PaginatedMenu innerContent() {
        this.contentSlots = Slots.inner(rows);
        return this;
    }

    @NotNull
    public PaginatedMenu items(@NotNull List<MenuSlot> items) {
        contentItems.clear();
        contentItems.addAll(items);
        return this;
    }

    @NotNull
    public <E> PaginatedMenu items(@NotNull List<E> items, @NotNull Function<E, MenuSlot> renderer) {
        contentItems.clear();
        contentItems.ensureCapacity(items.size());
        for (E item : items) {
            contentItems.add(renderer.apply(item));
        }
        return this;
    }

    @NotNull
    public PaginatedMenu addItem(@NotNull MenuSlot item) {
        contentItems.add(item);
        return this;
    }

    @NotNull
    public PaginatedMenu addItem(@NotNull ItemStack item, @NotNull Consumer<ClickContext> onClick) {
        contentItems.add(MenuSlot.of(item).onClick(onClick));
        return this;
    }

    /** Replace the snapshot from an async load and repaint. */
    @NotNull
    public PaginatedMenu supply(@NotNull List<MenuSlot> items) {
        items(items);
        if (inventory != null) {
            refresh();
        }
        return this;
    }

    @NotNull
    public PaginatedMenu previousButton(int slot, @NotNull ItemStack item) {
        this.prevSlot = slot;
        this.prevItem = item;
        return this;
    }

    @NotNull
    public PaginatedMenu nextButton(int slot, @NotNull ItemStack item) {
        this.nextSlot = slot;
        this.nextItem = item;
        return this;
    }

    @NotNull
    public PaginatedMenu pageIndicator(int slot, @NotNull BiFunction<Integer, Integer, ItemStack> factory) {
        this.pageIndicatorSlot = slot;
        this.pageIndicatorFactory = factory;
        return this;
    }

    @NotNull
    public PaginatedMenu pageIndicator(int slot, @NotNull ItemStack item) {
        return pageIndicator(slot, (page, max) -> {
            ItemStack clone = item.clone();
            clone.setAmount(Math.max(1, Math.min(64, page)));
            return clone;
        });
    }

    @NotNull
    public PaginatedMenu onPageChange(@NotNull BiConsumer<Player, Integer> callback) {
        this.onPageChange = callback;
        return this;
    }

    @NotNull
    public PaginatedMenu startPage(int page) {
        this.currentPage = Math.max(0, page);
        return this;
    }

    public int getMaxPage() {
        return Pagination.maxPage(contentItems.size(), Math.max(1, contentSlots.length));
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getItemsPerPage() {
        return contentSlots.length;
    }

    public int pageCount() {
        return Pagination.pageCount(contentItems.size(), Math.max(1, contentSlots.length));
    }

    public void nextPage() {
        if (currentPage < getMaxPage()) {
            currentPage++;
            refresh();
            firePageChange();
        }
    }

    public void previousPage() {
        if (currentPage > 0) {
            currentPage--;
            refresh();
            firePageChange();
        }
    }

    public void goToPage(int page) {
        int target = Pagination.clampPage(page, contentItems.size(), Math.max(1, contentSlots.length));
        if (target != currentPage) {
            currentPage = target;
            refresh();
            firePageChange();
        }
    }

    private void firePageChange() {
        if (onPageChange != null && viewer != null) {
            onPageChange.accept(viewer, currentPage);
        }
    }

    @Override
    protected void populate(@NotNull Player player) {
        super.populate(player);
        if (contentSlots.length == 0) {
            contentSlots = rows >= 3 ? Slots.inner(rows) : Slots.all(rows);
        }
        currentPage = Pagination.clampPage(currentPage, contentItems.size(), contentSlots.length);

        for (int slot : contentSlots) {
            clearButton(slot);
        }

        int start = Pagination.startIndex(currentPage, contentSlots.length);
        for (int i = 0; i < contentSlots.length; i++) {
            int index = start + i;
            if (index >= contentItems.size()) {
                break;
            }
            slot(contentSlots[i], contentItems.get(index));
        }

        if (prevSlot >= 0 && prevItem != null && currentPage > 0) {
            slot(prevSlot, MenuSlot.of(prevItem).onClick(ctx -> previousPage()));
        }
        if (nextSlot >= 0 && nextItem != null && currentPage < getMaxPage()) {
            slot(nextSlot, MenuSlot.of(nextItem).onClick(ctx -> nextPage()));
        }
        if (pageIndicatorSlot >= 0 && pageIndicatorFactory != null) {
            slot(pageIndicatorSlot, pageIndicatorFactory.apply(currentPage + 1, getMaxPage() + 1));
        }
    }

    @NotNull
    public List<MenuSlot> getCurrentPageItems() {
        int start = Pagination.startIndex(currentPage, Math.max(1, contentSlots.length));
        int end = Math.min(start + contentSlots.length, contentItems.size());
        if (start >= contentItems.size()) {
            return List.of();
        }
        return Collections.unmodifiableList(contentItems.subList(start, end));
    }
}
