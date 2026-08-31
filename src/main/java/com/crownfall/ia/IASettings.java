package com.crownfall.ia;

/**
 * Tunables for a bootstrapped {@link IAApi}. Defaults are set for a 1000-player Paper box.
 */
public final class IASettings {

    public static final long DEFAULT_ANIMATION_INTERVAL_TICKS = 2L;
    public static final long DEFAULT_CLICK_COOLDOWN_MS = 120L;
    public static final int DEFAULT_MAX_OPEN_MENUS = 2000;
    public static final int DEFAULT_ITEM_TICK_PLAYERS_PER_TICK = 50;

    private long animationIntervalTicks = DEFAULT_ANIMATION_INTERVAL_TICKS;
    private long clickCooldownMillis = DEFAULT_CLICK_COOLDOWN_MS;
    private int maxOpenMenus = DEFAULT_MAX_OPEN_MENUS;
    private int itemTickPlayersPerTick = DEFAULT_ITEM_TICK_PLAYERS_PER_TICK;
    private boolean damageTakenScansFullInventory = false;

    @org.jetbrains.annotations.NotNull
    public static IASettings defaults() {
        return new IASettings();
    }

    @org.jetbrains.annotations.NotNull
    public IASettings animationIntervalTicks(long ticks) {
        this.animationIntervalTicks = Math.max(1L, ticks);
        return this;
    }

    @org.jetbrains.annotations.NotNull
    public IASettings clickCooldownMillis(long millis) {
        this.clickCooldownMillis = Math.max(0L, millis);
        return this;
    }

    @org.jetbrains.annotations.NotNull
    public IASettings maxOpenMenus(int max) {
        this.maxOpenMenus = Math.max(1, max);
        return this;
    }

    /**
     * How many online players the inventory/armor tick visits per server tick.
     * At 50, a 1000-player box is fully scanned every second rather than every tick.
     */
    @org.jetbrains.annotations.NotNull
    public IASettings itemTickPlayersPerTick(int players) {
        this.itemTickPlayersPerTick = Math.max(1, players);
        return this;
    }

    /**
     * When false (default), {@code DAMAGE_TAKEN} only inspects the main hand and armour.
     * Full-inventory scans on every hit are not viable at 1000 players.
     */
    @org.jetbrains.annotations.NotNull
    public IASettings damageTakenScansFullInventory(boolean value) {
        this.damageTakenScansFullInventory = value;
        return this;
    }

    public long animationIntervalTicks() {
        return animationIntervalTicks;
    }

    public long clickCooldownMillis() {
        return clickCooldownMillis;
    }

    public int maxOpenMenus() {
        return maxOpenMenus;
    }

    public int itemTickPlayersPerTick() {
        return itemTickPlayersPerTick;
    }

    public boolean damageTakenScansFullInventory() {
        return damageTakenScansFullInventory;
    }
}
