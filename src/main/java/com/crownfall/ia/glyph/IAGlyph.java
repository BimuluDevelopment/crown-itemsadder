package com.crownfall.ia.glyph;

import com.crownfall.ia.util.IAUtil;
import com.crownfall.ia.util.TextUtil;
import dev.lone.itemsadder.api.FontImages.FontImageWrapper;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached wrapper around an ItemsAdder font image.
 */
public final class IAGlyph {

    private static final ConcurrentHashMap<String, IAGlyph> CACHE = new ConcurrentHashMap<>();

    private final String namespacedId;
    private final FontImageWrapper wrapper;

    private IAGlyph(@NotNull String namespacedId, @NotNull FontImageWrapper wrapper) {
        this.namespacedId = namespacedId;
        this.wrapper = wrapper;
    }

    @NotNull
    public static Optional<IAGlyph> of(@NotNull String namespacedId) {
        if (!IAUtil.itemsAdderPresent()) {
            return Optional.empty();
        }
        IAGlyph cached = CACHE.get(namespacedId);
        if (cached != null) {
            return Optional.of(cached);
        }
        try {
            FontImageWrapper wrapper = new FontImageWrapper(namespacedId);
            if (!wrapper.exists()) {
                return Optional.empty();
            }
            IAGlyph glyph = new IAGlyph(namespacedId, wrapper);
            CACHE.put(namespacedId, glyph);
            return Optional.of(glyph);
        } catch (Throwable ignored) {
            return Optional.empty();
        }
    }

    @NotNull
    public static IAGlyph require(@NotNull String namespacedId) {
        return of(namespacedId).orElseThrow(() ->
                new IllegalArgumentException("Font image not found: " + namespacedId));
    }

    public static void invalidateCache() {
        CACHE.clear();
    }

    @NotNull
    public Component asComponent() {
        return Component.text(wrapper.getString());
    }

    @NotNull
    public Component asComponent(int pixelOffset) {
        return Component.text(FontImageWrapper.applyPixelsOffsetToString(wrapper.getString(), pixelOffset));
    }

    @NotNull
    public String asString() {
        return wrapper.getString();
    }

    @NotNull
    public String shifted(int pixelOffset) {
        return FontImageWrapper.applyPixelsOffsetToString(wrapper.getString(), pixelOffset);
    }

    @NotNull
    public String replaceFontImageInTitle(@NotNull String title) {
        return wrapper.replaceFontImages(title);
    }

    @NotNull
    public String asLegacy() {
        return LegacyComponentSerializer.legacySection().serialize(asComponent());
    }

    @NotNull
    public TagResolver asTagResolver(@NotNull String tagName) {
        return TagResolver.resolver(tagName, Tag.selfClosingInserting(asComponent()));
    }

    @NotNull
    public TagResolver asTagResolver(@NotNull String tagName, int pixelOffset) {
        return TagResolver.resolver(tagName, Tag.selfClosingInserting(asComponent(pixelOffset)));
    }

    public int getWidth() {
        return wrapper.getWidth();
    }

    public int getHeight() {
        return wrapper.getHeight();
    }

    public boolean exists() {
        return wrapper.exists();
    }

    public static boolean isRegistered(@NotNull String namespacedId) {
        return of(namespacedId).isPresent();
    }

    @NotNull
    public String getNamespacedId() {
        return namespacedId;
    }

    @NotNull
    public FontImageWrapper getWrapper() {
        return wrapper;
    }

    @Override
    public String toString() {
        return "IAGlyph{" + namespacedId + "}";
    }
}
