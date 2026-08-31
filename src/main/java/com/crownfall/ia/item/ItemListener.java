package com.crownfall.ia.item;

import com.crownfall.ia.IASettings;
import com.crownfall.ia.item.action.ActionTrigger;
import com.crownfall.ia.item.armor.ArmorSetRegistry;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Routes Bukkit events to registered {@link CustomItem} actions.
 *
 * <p>Inventory and armour ticks are <em>not</em> a BukkitRunnable per item. A single shared ticker
 * (owned by {@link com.crownfall.ia.IAApi}) visits a slice of online players each tick, and only
 * when something is actually registered for those triggers.</p>
 */
public final class ItemListener implements Listener {

    private final Plugin plugin;
    private final ItemRegistry registry;
    private final ArmorSetRegistry armorSets;
    private final IASettings settings;

    private long tickCount;
    private int playerCursor;

    public ItemListener(@NotNull Plugin plugin, @NotNull ItemRegistry registry,
                        @NotNull ArmorSetRegistry armorSets, @NotNull IASettings settings) {
        this.plugin = plugin;
        this.registry = registry;
        this.armorSets = armorSets;
        this.settings = settings;
    }

    /**
     * Called by the shared ticker. Staggers players so a 1000-player box is not fully scanned
     * every server tick.
     */
    public void tick() {
        tickCount++;
        boolean inventory = registry.hasTrigger(ActionTrigger.INVENTORY_TICK);
        boolean armor = registry.hasTrigger(ActionTrigger.ARMOR_TICK);
        boolean sets = !armorSets.isEmpty();
        if (!inventory && !armor && !sets) {
            return;
        }
        List<? extends Player> online = List.copyOf(plugin.getServer().getOnlinePlayers());
        if (online.isEmpty()) {
            return;
        }
        int slice = Math.min(settings.itemTickPlayersPerTick(), online.size());
        for (int i = 0; i < slice; i++) {
            Player player = online.get(playerCursor % online.size());
            playerCursor++;
            if (!player.isOnline()) {
                continue;
            }
            if (inventory) {
                tickInventory(player);
            }
            if (armor) {
                tickArmor(player);
            }
            if (sets) {
                armorSets.applyAll(player);
            }
        }
        if (playerCursor >= online.size()) {
            playerCursor = 0;
        }
    }

    private void tickInventory(@NotNull Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            fireTick(player, item, ActionTrigger.INVENTORY_TICK);
        }
    }

    private void tickArmor(@NotNull Player player) {
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            fireTick(player, armor, ActionTrigger.ARMOR_TICK);
        }
    }

    private void fireTick(@NotNull Player player, @Nullable ItemStack item, @NotNull ActionTrigger trigger) {
        if (IAUtil.isEmpty(item)) {
            return;
        }
        CustomItem customItem = registry.find(item);
        if (customItem == null || !customItem.hasActions(trigger)) {
            return;
        }
        long interval = customItem.getTickInterval(trigger);
        if (interval <= 0L || tickCount % interval != 0L) {
            return;
        }
        customItem.fireActions(trigger, player, item, null);
    }

    private void fireHeld(@NotNull Player player, @Nullable ItemStack item, @NotNull ActionTrigger trigger,
                          @Nullable org.bukkit.event.Event event) {
        if (IAUtil.isEmpty(item)) {
            return;
        }
        CustomItem customItem = registry.find(item);
        if (customItem != null) {
            customItem.fireActions(trigger, player, item, event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(@NotNull PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        ItemStack item = event.getItem();
        if (IAUtil.isEmpty(item)) {
            return;
        }
        ActionTrigger trigger = mapInteract(event);
        if (trigger != null) {
            fireHeld(event.getPlayer(), item, trigger, event);
        }
    }

    @Nullable
    private static ActionTrigger mapInteract(@NotNull PlayerInteractEvent event) {
        Action action = event.getAction();
        boolean shift = event.getPlayer().isSneaking();
        return switch (action) {
            case RIGHT_CLICK_AIR, RIGHT_CLICK_BLOCK ->
                    shift ? ActionTrigger.SHIFT_RIGHT_CLICK : ActionTrigger.RIGHT_CLICK;
            case LEFT_CLICK_AIR, LEFT_CLICK_BLOCK ->
                    shift ? ActionTrigger.SHIFT_LEFT_CLICK : ActionTrigger.LEFT_CLICK;
            default -> null;
        };
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onConsume(@NotNull PlayerItemConsumeEvent event) {
        fireHeld(event.getPlayer(), event.getItem(), ActionTrigger.CONSUME, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrop(@NotNull PlayerDropItemEvent event) {
        fireHeld(event.getPlayer(), event.getItemDrop().getItemStack(), ActionTrigger.DROP, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAttackEntity(@NotNull EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) {
            return;
        }
        fireHeld(player, player.getInventory().getItemInMainHand(), ActionTrigger.ATTACK_ENTITY, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamageTaken(@NotNull EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !registry.hasTrigger(ActionTrigger.DAMAGE_TAKEN)) {
            return;
        }
        fireHeld(player, player.getInventory().getItemInMainHand(), ActionTrigger.DAMAGE_TAKEN, event);
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            fireHeld(player, armor, ActionTrigger.DAMAGE_TAKEN, event);
        }
        if (!settings.damageTakenScansFullInventory()) {
            return;
        }
        for (ItemStack item : player.getInventory().getStorageContents()) {
            fireHeld(player, item, ActionTrigger.DAMAGE_TAKEN, event);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(@NotNull BlockBreakEvent event) {
        fireHeld(event.getPlayer(), event.getPlayer().getInventory().getItemInMainHand(),
                ActionTrigger.BREAK_BLOCK, event);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockPlace(@NotNull BlockPlaceEvent event) {
        fireHeld(event.getPlayer(), event.getItemInHand(), ActionTrigger.PLACE_BLOCK, event);
    }
}
