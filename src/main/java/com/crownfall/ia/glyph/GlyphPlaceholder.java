package com.crownfall.ia.glyph;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * PlaceholderAPI expansion.
 *
 * <pre>
 * %ia_glyph_coin%
 * %ia_glyph_heart_5%
 * %ia_glyph_sword_-3%
 * </pre>
 */
public final class GlyphPlaceholder extends PlaceholderExpansion {

    private final Plugin plugin;
    private final GlyphRegistry registry;

    public GlyphPlaceholder(@NotNull Plugin plugin, @NotNull GlyphRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "ia";
    }

    @Override
    public @NotNull String getAuthor() {
        return plugin.getPluginMeta().getAuthors().isEmpty()
                ? "Crownfall" : plugin.getPluginMeta().getAuthors().get(0);
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (!params.startsWith("glyph_")) {
            return null;
        }
        String remainder = params.substring(6);
        String alias = remainder;
        int offset = 0;
        int lastUnderscore = remainder.lastIndexOf('_');
        if (lastUnderscore > 0) {
            try {
                offset = Integer.parseInt(remainder.substring(lastUnderscore + 1));
                alias = remainder.substring(0, lastUnderscore);
            } catch (NumberFormatException ignored) {
                alias = remainder;
            }
        }
        IAGlyph glyph = registry.get(alias);
        if (glyph == null) {
            return null;
        }
        return offset != 0 ? glyph.shifted(offset) : glyph.asString();
    }
}
