package com.crownfall.ia.glyph;

import com.crownfall.ia.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Composes glyphs, pixel shifts and MiniMessage text into a GUI title or HUD overlay.
 */
public final class GlyphBuilder {

    private final List<GlyphEntry> entries = new ArrayList<>();

    private GlyphBuilder() {
    }

    @NotNull
    public static GlyphBuilder create() {
        return new GlyphBuilder();
    }

    @NotNull
    public GlyphBuilder append(@NotNull IAGlyph glyph) {
        entries.add(new GlyphEntry(glyph, 0, null));
        return this;
    }

    @NotNull
    public GlyphBuilder append(@NotNull IAGlyph glyph, int pixelOffset) {
        entries.add(new GlyphEntry(glyph, pixelOffset, null));
        return this;
    }

    @NotNull
    public GlyphBuilder appendText(@NotNull String text) {
        entries.add(new GlyphEntry(null, 0, text));
        return this;
    }

    @NotNull
    public GlyphBuilder shift(int pixels) {
        entries.add(new GlyphEntry(null, pixels, null));
        return this;
    }

    @NotNull
    public GlyphBuilder space(int pixels) {
        return shift(pixels);
    }

    @NotNull
    public String buildString() {
        StringBuilder builder = new StringBuilder();
        for (GlyphEntry entry : entries) {
            if (entry.glyph != null) {
                builder.append(entry.glyph.shifted(entry.pixelOffset));
            } else if (entry.text != null) {
                builder.append(entry.text);
            } else if (entry.pixelOffset != 0) {
                builder.append(negativeSpace(entry.pixelOffset));
            }
        }
        return builder.toString();
    }

    @NotNull
    public Component buildComponent() {
        return TextUtil.parse(buildString());
    }

    @NotNull
    public Component buildComponent(@NotNull Player player) {
        return TextUtil.parse(player, buildString());
    }

    @NotNull
    public TagResolver buildTagResolver(@NotNull String tagName) {
        return TagResolver.resolver(tagName, Tag.selfClosingInserting(buildComponent()));
    }

    public int estimatedWidth() {
        int width = 0;
        for (GlyphEntry entry : entries) {
            width += entry.pixelOffset;
            if (entry.glyph != null) {
                width += entry.glyph.getWidth();
            } else if (entry.text != null) {
                width += entry.text.length() * 6;
            }
        }
        return width;
    }

    @NotNull
    public static String negativeSpace(int pixels) {
        if (pixels == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        boolean negative = pixels < 0;
        int remaining = Math.abs(pixels);
        int[] values = {128, 64, 32, 16, 8, 4, 2, 1};
        String prefix = negative ? ":negative_space_" : ":positive_space_";
        for (int value : values) {
            while (remaining >= value) {
                builder.append(prefix).append(value);
                remaining -= value;
            }
        }
        return builder.toString();
    }

    private record GlyphEntry(@Nullable IAGlyph glyph, int pixelOffset, @Nullable String text) {
    }
}
