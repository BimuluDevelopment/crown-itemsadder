package com.crownfall.ia.menu.type;

import com.crownfall.ia.layout.Viewport;
import com.crownfall.ia.menu.slot.MenuSlot;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Content scrolls horizontally. Items fill columns top-to-bottom, then wrap right.
 */
public class HorizontalScrollMenu extends ScrollMenu<HorizontalScrollMenu> {

    protected HorizontalScrollMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
    }

    @NotNull
    public static HorizontalScrollMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new HorizontalScrollMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static HorizontalScrollMenu create(@NotNull Plugin plugin, int rows) {
        return new HorizontalScrollMenu(plugin, rows, null);
    }

    @Override
    public int getMaxOffset() {
        return Viewport.maxHorizontalOffset(contentItems.size(), getViewportHeight(), getViewportWidth());
    }

    public void scrollLeft() {
        scrollUp();
    }

    public void scrollRight() {
        scrollDown();
    }

    @Override
    protected void populate(@NotNull Player player) {
        super.populate(player);
        scrollOffset = Viewport.clampOffset(scrollOffset, getMaxOffset());
        clearViewport();

        int height = getViewportHeight();
        int width = getViewportWidth();
        int count = contentItems.size();
        for (int colOffset = 0; colOffset < width; colOffset++) {
            for (int rowOffset = 0; rowOffset < height; rowOffset++) {
                int index = Viewport.horizontalContentIndex(scrollOffset, height, rowOffset, colOffset, count);
                if (index < 0) {
                    continue;
                }
                int slot = (viewportStartRow + rowOffset) * 9 + (viewportStartCol + colOffset);
                slot(slot, contentItems.get(index));
            }
        }
        placeScrollButtons();
    }
}
