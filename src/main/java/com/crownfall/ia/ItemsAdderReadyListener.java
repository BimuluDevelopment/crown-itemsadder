package com.crownfall.ia;

import com.crownfall.ia.glyph.IAGlyph;
import com.crownfall.ia.util.IAUtil;
import com.crownfall.ia.util.TextUtil;
import dev.lone.itemsadder.api.Events.ItemsAdderLoadDataEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Drops ItemsAdder caches when the plugin reloads its data pack.
 */
final class ItemsAdderReadyListener implements Listener {

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLoad(ItemsAdderLoadDataEvent event) {
        IAUtil.invalidateCache();
        IAGlyph.invalidateCache();
        TextUtil.invalidateCache();
    }
}
