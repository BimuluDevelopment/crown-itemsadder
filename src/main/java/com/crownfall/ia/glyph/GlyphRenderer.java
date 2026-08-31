package com.crownfall.ia.glyph;

import com.crownfall.ia.util.TextUtil;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;

/**
 * Sends glyphs as titles, action bars, boss bars and chat.
 */
public final class GlyphRenderer {

    private GlyphRenderer() {
    }

    public static void sendActionBar(@NotNull Player player, @NotNull String text,
                                     @NotNull TagResolver... resolvers) {
        player.sendActionBar(TextUtil.parse(player, text, resolvers));
    }

    public static void sendActionBar(@NotNull Player player, @NotNull Component component) {
        player.sendActionBar(component);
    }

    public static void sendActionBar(@NotNull Player player, @NotNull GlyphBuilder builder) {
        player.sendActionBar(builder.buildComponent(player));
    }

    public static void sendTitle(@NotNull Player player, @Nullable IAGlyph glyph,
                                 @Nullable String subtitle,
                                 int fadeInTicks, int stayTicks, int fadeOutTicks) {
        Component title = glyph != null ? glyph.asComponent() : Component.empty();
        Component sub = subtitle != null ? TextUtil.parse(player, subtitle) : Component.empty();
        player.showTitle(Title.title(title, sub, times(fadeInTicks, stayTicks, fadeOutTicks)));
    }

    public static void sendTitle(@NotNull Player player, @NotNull GlyphBuilder titleBuilder,
                                 @Nullable String subtitle,
                                 int fadeInTicks, int stayTicks, int fadeOutTicks) {
        Component sub = subtitle != null ? TextUtil.parse(player, subtitle) : Component.empty();
        player.showTitle(Title.title(titleBuilder.buildComponent(player), sub,
                times(fadeInTicks, stayTicks, fadeOutTicks)));
    }

    public static void sendTitle(@NotNull Player player,
                                 @NotNull String title, @Nullable String subtitle,
                                 int fadeInTicks, int stayTicks, int fadeOutTicks,
                                 @NotNull TagResolver... resolvers) {
        Component sub = subtitle != null ? TextUtil.parse(player, subtitle, resolvers) : Component.empty();
        player.showTitle(Title.title(TextUtil.parse(player, title, resolvers), sub,
                times(fadeInTicks, stayTicks, fadeOutTicks)));
    }

    @NotNull
    public static BossBar createBossBar(@NotNull Component name, float progress,
                                        @NotNull BossBar.Color color, @NotNull BossBar.Overlay overlay) {
        return BossBar.bossBar(name, Math.max(0f, Math.min(1f, progress)), color, overlay);
    }

    @NotNull
    public static BossBar createBossBar(@NotNull Player player, @NotNull String name,
                                        float progress, @NotNull BossBar.Color color,
                                        @NotNull BossBar.Overlay overlay,
                                        @NotNull TagResolver... resolvers) {
        return createBossBar(TextUtil.parse(player, name, resolvers), progress, color, overlay);
    }

    @NotNull
    public static BossBar createBossBar(@NotNull Player player, @NotNull GlyphBuilder builder,
                                        float progress, @NotNull BossBar.Color color,
                                        @NotNull BossBar.Overlay overlay) {
        return createBossBar(builder.buildComponent(player), progress, color, overlay);
    }

    public static void sendMessage(@NotNull Player player, @NotNull String text,
                                   @NotNull TagResolver... resolvers) {
        player.sendMessage(TextUtil.parse(player, text, resolvers));
    }

    public static void sendMessage(@NotNull Player player, @NotNull GlyphBuilder builder) {
        player.sendMessage(builder.buildComponent(player));
    }

    @NotNull
    public static Component parseText(@NotNull Player player, @NotNull String text,
                                      @NotNull TagResolver... resolvers) {
        return TextUtil.parse(player, text, resolvers);
    }

    @NotNull
    public static Component parseText(@NotNull Player player, @NotNull GlyphBuilder builder) {
        return builder.buildComponent(player);
    }

    private static Title.Times times(int fadeInTicks, int stayTicks, int fadeOutTicks) {
        return Title.Times.times(
                Duration.ofMillis(fadeInTicks * 50L),
                Duration.ofMillis(stayTicks * 50L),
                Duration.ofMillis(fadeOutTicks * 50L));
    }
}
