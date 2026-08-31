package com.crownfall.ia.schedule;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.function.Consumer;

/**
 * Tiny Folia-aware scheduler. Bound reflectively so the library compiles against plain Paper.
 */
public final class MenuScheduler {

    private final Plugin plugin;
    private final boolean folia;
    private final Object globalScheduler;
    private final MethodHandle globalRun;
    private final MethodHandle globalRunDelayed;
    private final MethodHandle globalRunAtFixedRate;
    private final MethodHandle entityScheduler;
    private final MethodHandle entityRun;
    private final MethodHandle taskCancel;

    public MenuScheduler(@NotNull Plugin plugin) {
        this.plugin = plugin;
        this.folia = detectFolia();
        if (!folia) {
            this.globalScheduler = null;
            this.globalRun = null;
            this.globalRunDelayed = null;
            this.globalRunAtFixedRate = null;
            this.entityScheduler = null;
            this.entityRun = null;
            this.taskCancel = null;
            return;
        }
        try {
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            this.globalScheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
            Class<?> globalClass = globalScheduler.getClass();
            Class<?> scheduledTask = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
            this.globalRun = lookup.unreflect(globalClass.getMethod("run", Plugin.class, Consumer.class));
            this.globalRunDelayed = lookup.unreflect(globalClass.getMethod(
                    "runDelayed", Plugin.class, Consumer.class, long.class));
            this.globalRunAtFixedRate = lookup.unreflect(globalClass.getMethod(
                    "runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class));
            this.entityScheduler = lookup.unreflect(Player.class.getMethod("getScheduler"));
            Class<?> entitySchedulerClass = Class.forName(
                    "io.papermc.paper.threadedregions.scheduler.EntityScheduler");
            this.entityRun = lookup.unreflect(entitySchedulerClass.getMethod(
                    "run", Plugin.class, Consumer.class, Runnable.class));
            this.taskCancel = lookup.unreflect(scheduledTask.getMethod("cancel"));
        } catch (Throwable t) {
            throw new IllegalStateException("Folia detected but its scheduler API could not be bound", t);
        }
    }

    public boolean folia() {
        return folia;
    }

    public boolean isMain() {
        return folia || Bukkit.isPrimaryThread();
    }

    public void sync(@NotNull Runnable runnable) {
        if (isMain() && !folia) {
            runnable.run();
            return;
        }
        if (!folia) {
            Bukkit.getScheduler().runTask(plugin, runnable);
            return;
        }
        invoke(() -> globalRun.invoke(globalScheduler, plugin, consumer(runnable)));
    }

    public void syncLater(@NotNull Runnable runnable, long delayTicks) {
        long delay = Math.max(1L, delayTicks);
        if (!folia) {
            Bukkit.getScheduler().runTaskLater(plugin, runnable, delay);
            return;
        }
        invoke(() -> globalRunDelayed.invoke(globalScheduler, plugin, consumer(runnable), delay));
    }

    @Nullable
    public Object syncTimer(@NotNull Runnable runnable, long delayTicks, long periodTicks) {
        long delay = Math.max(1L, delayTicks);
        long period = Math.max(1L, periodTicks);
        if (!folia) {
            return Bukkit.getScheduler().runTaskTimer(plugin, runnable, delay, period);
        }
        return invoke(() -> globalRunAtFixedRate.invoke(
                globalScheduler, plugin, consumer(runnable), delay, period));
    }

    public void onPlayer(@NotNull Player player, @NotNull Runnable runnable) {
        if (!folia) {
            sync(runnable);
            return;
        }
        invoke(() -> {
            Object scheduler = entityScheduler.invoke(player);
            return entityRun.invoke(scheduler, plugin, consumer(runnable), (Runnable) null);
        });
    }

    public void cancel(@Nullable Object handle) {
        if (handle == null) {
            return;
        }
        if (handle instanceof org.bukkit.scheduler.BukkitTask bukkitTask) {
            bukkitTask.cancel();
            return;
        }
        if (taskCancel != null) {
            try {
                taskCancel.invoke(handle);
            } catch (Throwable ignored) {
                // best effort
            }
        }
    }

    private static boolean detectFolia() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    private static Consumer<Object> consumer(Runnable runnable) {
        return ignored -> runnable.run();
    }

    private Object invoke(ThrowingSupplier supplier) {
        try {
            return supplier.get();
        } catch (Throwable t) {
            throw new IllegalStateException("Scheduler dispatch failed", t);
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier {
        Object get() throws Throwable;
    }
}
