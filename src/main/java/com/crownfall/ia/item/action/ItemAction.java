package com.crownfall.ia.item.action;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@FunctionalInterface
public interface ItemAction {

    void execute(@NotNull Player player, @NotNull ItemStack item, @Nullable Event event);

    default boolean canExecute(@NotNull Player player, @NotNull ItemStack item) {
        return true;
    }
}
