package com.crownfall.ia.item.armor;

import com.crownfall.ia.item.CustomItem;
import com.crownfall.ia.item.ItemRegistry;
import com.crownfall.ia.item.action.ActionTrigger;
import com.crownfall.ia.schedule.MenuScheduler;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Detects armour equip / unequip by comparing a snapshot one tick later.
 * Snapshots are identity-plus-{@code isSimilar}, not a full clone of every piece on every click.
 */
public final class ArmorListener implements Listener {

    private final ItemRegistry registry;
    private final MenuScheduler scheduler;
    private final Map<UUID, ItemStack[]> armorCache = new ConcurrentHashMap<>();

    public ArmorListener(@NotNull ItemRegistry registry, @NotNull MenuScheduler scheduler) {
        this.registry = registry;
        this.scheduler = scheduler;
    }

    public void forget(@NotNull UUID uuid) {
        armorCache.remove(uuid);
    }

    private ItemStack[] snapshot(@NotNull Player player) {
        ItemStack[] armor = player.getInventory().getArmorContents();
        ItemStack[] copy = new ItemStack[armor.length];
        for (int i = 0; i < armor.length; i++) {
            copy[i] = IAUtil.isEmpty(armor[i]) ? null : armor[i].clone();
        }
        return copy;
    }

    private void checkArmorChange(@NotNull Player player) {
        if (!registry.hasTrigger(ActionTrigger.ARMOR_EQUIP)
                && !registry.hasTrigger(ActionTrigger.ARMOR_UNEQUIP)) {
            return;
        }
        scheduler.syncLater(() -> {
            if (!player.isOnline()) {
                return;
            }
            ItemStack[] oldArmor = armorCache.get(player.getUniqueId());
            ItemStack[] newArmor = snapshot(player);
            if (oldArmor == null) {
                armorCache.put(player.getUniqueId(), newArmor);
                return;
            }
            for (int i = 0; i < 4; i++) {
                ItemStack oldPiece = i < oldArmor.length ? oldArmor[i] : null;
                ItemStack newPiece = i < newArmor.length ? newArmor[i] : null;
                boolean oldEmpty = IAUtil.isEmpty(oldPiece);
                boolean newEmpty = IAUtil.isEmpty(newPiece);
                if (!oldEmpty && (newEmpty || !similar(oldPiece, newPiece))) {
                    fire(ActionTrigger.ARMOR_UNEQUIP, player, oldPiece);
                }
                if (!newEmpty && (oldEmpty || !similar(newPiece, oldPiece))) {
                    fire(ActionTrigger.ARMOR_EQUIP, player, newPiece);
                }
            }
            armorCache.put(player.getUniqueId(), newArmor);
        }, 1L);
    }

    private void fire(@NotNull ActionTrigger trigger, @NotNull Player player, @Nullable ItemStack piece) {
        if (piece == null) {
            return;
        }
        CustomItem customItem = registry.find(piece);
        if (customItem != null) {
            customItem.fireActions(trigger, player, piece, null);
        }
    }

    private static boolean similar(@Nullable ItemStack a, @Nullable ItemStack b) {
        if (a == b) {
            return true;
        }
        if (IAUtil.isEmpty(a) || IAUtil.isEmpty(b)) {
            return IAUtil.isEmpty(a) == IAUtil.isEmpty(b);
        }
        return a.isSimilar(b);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getSlotType() == InventoryType.SlotType.ARMOR
                || event.isShiftClick()
                || event.getClick().isKeyboardClick()) {
            checkArmorChange(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(@NotNull PlayerInteractEvent event) {
        ItemStack item = event.getItem();
        if (item == null || !event.getAction().isRightClick()) {
            return;
        }
        String type = item.getType().name();
        if (type.contains("HELMET") || type.contains("CHESTPLATE")
                || type.contains("LEGGINGS") || type.contains("BOOTS")
                || type.contains("ELYTRA") || type.equals("CARVED_PUMPKIN")
                || type.contains("HEAD") || type.contains("SKULL")) {
            checkArmorChange(event.getPlayer());
        }
    }

    @EventHandler
    public void onJoin(@NotNull PlayerJoinEvent event) {
        armorCache.put(event.getPlayer().getUniqueId(), snapshot(event.getPlayer()));
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        armorCache.remove(event.getPlayer().getUniqueId());
    }
}
