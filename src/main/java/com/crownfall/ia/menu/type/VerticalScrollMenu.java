package com.crownfall.ia.menu.type;

import com.crownfall.ia.layout.Viewport;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Content scrolls vertically. Items fill rows left-to-right, then wrap down.
 */
public class VerticalScrollMenu extends ScrollMenu<VerticalScrollMenu> {

    protected VerticalScrollMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
    }

    @NotNull
    public static VerticalScrollMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new VerticalScrollMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static VerticalScrollMenu create(@NotNull Plugin plugin, int rows) {
        return new VerticalScrollMenu(plugin, rows, null);
    }

    @Override
    public int getMaxOffset() {
        return Viewport.maxVerticalOffset(contentItems.size(), getViewportWidth(), getViewportHeight());
    }

    @Override
    protected void populate(@NotNull Player player) {
        super.populate(player);
        scrollOffset = Viewport.clampOffset(scrollOffset, getMaxOffset());
        clearViewport();

        int width = getViewportWidth();
        int height = getViewportHeight();
        int count = contentItems.size();
        for (int rowOffset = 0; rowOffset < height; rowOffset++) {
            for (int colOffset = 0; colOffset < width; colOffset++) {
                int index = Viewport.verticalContentIndex(scrollOffset, width, rowOffset, colOffset, count);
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
