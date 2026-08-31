package com.crownfall.ia.menu;

import com.crownfall.ia.IAApi;
import com.crownfall.ia.layout.Slots;
import com.crownfall.ia.menu.animation.MenuAnimation;
import com.crownfall.ia.menu.slot.MenuSlot;
import com.crownfall.ia.menu.slot.SlotPattern;
import com.crownfall.ia.util.IAUtil;
import com.crownfall.ia.util.TextUtil;
import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import dev.lone.itemsadder.api.FontImages.TexturedInventoryWrapper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Abstract chest GUI with optional ItemsAdder texture, diffed repaint, and per-slot animation.
 *
 * <p>One instance serves one player. Subclass or use the fluent {@code create()} factories on
 * {@link com.crownfall.ia.menu.type.SimpleMenu} and friends.</p>
 *
 * @param <T> the concrete type for fluent chaining
 */
public abstract class IAMenu<T extends IAMenu<T>> {

    private static final Map<UUID, IAMenu<?>> OPEN_MENUS = new ConcurrentHashMap<>();

    @Nullable
    public static IAMenu<?> getOpenMenu(@NotNull Player player) {
        return OPEN_MENUS.get(player.getUniqueId());
    }

    public static boolean hasOpenMenu(@NotNull Player player) {
        return OPEN_MENUS.containsKey(player.getUniqueId());
    }

    public static void forget(@NotNull UUID uuid) {
        OPEN_MENUS.remove(uuid);
    }

    protected final Plugin plugin;
    protected final int rows;
    protected final int size;
    @Nullable
    protected final String iaGuiId;

    protected String title = "<white>Menu";
    protected TagResolver[] titleResolvers = new TagResolver[0];
    protected int titleOffset = 16;
    protected int textureOffset = -8;

    protected Inventory inventory;
    protected TexturedInventoryWrapper texturedWrapper;
    protected MenuHolder holder;

    protected final MenuSlot[] buttons;
    protected final ItemStack[] painted;
    protected SlotPattern pattern;
    protected final Map<Character, MenuSlot> patternSlots = new HashMap<>();
    protected final List<MenuAnimation> animations = new ArrayList<>();

    protected Consumer<Player> onOpenCallback;
    protected Consumer<Player> onCloseCallback;
    protected Consumer<ClickContext> globalClickHandler;
    protected boolean cancelClicksByDefault = true;
    protected boolean cancelPlayerInventoryClicks = true;
    protected boolean closeOnOutsideClick;
    protected Player viewer;
    protected volatile boolean closing;
    protected boolean animated;

    protected IAMenu(@NotNull Plugin plugin, int rows, @Nullable String iaGuiId) {
        this.plugin = plugin;
        this.rows = Slots.clampRows(rows);
        this.size = this.rows * Slots.COLUMNS;
        this.iaGuiId = iaGuiId;
        this.buttons = new MenuSlot[size];
        this.painted = new ItemStack[size];
    }

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }

    @NotNull
    public T title(@NotNull String miniMessageTitle, @NotNull TagResolver... resolvers) {
        this.title = miniMessageTitle;
        this.titleResolvers = resolvers;
        return self();
    }

    /** Pixel offsets passed to {@link TexturedInventoryWrapper} when an ItemsAdder GUI id is set. */
    @NotNull
    public T textureOffsets(int titleOffset, int textureOffset) {
        this.titleOffset = titleOffset;
        this.textureOffset = textureOffset;
        return self();
    }

    @NotNull
    public T slot(int index, @NotNull MenuSlot slot) {
        if (index >= 0 && index < size) {
            this.buttons[index] = slot;
            if (slot.animated()) {
                this.animated = true;
            }
        }
        return self();
    }

    @NotNull
    public T slot(int index, @NotNull ItemStack item) {
        return slot(index, MenuSlot.of(item));
    }

    @NotNull
    public T slot(int index, @NotNull ItemStack item, @NotNull Consumer<ClickContext> onClick) {
        return slot(index, MenuSlot.of(item).onClick(onClick));
    }

    @NotNull
    public T pattern(@NotNull SlotPattern pattern) {
        this.pattern = pattern;
        return self();
    }

    @NotNull
    public T patternSlot(char character, @NotNull MenuSlot slot) {
        this.patternSlots.put(character, slot);
        if (slot.animated()) {
            this.animated = true;
        }
        return self();
    }

    @NotNull
    public T patternSlot(char character, @NotNull ItemStack item, @NotNull Consumer<ClickContext> onClick) {
        return patternSlot(character, MenuSlot.of(item).onClick(onClick));
    }

    @NotNull
    public T fill(@NotNull ItemStack filler) {
        return fill(MenuSlot.of(filler));
    }

    @NotNull
    public T fill(@NotNull MenuSlot filler) {
        for (int i = 0; i < size; i++) {
            if (buttons[i] == null) {
                buttons[i] = filler;
            }
        }
        return self();
    }

    @NotNull
    public T border(@NotNull ItemStack filler) {
        return border(MenuSlot.of(filler));
    }

    @NotNull
    public T border(@NotNull MenuSlot filler) {
        for (int slot : Slots.border(rows)) {
            if (buttons[slot] == null) {
                buttons[slot] = filler;
            }
        }
        return self();
    }

    @NotNull
    public T animation(@NotNull MenuAnimation animation) {
        this.animations.add(animation);
        this.animated = true;
        return self();
    }

    @NotNull
    public T onOpen(@NotNull Consumer<Player> callback) {
        this.onOpenCallback = callback;
        return self();
    }

    @NotNull
    public T onClose(@NotNull Consumer<Player> callback) {
        this.onCloseCallback = callback;
        return self();
    }

    @NotNull
    public T onAnyClick(@NotNull Consumer<ClickContext> handler) {
        this.globalClickHandler = handler;
        return self();
    }

    @NotNull
    public T cancelClicks(boolean cancel) {
        this.cancelClicksByDefault = cancel;
        return self();
    }

    @NotNull
    public T cancelPlayerInventoryClicks(boolean cancel) {
        this.cancelPlayerInventoryClicks = cancel;
        return this.self();
    }

    @NotNull
    public T closeOnOutsideClick(boolean close) {
        this.closeOnOutsideClick = close;
        return self();
    }

    /** Hook for subclasses to place chrome before content is painted. */
    protected void decorate(@NotNull Player player) {
    }

    /** Hook for subclasses to place content after chrome. */
    protected void populate(@NotNull Player player) {
        applyPattern();
        decorate(player);
    }

    protected void applyPattern() {
        if (pattern == null) {
            return;
        }
        for (Map.Entry<Character, MenuSlot> entry : patternSlots.entrySet()) {
            MenuSlot slot = entry.getValue();
            for (int index : pattern.getSlots(entry.getKey())) {
                if (index >= 0 && index < size) {
                    MenuSlot existing = buttons[index];
                    if (existing == null || slot.getPriority() >= existing.getPriority()) {
                        buttons[index] = slot;
                    }
                }
            }
        }
    }

    protected void createInventory(@NotNull Player player) {
        this.holder = new MenuHolder(this);
        Component titleComponent = TextUtil.parse(player, title, titleResolvers);
        if (iaGuiId != null && IAUtil.itemsAdderPresent()) {
            try {
                FontImageWrapper fontImage = new FontImageWrapper(iaGuiId);
                String legacyTitle = TextUtil.toLegacy(titleComponent);
                this.texturedWrapper = new TexturedInventoryWrapper(
                        holder, size, legacyTitle, titleOffset, textureOffset, fontImage);
                this.inventory = texturedWrapper.getInternal();
            } catch (Throwable ignored) {
                this.texturedWrapper = null;
            }
        }
        if (this.inventory == null) {
            this.inventory = Bukkit.createInventory(holder, size, titleComponent);
        }
    }

    public void open(@NotNull Player player) {
        IAApi api = IAApi.get();
        api.scheduler().onPlayer(player, () -> openSync(player, api));
    }

    private void openSync(@NotNull Player player, @NotNull IAApi api) {
        if (!player.isOnline()) {
            return;
        }
        this.viewer = player;
        this.closing = false;
        createInventory(player);
        populate(player);
        paintAll();
        if (!api.track(player, this)) {
            this.inventory = null;
            this.viewer = null;
            return;
        }
        OPEN_MENUS.put(player.getUniqueId(), this);
        if (texturedWrapper != null) {
            texturedWrapper.showInventory(player);
        } else {
            player.openInventory(inventory);
        }
        for (MenuAnimation animation : animations) {
            animation.start(plugin, this, player);
        }
        if (onOpenCallback != null) {
            onOpenCallback.accept(player);
        }
    }

    public void close() {
        if (viewer != null && viewer.isOnline()) {
            viewer.closeInventory();
        }
    }

    public void closeLater() {
        if (closing || viewer == null) {
            return;
        }
        closing = true;
        Player player = viewer;
        IAApi.get().scheduler().syncLater(() -> {
            if (player.isOnline()) {
                player.closeInventory();
            }
        }, 1L);
    }

    public void refresh() {
        if (inventory == null || viewer == null) {
            return;
        }
        IAApi api = IAApi.get();
        if (!api.scheduler().isMain()) {
            api.scheduler().sync(this::refresh);
            return;
        }
        java.util.Arrays.fill(buttons, null);
        populate(viewer);
        paintChanged();
    }

    public void updateSlot(int index, @NotNull ItemStack item) {
        if (index < 0 || index >= size) {
            return;
        }
        if (buttons[index] != null) {
            buttons[index].setItem(item);
        } else {
            buttons[index] = MenuSlot.of(item);
        }
        write(index, item);
    }

    public void tick(long elapsedTicks) {
        if (inventory == null || viewer == null) {
            return;
        }
        for (int slot = 0; slot < size; slot++) {
            MenuSlot button = buttons[slot];
            if (button == null || !button.animated()) {
                continue;
            }
            ItemStack next = button.tick(elapsedTicks);
            if (next != null) {
                write(slot, next);
            }
        }
        for (MenuAnimation animation : animations) {
            animation.tick(this, elapsedTicks);
        }
    }

    public boolean animated() {
        return animated || !animations.isEmpty();
    }

    public void handleClick(@NotNull InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        ClickContext context = new ClickContext(event, this);
        boolean inside = context.isTopInventory();

        if (!inside) {
            if (closeOnOutsideClick && event.getClickedInventory() == null) {
                event.setCancelled(true);
                closeLater();
                return;
            }
            if (cancelPlayerInventoryClicks || event.isShiftClick()) {
                event.setCancelled(true);
            }
            handleBottomClick(context);
            return;
        }

        if (cancelClicksByDefault) {
            event.setCancelled(true);
        }
        if (event.getClick() == ClickType.DOUBLE_CLICK || event.getClick().isKeyboardClick()) {
            if (cancelClicksByDefault) {
                event.setCancelled(true);
            }
        }
        if (globalClickHandler != null) {
            globalClickHandler.accept(context);
        }
        MenuSlot slot = buttonAt(event.getSlot());
        if (slot == null) {
            return;
        }
        if (slot.isAllowPickup() || slot.isAllowPlace()) {
            event.setCancelled(false);
        }
        slot.handleClick(context);
    }

    protected void handleBottomClick(@NotNull ClickContext context) {
    }

    public void handleDrag(@NotNull InventoryDragEvent event) {
        if (!cancelClicksByDefault || inventory == null) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < size) {
                event.setCancelled(true);
                return;
            }
        }
    }

    public void handleClose(@NotNull InventoryCloseEvent event) {
        Player player = (Player) event.getPlayer();
        OPEN_MENUS.remove(player.getUniqueId());
        closing = false;
        for (MenuAnimation animation : animations) {
            animation.stop();
        }
        IAApi.ifPresent(api -> api.untrack(player));
        if (onCloseCallback != null) {
            onCloseCallback.accept(player);
        }
    }

    private void paintAll() {
        for (int slot = 0; slot < size; slot++) {
            ItemStack icon = buttons[slot] == null ? null : buttons[slot].icon();
            painted[slot] = icon;
            inventory.setItem(slot, icon);
        }
    }

    private void paintChanged() {
        for (int slot = 0; slot < size; slot++) {
            write(slot, buttons[slot] == null ? null : buttons[slot].icon());
        }
    }

    public void write(int slot, @Nullable ItemStack icon) {
        if (inventory == null || slot < 0 || slot >= size) {
            return;
        }
        if (unchanged(painted[slot], icon)) {
            return;
        }
        painted[slot] = icon;
        inventory.setItem(slot, icon);
    }

    private static boolean unchanged(@Nullable ItemStack current, @Nullable ItemStack next) {
        if (current == next) {
            return true;
        }
        boolean currentEmpty = IAUtil.isEmpty(current);
        boolean nextEmpty = IAUtil.isEmpty(next);
        if (currentEmpty || nextEmpty) {
            return currentEmpty == nextEmpty;
        }
        return current.getAmount() == next.getAmount() && current.isSimilar(next);
    }

    @Nullable
    public MenuSlot buttonAt(int slot) {
        return slot >= 0 && slot < size ? buttons[slot] : null;
    }

    protected void clearButton(int slot) {
        if (slot >= 0 && slot < size) {
            buttons[slot] = null;
        }
    }

    @NotNull
    public Plugin getPlugin() {
        return plugin;
    }

    @Nullable
    public Inventory getInventory() {
        return inventory;
    }

    public int getInventorySize() {
        return size;
    }

    public int getRows() {
        return rows;
    }

    @Nullable
    public String getIaGuiId() {
        return iaGuiId;
    }

    @Nullable
    public Player getViewer() {
        return viewer;
    }

    @Nullable
    public TexturedInventoryWrapper getTexturedWrapper() {
        return texturedWrapper;
    }

    @NotNull
    public Map<Integer, MenuSlot> getSlots() {
        Map<Integer, MenuSlot> map = new HashMap<>();
        for (int i = 0; i < size; i++) {
            if (buttons[i] != null) {
                map.put(i, buttons[i]);
            }
        }
        return Collections.unmodifiableMap(map);
    }
}
