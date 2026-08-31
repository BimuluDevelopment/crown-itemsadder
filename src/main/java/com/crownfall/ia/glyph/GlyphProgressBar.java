package com.crownfall.ia.glyph;

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * Progress bar composed of ItemsAdder glyphs.
 */
public final class GlyphProgressBar {

    private IAGlyph filledGlyph;
    private IAGlyph emptyGlyph;
    private IAGlyph leftEdge;
    private IAGlyph rightEdge;
    private int segments = 10;
    private int spacing;

    private GlyphProgressBar() {
    }

    @NotNull
    public static GlyphProgressBar create() {
        return new GlyphProgressBar();
    }

    @NotNull
    public GlyphProgressBar filled(@NotNull IAGlyph glyph) {
        this.filledGlyph = glyph;
        return this;
    }

    @NotNull
    public GlyphProgressBar empty(@NotNull IAGlyph glyph) {
        this.emptyGlyph = glyph;
        return this;
    }

    @NotNull
    public GlyphProgressBar leftEdge(@NotNull IAGlyph glyph) {
        this.leftEdge = glyph;
        return this;
    }

    @NotNull
    public GlyphProgressBar rightEdge(@NotNull IAGlyph glyph) {
        this.rightEdge = glyph;
        return this;
    }

    @NotNull
    public GlyphProgressBar segments(int segments) {
        this.segments = Math.max(1, segments);
        return this;
    }

    @NotNull
    public GlyphProgressBar spacing(int pixels) {
        this.spacing = pixels;
        return this;
    }

    @NotNull
    public Component render(float progress) {
        return renderBuilder(progress).buildComponent();
    }

    @NotNull
    public String renderString(float progress) {
        return renderBuilder(progress).buildString();
    }

    @NotNull
    public GlyphBuilder renderBuilder(float progress) {
        float clamped = Math.max(0f, Math.min(1f, progress));
        int filledCount = Math.round(clamped * segments);
        GlyphBuilder builder = GlyphBuilder.create();
        if (leftEdge != null) {
            builder.append(leftEdge);
            if (spacing != 0) {
                builder.shift(spacing);
            }
        }
        for (int i = 0; i < segments; i++) {
            if (i < filledCount && filledGlyph != null) {
                builder.append(filledGlyph);
            } else if (emptyGlyph != null) {
                builder.append(emptyGlyph);
            }
            if (i < segments - 1 && spacing != 0) {
                builder.shift(spacing);
            }
        }
        if (rightEdge != null) {
            if (spacing != 0) {
                builder.shift(spacing);
            }
            builder.append(rightEdge);
        }
        return builder;
    }
}
