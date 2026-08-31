package com.crownfall.ia.util;

import dev.lone.itemsadder.api.CustomStack;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached ItemsAdder lookups. {@code CustomStack.getInstance} is not cheap; menus that paint
 * sixty icons on every open would otherwise hit it sixty times per player.
 */
public final class IAUtil {

    private static final ConcurrentHashMap<String, ItemStack> STACK_CACHE = new ConcurrentHashMap<>();
    private static Boolean itemsAdderPresent;

    private IAUtil() {
    }

    public static boolean itemsAdderPresent() {
        Boolean cached = itemsAdderPresent;
        if (cached != null) {
            return cached;
        }
        try {
            itemsAdderPresent = Bukkit.getPluginManager().getPlugin("ItemsAdder") != null;
        } catch (Throwable ignored) {
            itemsAdderPresent = false;
        }
        return itemsAdderPresent;
    }

    public static boolean isEmpty(@Nullable ItemStack stack) {
        return stack == null || stack.getType() == Material.AIR || stack.getAmount() <= 0;
    }

    @NotNull
    public static Optional<CustomStack> getCustomStack(@NotNull String namespacedId) {
        if (!itemsAdderPresent()) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(CustomStack.getInstance(namespacedId));
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    @NotNull
    public static Optional<CustomStack> getCustomStack(@NotNull ItemStack itemStack) {
        if (!itemsAdderPresent() || isEmpty(itemStack)) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(CustomStack.byItemStack(itemStack));
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    public static boolean isCustomItem(@Nullable ItemStack itemStack) {
        return itemStack != null && getCustomStack(itemStack).isPresent();
    }

    @NotNull
    public static Optional<String> getNamespacedId(@NotNull ItemStack itemStack) {
        return getCustomStack(itemStack).map(CustomStack::getNamespacedID);
    }

    /**
     * Returns a clone of the cached template for {@code namespacedId}, or empty if missing.
     */
    @NotNull
    public static Optional<ItemStack> getItemStack(@NotNull String namespacedId) {
        return getItemStack(namespacedId, 1);
    }

    @NotNull
    public static Optional<ItemStack> getItemStack(@NotNull String namespacedId, int amount) {
        ItemStack template = STACK_CACHE.get(namespacedId);
        if (template == null) {
            Optional<CustomStack> custom = getCustomStack(namespacedId);
            if (custom.isEmpty()) {
                return Optional.empty();
            }
            template = custom.get().getItemStack();
            STACK_CACHE.put(namespacedId, template);
        }
        ItemStack clone = template.clone();
        clone.setAmount(Math.max(1, amount));
        return Optional.of(clone);
    }

    /** Drops every cached template. Call when ItemsAdder reloads its data. */
    public static void invalidateCache() {
        STACK_CACHE.clear();
        itemsAdderPresent = null;
    }
}
