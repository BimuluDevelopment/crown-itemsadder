package com.crownfall.ia.menu.type;

import com.crownfall.ia.menu.IAMenu;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A static layout menu. Ideal for hubs, settings, and fixed GUIs.
 */
public class SimpleMenu extends IAMenu<SimpleMenu> {

    protected SimpleMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
    }

    @NotNull
    public static SimpleMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new SimpleMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static SimpleMenu create(@NotNull Plugin plugin, int rows) {
        return new SimpleMenu(plugin, rows, null);
    }
}
