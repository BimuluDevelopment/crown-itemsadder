package com.crownfall.ia;

import com.crownfall.ia.glyph.GlyphPlaceholder;
import com.crownfall.ia.glyph.GlyphRegistry;
import com.crownfall.ia.item.ItemListener;
import com.crownfall.ia.item.ItemRegistry;
import com.crownfall.ia.item.armor.ArmorListener;
import com.crownfall.ia.item.armor.ArmorSetRegistry;
import com.crownfall.ia.menu.IAMenu;
import com.crownfall.ia.menu.MenuListener;
import com.crownfall.ia.schedule.MenuScheduler;
import com.crownfall.ia.util.IAUtil;
import com.crownfall.ia.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Bootstrap for the ItemsAdder wrapper. Call {@link #init(Plugin)} from {@code onEnable}.
 *
 * <pre>{@code
 * public class MyPlugin extends JavaPlugin {
 *     private IAApi ia;
 *
 *     {@literal @}Override
 *     public void onEnable() {
 *         ia = IAApi.init(this);
 *         ia.glyphs().register("coin", "namespace:coin_icon", "currency");
 *
 *         CustomItem.create("namespace:heal_staff")
 *             .onAction(ActionTrigger.RIGHT_CLICK, (player, item, event) -> {
 *                 player.setHealth(Math.min(player.getHealth() + 4, 20));
 *             })
 *             .register(ia.items());
 *
 *         SimpleMenu.create(this, 3, "namespace:shop_gui")
 *             .title("<gold>Shop")
 *             .slot(13, icon, ctx -> { })
 *             .open(player);
 *     }
 *
 *     {@literal @}Override
 *     public void onDisable() {
 *         if (ia != null) ia.shutdown();
 *     }
 * }
 * }</pre>
 */
public final class IAApi {

    private static volatile IAApi instance;

    private final Plugin plugin;
    private final IASettings settings;
    private final MenuScheduler scheduler;
    private final ItemRegistry itemRegistry;
    private final GlyphRegistry glyphRegistry;
    private final ArmorSetRegistry armorSetRegistry;
    private final ItemListener itemListener;
    private final ArmorListener armorListener;

    private final Map<UUID, IAMenu<?>> open = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastClick = new ConcurrentHashMap<>();
    private final AtomicLong clicksHandled = new AtomicLong();
    private final AtomicLong clicksThrottled = new AtomicLong();

    private Object ticker;

    private IAApi(@NotNull Plugin plugin, @NotNull IASettings settings) {
        this.plugin = plugin;
        this.settings = settings;
        this.scheduler = new MenuScheduler(plugin);
        this.itemRegistry = new ItemRegistry();
        this.glyphRegistry = new GlyphRegistry();
        this.armorSetRegistry = new ArmorSetRegistry();
        this.itemListener = new ItemListener(plugin, itemRegistry, armorSetRegistry, settings);
        this.armorListener = new ArmorListener(itemRegistry, scheduler);
    }

    @NotNull
    public static IAApi init(@NotNull Plugin plugin) {
        return init(plugin, IASettings.defaults());
    }

    @NotNull
    public static IAApi init(@NotNull Plugin plugin, @NotNull IASettings settings) {
        IAApi existing = instance;
        if (existing != null) {
            plugin.getLogger().warning("IAApi is already initialized; reinitializing.");
            existing.shutdown();
        }
        IAApi api = new IAApi(plugin, settings);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), plugin);
        Bukkit.getPluginManager().registerEvents(api.itemListener, plugin);
        Bukkit.getPluginManager().registerEvents(api.armorListener, plugin);
        if (IAUtil.itemsAdderPresent()) {
            Bukkit.getPluginManager().registerEvents(new ItemsAdderReadyListener(), plugin);
        }
        if (TextUtil.isPapiEnabled()) {
            new GlyphPlaceholder(plugin, api.glyphRegistry).register();
            plugin.getLogger().info("[IAApi] PlaceholderAPI expansion registered (%ia_glyph_<alias>%).");
        }
        api.ticker = api.scheduler.syncTimer(api::tick, settings.animationIntervalTicks(),
                settings.animationIntervalTicks());
        instance = api;
        plugin.getLogger().info("[IAApi] Initialized.");
        return api;
    }

    @NotNull
    public static IAApi get() {
        IAApi api = instance;
        if (api == null) {
            throw new IllegalStateException("IAApi has not been initialized. Call IAApi.init(plugin) first.");
        }
        return api;
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    public static void ifPresent(@NotNull Consumer<IAApi> consumer) {
        IAApi api = instance;
        if (api != null) {
            consumer.accept(api);
        }
    }

    public void shutdown() {
        scheduler.cancel(ticker);
        ticker = null;
        for (UUID uuid : Map.copyOf(open).keySet()) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) {
                player.closeInventory();
            }
        }
        open.clear();
        lastClick.clear();
        itemRegistry.clear();
        glyphRegistry.clear();
        armorSetRegistry.clear();
        plugin.getLogger().info("[IAApi] Shutdown complete.");
        if (instance == this) {
            instance = null;
        }
    }

    @NotNull
    public ItemRegistry items() {
        return itemRegistry;
    }

    @NotNull
    public GlyphRegistry glyphs() {
        return glyphRegistry;
    }

    @NotNull
    public ArmorSetRegistry armorSets() {
        return armorSetRegistry;
    }

    @NotNull
    public Plugin getPlugin() {
        return plugin;
    }

    @NotNull
    public IASettings settings() {
        return settings;
    }

    @NotNull
    public MenuScheduler scheduler() {
        return scheduler;
    }

    public int openCount() {
        return open.size();
    }

    @NotNull
    public String stats() {
        return String.format("open=%d clicks=%d throttled=%d items=%d glyphs=%d",
                open.size(), clicksHandled.get(), clicksThrottled.get(),
                itemRegistry.size(), glyphRegistry.size());
    }

    public boolean track(@NotNull Player player, @NotNull IAMenu<?> menu) {
        if (open.size() >= settings.maxOpenMenus() && !open.containsKey(player.getUniqueId())) {
            plugin.getLogger().warning("Refusing to open a menu: the open-menu cap of "
                    + settings.maxOpenMenus() + " has been reached.");
            return false;
        }
        open.put(player.getUniqueId(), menu);
        return true;
    }

    public void untrack(@NotNull Player player) {
        open.remove(player.getUniqueId());
    }

    public boolean allowClick(@NotNull Player player, @NotNull IAMenu<?> menu) {
        long cooldown = settings.clickCooldownMillis();
        if (cooldown <= 0L) {
            clicksHandled.incrementAndGet();
            return true;
        }
        long now = System.currentTimeMillis();
        Long previous = lastClick.put(player.getUniqueId(), now);
        if (previous != null && now - previous < cooldown) {
            clicksThrottled.incrementAndGet();
            return false;
        }
        clicksHandled.incrementAndGet();
        return true;
    }

    public void onQuit(@NotNull Player player) {
        open.remove(player.getUniqueId());
        lastClick.remove(player.getUniqueId());
        itemRegistry.clearCooldowns(player.getUniqueId());
        armorListener.forget(player.getUniqueId());
        IAMenu.forget(player.getUniqueId());
    }

    private void tick() {
        try {
            itemListener.tick();
        } catch (Throwable t) {
            plugin.getLogger().log(Level.SEVERE, "Item tick threw", t);
        }
        if (open.isEmpty()) {
            return;
        }
        long elapsed = settings.animationIntervalTicks();
        for (IAMenu<?> menu : open.values()) {
            if (!menu.animated()) {
                continue;
            }
            try {
                menu.tick(elapsed);
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "Menu animation threw", t);
            }
        }
    }
}
