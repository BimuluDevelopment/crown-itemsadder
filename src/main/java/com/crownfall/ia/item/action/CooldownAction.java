package com.crownfall.ia.item.action;

import com.crownfall.ia.util.TextUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Wraps an action and rejects repeats inside a cooldown window.
 */
public final class CooldownAction implements ItemAction {

    private final ItemAction delegate;
    private final long cooldownMillis;
    private final String cooldownMessage;
    private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();

    public CooldownAction(@NotNull ItemAction delegate, long cooldownMillis, @Nullable String cooldownMessage) {
        this.delegate = delegate;
        this.cooldownMillis = cooldownMillis;
        this.cooldownMessage = cooldownMessage;
    }

    @Override
    public void execute(@NotNull Player player, @NotNull ItemStack item, @Nullable Event event) {
        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long previous = lastUse.get(uuid);
        if (previous != null && now - previous < cooldownMillis) {
            if (cooldownMessage != null) {
                long remaining = (cooldownMillis - (now - previous) + 999L) / 1000L;
                player.sendMessage(TextUtil.parse(player,
                        cooldownMessage.replace("%remaining%", String.valueOf(remaining))));
            }
            return;
        }
        lastUse.put(uuid, now);
        delegate.execute(player, item, event);
    }

    @Override
    public boolean canExecute(@NotNull Player player, @NotNull ItemStack item) {
        return delegate.canExecute(player, item);
    }

    public void clear(@NotNull UUID uuid) {
        lastUse.remove(uuid);
    }

    public void clearAll() {
        lastUse.clear();
    }

    public long remainingMillis(@NotNull UUID uuid) {
        Long previous = lastUse.get(uuid);
        if (previous == null) {
            return 0L;
        }
        return Math.max(0L, cooldownMillis - (System.currentTimeMillis() - previous));
    }
}
