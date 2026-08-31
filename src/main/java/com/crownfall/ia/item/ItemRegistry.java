package com.crownfall.ia.item;

import com.crownfall.ia.item.action.ActionTrigger;
import com.crownfall.ia.item.action.CooldownAction;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * O(1) lookup by ItemsAdder namespaced id. Linear scan is reserved for the rare PDC-identified
 * items, of which a plugin typically registers few.
 */
public final class ItemRegistry {

    private final Map<String, CustomItem> byIdentifier = new ConcurrentHashMap<>();
    private final List<CustomItem> pdcItems = new ArrayList<>();
    private final Map<ActionTrigger, List<CustomItem>> byTrigger = new EnumMap<>(ActionTrigger.class);
    private final Set<ActionTrigger> presentTriggers = EnumSet.noneOf(ActionTrigger.class);

    public synchronized void register(@NotNull CustomItem item) {
        CustomItem previous = byIdentifier.put(item.getIdentifier(), item);
        if (previous != null && previous.hasPdcMatch()) {
            pdcItems.remove(previous);
        }
        if (item.hasPdcMatch()) {
            pdcItems.add(item);
        }
        rebuildTriggers();
    }

    public synchronized void unregister(@NotNull String identifier) {
        CustomItem removed = byIdentifier.remove(identifier);
        if (removed != null && removed.hasPdcMatch()) {
            pdcItems.remove(removed);
        }
        rebuildTriggers();
    }

    @Nullable
    public CustomItem get(@NotNull String identifier) {
        return byIdentifier.get(identifier);
    }

    /**
     * Resolve the custom item for a stack. Uses the ItemsAdder id as a hash lookup; only falls
     * through to PDC matching when no namespaced id is present.
     */
    @Nullable
    public CustomItem find(@NotNull ItemStack itemStack) {
        if (IAUtil.isEmpty(itemStack) || byIdentifier.isEmpty()) {
            return null;
        }
        var iaId = IAUtil.getNamespacedId(itemStack);
        if (iaId.isPresent()) {
            CustomItem byId = byIdentifier.get(iaId.get());
            if (byId != null) {
                return byId;
            }
        }
        for (CustomItem item : pdcItems) {
            if (item.matches(itemStack)) {
                return item;
            }
        }
        return null;
    }

    public boolean hasTrigger(@NotNull ActionTrigger trigger) {
        return presentTriggers.contains(trigger);
    }

    @NotNull
    public Collection<CustomItem> getWithTrigger(@NotNull ActionTrigger trigger) {
        List<CustomItem> items = byTrigger.get(trigger);
        return items == null ? List.of() : Collections.unmodifiableList(items);
    }

    @NotNull
    public Collection<CustomItem> getAll() {
        return Collections.unmodifiableCollection(byIdentifier.values());
    }

    public boolean isRegistered(@NotNull String identifier) {
        return byIdentifier.containsKey(identifier);
    }

    public int size() {
        return byIdentifier.size();
    }

    public synchronized void clear() {
        byIdentifier.clear();
        pdcItems.clear();
        byTrigger.clear();
        presentTriggers.clear();
    }

    public void clearCooldowns(@NotNull UUID uuid) {
        for (CustomItem item : byIdentifier.values()) {
            for (var actions : item.getActions().values()) {
                for (var action : actions) {
                    if (action instanceof CooldownAction cooldown) {
                        cooldown.clear(uuid);
                    }
                }
            }
        }
    }

    private void rebuildTriggers() {
        byTrigger.clear();
        presentTriggers.clear();
        for (CustomItem item : byIdentifier.values()) {
            for (ActionTrigger trigger : ActionTrigger.values()) {
                if (item.hasActions(trigger)) {
                    byTrigger.computeIfAbsent(trigger, ignored -> new ArrayList<>()).add(item);
                    presentTriggers.add(trigger);
                }
            }
        }
    }
}
