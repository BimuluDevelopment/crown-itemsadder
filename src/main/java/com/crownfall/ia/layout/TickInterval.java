package com.crownfall.ia.layout;

/**
 * Per-item / per-menu animation clock. The global ticker walks open GUIs at a coarse rate;
 * each clock reports whether its own interval has elapsed, so a 20-tick item is not rebuilt
 * every 2 ticks.
 */
public final class TickInterval {

    private final long intervalTicks;
    private long accumulator;

    public TickInterval(long intervalTicks) {
        this.intervalTicks = Math.max(0L, intervalTicks);
    }

    /** @return true when this clock is due to fire after {@code elapsedTicks} have passed */
    public boolean due(long elapsedTicks) {
        if (intervalTicks <= 0L) {
            return false;
        }
        accumulator += elapsedTicks;
        if (accumulator < intervalTicks) {
            return false;
        }
        accumulator = 0L;
        return true;
    }

    public boolean animated() {
        return intervalTicks > 0L;
    }

    public long intervalTicks() {
        return intervalTicks;
    }

    public void reset() {
        accumulator = 0L;
    }
}
