package com.crownfall.ia.menu.slot;

import com.crownfall.ia.item.IAItemBuilder;
import com.crownfall.ia.layout.TickInterval;
import com.crownfall.ia.menu.ClickContext;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One slot in a menu. Static, live-updating, or cycling through prebuilt frames.
 */
public final class MenuSlot {

    private ItemStack itemStack;
    private Supplier<ItemStack> supplier;
    private List<ItemStack> frames;
    private int frameIndex;
    private TickInterval clock;
    private Consumer<ClickContext> clickHandler;
    private Function<ClickContext, Boolean> clickFilter;
    private boolean allowPickup;
    private boolean allowPlace;
    private int priority;

    private MenuSlot() {
    }

    @NotNull
    public static MenuSlot of(@NotNull ItemStack itemStack) {
        MenuSlot slot = new MenuSlot();
        slot.itemStack = itemStack;
        return slot;
    }

    @NotNull
    public static MenuSlot of(@NotNull IAItemBuilder builder) {
        return of(builder.build());
    }

    @NotNull
    public static MenuSlot empty() {
        return new MenuSlot();
    }

    /** Icon recomputed every time the menu ticker visits this slot. */
    @NotNull
    public static MenuSlot dynamic(@NotNull Supplier<ItemStack> supplier) {
        return updating(supplier, 1L);
    }

    /** Icon recomputed every {@code intervalTicks}. */
    @NotNull
    public static MenuSlot updating(@NotNull Supplier<ItemStack> supplier, long intervalTicks) {
        MenuSlot slot = new MenuSlot();
        slot.supplier = supplier;
        slot.clock = new TickInterval(intervalTicks);
        slot.itemStack = supplier.get();
        return slot;
    }

    /** Cycles through already-built stacks. MiniMessage / ItemsAdder lookup does not re-run. */
    @NotNull
    public static MenuSlot frames(@NotNull List<ItemStack> frames, long intervalTicks) {
        if (frames.isEmpty()) {
            return empty();
        }
        MenuSlot slot = new MenuSlot();
        slot.frames = List.copyOf(frames);
        slot.clock = new TickInterval(intervalTicks);
        slot.itemStack = slot.frames.get(0);
        return slot;
    }

    @NotNull
    public MenuSlot onClick(@NotNull Consumer<ClickContext> handler) {
        this.clickHandler = handler;
        return this;
    }

    @NotNull
    public MenuSlot onClickIf(@NotNull Function<ClickContext, Boolean> filter) {
        this.clickFilter = filter;
        return this;
    }

    @NotNull
    public MenuSlot allowPickup(boolean allow) {
        this.allowPickup = allow;
        return this;
    }

    @NotNull
    public MenuSlot allowPlace(boolean allow) {
        this.allowPlace = allow;
        return this;
    }

    @NotNull
    public MenuSlot priority(int priority) {
        this.priority = priority;
        return this;
    }

    @NotNull
    public MenuSlot setItem(@Nullable ItemStack itemStack) {
        this.itemStack = itemStack;
        return this;
    }

    public boolean handleClick(@NotNull ClickContext context) {
        if (clickFilter != null && !Boolean.TRUE.equals(clickFilter.apply(context))) {
            return false;
        }
        if (clickHandler != null) {
            clickHandler.accept(context);
            return true;
        }
        return false;
    }

    public boolean decorative() {
        return clickHandler == null;
    }

    public boolean animated() {
        return clock != null && clock.animated();
    }

    /**
     * Advances this slot's animation. Returns the icon to paint, or {@code null} if nothing changed.
     */
    @Nullable
    public ItemStack tick(long elapsedTicks) {
        if (clock == null || !clock.due(elapsedTicks)) {
            return null;
        }
        if (frames != null && !frames.isEmpty()) {
            frameIndex = (frameIndex + 1) % frames.size();
            itemStack = frames.get(frameIndex);
            return itemStack;
        }
        if (supplier != null) {
            itemStack = supplier.get();
            return itemStack;
        }
        return null;
    }

    @Nullable
    public ItemStack icon() {
        if (supplier != null && itemStack == null) {
            itemStack = supplier.get();
        }
        return itemStack;
    }

    @Nullable
    public ItemStack getItemStack() {
        return icon();
    }

    @Nullable
    public Consumer<ClickContext> getClickHandler() {
        return clickHandler;
    }

    public boolean isAllowPickup() {
        return allowPickup;
    }

    public boolean isAllowPlace() {
        return allowPlace;
    }

    public int getPriority() {
        return priority;
    }
}
