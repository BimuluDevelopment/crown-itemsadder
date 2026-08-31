package com.crownfall.ia.menu.animation;

import com.crownfall.ia.layout.TickInterval;
import com.crownfall.ia.menu.IAMenu;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Frame-based slot animation driven by the shared menu ticker — not a BukkitRunnable per menu.
 */
public final class MenuAnimation {

    private final Map<Integer, List<ItemStack>> frames;
    private final TickInterval clock;
    private final boolean loop;
    private int currentFrame;
    private boolean running;

    private MenuAnimation(long intervalTicks, boolean loop) {
        this.frames = new LinkedHashMap<>();
        this.clock = new TickInterval(intervalTicks);
        this.loop = loop;
    }

    @NotNull
    public static Builder builder(long intervalTicks) {
        return new Builder(intervalTicks);
    }

    @NotNull
    public static MenuAnimation cycling(int slot, @NotNull List<ItemStack> items, long intervalTicks) {
        return builder(intervalTicks).loop(true).addFrames(slot, items).build();
    }

    @NotNull
    public static MenuAnimation sequentialFill(@NotNull List<Integer> slots, @NotNull ItemStack item,
                                               long intervalTicks) {
        Builder builder = builder(intervalTicks).loop(false);
        for (int slot : slots) {
            builder.addFrame(slot, item);
        }
        return builder.build();
    }

    public void start(@NotNull Plugin plugin, @NotNull IAMenu<?> menu, @NotNull Player player) {
        currentFrame = 0;
        running = maxFrames() > 0;
        clock.reset();
    }

    public void stop() {
        running = false;
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * Apply the next frame if due. Called by the shared ticker.
     *
     * @return true if still running
     */
    public boolean tick(@NotNull IAMenu<?> menu, long elapsedTicks) {
        if (!running || !clock.due(elapsedTicks)) {
            return running;
        }
        int max = maxFrames();
        if (max == 0) {
            running = false;
            return false;
        }
        for (Map.Entry<Integer, List<ItemStack>> entry : frames.entrySet()) {
            List<ItemStack> slotFrames = entry.getValue();
            if (currentFrame < slotFrames.size()) {
                menu.write(entry.getKey(), slotFrames.get(currentFrame));
            }
        }
        currentFrame++;
        if (currentFrame >= max) {
            if (loop) {
                currentFrame = 0;
            } else {
                running = false;
            }
        }
        return running;
    }

    private int maxFrames() {
        int max = 0;
        for (List<ItemStack> slotFrames : frames.values()) {
            if (slotFrames.size() > max) {
                max = slotFrames.size();
            }
        }
        return max;
    }

    public static final class Builder {
        private final long intervalTicks;
        private final Map<Integer, List<ItemStack>> frames = new LinkedHashMap<>();
        private boolean loop;

        private Builder(long intervalTicks) {
            this.intervalTicks = intervalTicks;
        }

        @NotNull
        public Builder loop(boolean loop) {
            this.loop = loop;
            return this;
        }

        @NotNull
        public Builder addFrames(int slot, @NotNull List<ItemStack> items) {
            frames.computeIfAbsent(slot, ignored -> new ArrayList<>()).addAll(items);
            return this;
        }

        @NotNull
        public Builder addFrame(int slot, @NotNull ItemStack item) {
            frames.computeIfAbsent(slot, ignored -> new ArrayList<>()).add(item);
            return this;
        }

        @NotNull
        public Builder addComputed(int slot, int frameCount,
                                   @NotNull BiFunction<Integer, Integer, ItemStack> generator) {
            List<ItemStack> items = new ArrayList<>(frameCount);
            for (int i = 0; i < frameCount; i++) {
                items.add(generator.apply(slot, i));
            }
            frames.put(slot, items);
            return this;
        }

        @NotNull
        public MenuAnimation build() {
            MenuAnimation animation = new MenuAnimation(intervalTicks, loop);
            animation.frames.putAll(frames);
            return animation;
        }
    }
}
