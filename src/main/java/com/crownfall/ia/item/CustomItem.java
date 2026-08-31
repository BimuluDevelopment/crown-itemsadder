package com.crownfall.ia.item;

import com.crownfall.ia.item.action.ActionTrigger;
import com.crownfall.ia.item.action.CooldownAction;
import com.crownfall.ia.item.action.ItemAction;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * A registered custom item identified by an ItemsAdder namespaced id (or an extra PDC tag)
 * plus the actions that fire when a player uses it.
 */
public final class CustomItem {

    private final String identifier;
    private final Map<ActionTrigger, List<ItemAction>> actions = new EnumMap<>(ActionTrigger.class);
    private final Map<ActionTrigger, Long> tickIntervals = new EnumMap<>(ActionTrigger.class);
    private final Set<ActionTrigger> triggerSet = EnumSet.noneOf(ActionTrigger.class);

    private NamespacedKey pdcKey;
    private String pdcValue;

    private CustomItem(@NotNull String identifier) {
        this.identifier = identifier;
    }

    @NotNull
    public static CustomItem create(@NotNull String iaNamespacedId) {
        return new CustomItem(iaNamespacedId);
    }

    @NotNull
    public static CustomItem createWithPDC(@NotNull String identifier, @NotNull NamespacedKey key,
                                           @NotNull String value) {
        CustomItem item = new CustomItem(identifier);
        item.pdcKey = key;
        item.pdcValue = value;
        return item;
    }

    @NotNull
    public CustomItem onAction(@NotNull ActionTrigger trigger, @NotNull ItemAction action) {
        this.actions.computeIfAbsent(trigger, ignored -> new ArrayList<>()).add(action);
        this.triggerSet.add(trigger);
        return this;
    }

    /**
     * Wraps the last action registered on {@code trigger} in a cooldown.
     */
    @NotNull
    public CustomItem withCooldown(@NotNull ActionTrigger trigger, long cooldownMs,
                                   @Nullable String cooldownMessage) {
        List<ItemAction> triggerActions = this.actions.get(trigger);
        if (triggerActions != null && !triggerActions.isEmpty()) {
            int last = triggerActions.size() - 1;
            triggerActions.set(last, new CooldownAction(triggerActions.get(last), cooldownMs, cooldownMessage));
        }
        return this;
    }

    @NotNull
    public CustomItem tickInterval(@NotNull ActionTrigger trigger, long ticks) {
        this.tickIntervals.put(trigger, Math.max(1L, ticks));
        return this;
    }

    public void fireActions(@NotNull ActionTrigger trigger, @NotNull Player player,
                            @NotNull ItemStack item, @Nullable Event event) {
        List<ItemAction> triggerActions = actions.get(trigger);
        if (triggerActions == null) {
            return;
        }
        for (ItemAction action : triggerActions) {
            if (action.canExecute(player, item)) {
                action.execute(player, item, event);
            }
        }
    }

    public boolean hasActions(@NotNull ActionTrigger trigger) {
        return triggerSet.contains(trigger);
    }

    public boolean matches(@NotNull ItemStack itemStack) {
        Optional<String> iaId = IAUtil.getNamespacedId(itemStack);
        if (iaId.isPresent() && iaId.get().equals(identifier)) {
            return true;
        }
        if (pdcKey == null || pdcValue == null) {
            return false;
        }
        var meta = itemStack.getItemMeta();
        if (meta == null) {
            return false;
        }
        String value = meta.getPersistentDataContainer().get(pdcKey, PersistentDataType.STRING);
        return pdcValue.equals(value);
    }

    @NotNull
    public CustomItem register(@NotNull ItemRegistry registry) {
        registry.register(this);
        return this;
    }

    @NotNull
    public String getIdentifier() {
        return identifier;
    }

    @NotNull
    public Map<ActionTrigger, List<ItemAction>> getActions() {
        return Collections.unmodifiableMap(actions);
    }

    public long getTickInterval(@NotNull ActionTrigger trigger) {
        return tickIntervals.getOrDefault(trigger, 20L);
    }

    @Nullable
    public NamespacedKey getPdcKey() {
        return pdcKey;
    }

    @Nullable
    public String getPdcValue() {
        return pdcValue;
    }

    boolean hasPdcMatch() {
        return pdcKey != null;
    }
}
