package com.crownfall.ia.menu.type;

import com.crownfall.ia.item.IAItemBuilder;
import com.crownfall.ia.layout.Slots;
import com.crownfall.ia.menu.IAMenu;
import com.crownfall.ia.menu.slot.MenuSlot;
import com.crownfall.ia.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Accept / deny prompt. Closing the inventory without accepting is treated as deny.
 * Look-and-feel is overridable via the fluent setters or by subclassing.
 */
public class ConfirmMenu extends IAMenu<ConfirmMenu> {

    private int[] acceptSlots = {Slots.at(1, 1), Slots.at(1, 2)};
    private int[] denySlots = {Slots.at(1, 6), Slots.at(1, 7)};
    private int previewSlot = Slots.centre(1);

    private ItemStack acceptItem;
    private ItemStack denyItem;
    private ItemStack previewItem;
    private Consumer<Player> onAccept;
    private Consumer<Player> onDeny;
    private String[] infoLines;
    private boolean decided;

    protected ConfirmMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        super(plugin, rows, iaGuiId);
        this.acceptItem = defaultAccept();
        this.denyItem = defaultDeny();
    }

    @NotNull
    public static ConfirmMenu create(@NotNull Plugin plugin, int rows, @NotNull String iaGuiId) {
        return new ConfirmMenu(plugin, rows, iaGuiId);
    }

    @NotNull
    public static ConfirmMenu create(@NotNull Plugin plugin, int rows) {
        return new ConfirmMenu(plugin, rows, null);
    }

    @NotNull
    public static ConfirmMenu create(@NotNull Plugin plugin, @NotNull String iaGuiId) {
        return create(plugin, 3, iaGuiId);
    }

    @NotNull
    public static ConfirmMenu create(@NotNull Plugin plugin) {
        return create(plugin, 3);
    }

    @NotNull
    public ConfirmMenu acceptItem(@NotNull ItemStack item) {
        this.acceptItem = item;
        return this;
    }

    @NotNull
    public ConfirmMenu denyItem(@NotNull ItemStack item) {
        this.denyItem = item;
        return this;
    }

    @NotNull
    public ConfirmMenu acceptSlots(int... slots) {
        this.acceptSlots = slots;
        return this;
    }

    @NotNull
    public ConfirmMenu denySlots(int... slots) {
        this.denySlots = slots;
        return this;
    }

    @NotNull
    public ConfirmMenu previewItem(int slot, @NotNull ItemStack item) {
        this.previewSlot = slot;
        this.previewItem = item;
        return this;
    }

    @NotNull
    public ConfirmMenu previewItem(@NotNull ItemStack item) {
        this.previewItem = item;
        return this;
    }

    @NotNull
    public ConfirmMenu infoLines(@NotNull String... lines) {
        this.infoLines = lines;
        return this;
    }

    @NotNull
    public ConfirmMenu onAccept(@NotNull Consumer<Player> callback) {
        this.onAccept = callback;
        return this;
    }

    @NotNull
    public ConfirmMenu onDeny(@NotNull Consumer<Player> callback) {
        this.onDeny = callback;
        return this;
    }

    @Override
    protected void populate(@NotNull Player player) {
        super.populate(player);
        decided = false;

        MenuSlot accept = MenuSlot.of(acceptItem).onClick(ctx -> {
            decided = true;
            ctx.close();
            if (onAccept != null) {
                onAccept.accept(ctx.getPlayer());
            }
        });
        for (int slot : acceptSlots) {
            slot(slot, accept);
        }

        MenuSlot deny = MenuSlot.of(denyItem).onClick(ctx -> {
            decided = true;
            ctx.close();
            if (onDeny != null) {
                onDeny.accept(ctx.getPlayer());
            }
        });
        for (int slot : denySlots) {
            slot(slot, deny);
        }

        if (previewItem != null) {
            slot(previewSlot, decoratePreview(player, previewItem.clone()));
        }
    }

    @Override
    public void handleClose(org.bukkit.event.inventory.InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        boolean shouldDeny = !decided && onDeny != null;
        decided = true;
        super.handleClose(event);
        if (shouldDeny) {
            onDeny.accept(player);
        }
    }

    @NotNull
    protected ItemStack decoratePreview(@NotNull Player player, @NotNull ItemStack preview) {
        if (infoLines == null || infoLines.length == 0) {
            return preview;
        }
        var meta = preview.getItemMeta();
        if (meta == null) {
            return preview;
        }
        List<net.kyori.adventure.text.Component> lore = meta.lore();
        if (lore == null) {
            lore = new ArrayList<>();
        } else {
            lore = new ArrayList<>(lore);
        }
        for (String line : infoLines) {
            lore.add(TextUtil.parse(player, line));
        }
        meta.lore(lore);
        preview.setItemMeta(meta);
        return preview;
    }

    @NotNull
    protected ItemStack defaultAccept() {
        return IAItemBuilder.vanilla(Material.LIME_CONCRETE)
                .name("<green><bold>Confirm")
                .build();
    }

    @NotNull
    protected ItemStack defaultDeny() {
        return IAItemBuilder.vanilla(Material.RED_CONCRETE)
                .name("<red><bold>Cancel")
                .build();
    }
}
