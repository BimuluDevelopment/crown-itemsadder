package com.crownfall.ia.item.armor;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registered armour sets. Bonuses are applied from the shared item ticker, not a per-set task.
 */
public final class ArmorSetRegistry {

    private final Map<String, ArmorSet> sets = new ConcurrentHashMap<>();

    public void register(@NotNull ArmorSet set) {
        sets.put(set.getSetId(), set);
    }

    public void unregister(@NotNull String setId) {
        sets.remove(setId);
    }

    @Nullable
    public ArmorSet get(@NotNull String setId) {
        return sets.get(setId);
    }

    @NotNull
    public Collection<ArmorSet> getAll() {
        return Collections.unmodifiableCollection(sets.values());
    }

    public boolean isEmpty() {
        return sets.isEmpty();
    }

    public void applyAll(@NotNull Player player) {
        for (ArmorSet set : sets.values()) {
            if (set.hasBonuses()) {
                set.applyBonuses(player);
            }
        }
    }

    public void clear() {
        sets.clear();
    }
}
