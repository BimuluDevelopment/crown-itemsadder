package com.crownfall.ia.glyph;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Alias registry for cached {@link IAGlyph} instances, grouped by optional category.
 */
public final class GlyphRegistry {

    private final Map<String, IAGlyph> glyphs = new ConcurrentHashMap<>();
    private final Map<String, String> aliasToKey = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> categoryToKeys = new ConcurrentHashMap<>();

    public boolean register(@NotNull String alias, @NotNull String namespacedId, @Nullable String category) {
        var glyph = IAGlyph.of(namespacedId);
        if (glyph.isEmpty()) {
            return false;
        }
        register(alias, glyph.get(), category);
        return true;
    }

    public boolean register(@NotNull String alias, @NotNull String namespacedId) {
        return register(alias, namespacedId, null);
    }

    public void register(@NotNull String alias, @NotNull IAGlyph glyph, @Nullable String category) {
        glyphs.put(alias, glyph);
        aliasToKey.put(alias.toLowerCase(), alias);
        if (category != null) {
            categoryToKeys.computeIfAbsent(category.toLowerCase(), ignored -> ConcurrentHashMap.newKeySet()).add(alias);
        }
    }

    @Nullable
    public IAGlyph get(@NotNull String alias) {
        String key = aliasToKey.getOrDefault(alias.toLowerCase(), alias);
        return glyphs.get(key);
    }

    @NotNull
    public IAGlyph require(@NotNull String alias) {
        IAGlyph glyph = get(alias);
        if (glyph == null) {
            throw new IllegalArgumentException("Glyph not registered: " + alias);
        }
        return glyph;
    }

    public boolean has(@NotNull String alias) {
        return glyphs.containsKey(alias) || aliasToKey.containsKey(alias.toLowerCase());
    }

    @NotNull
    public Collection<IAGlyph> getByCategory(@NotNull String category) {
        Set<String> keys = categoryToKeys.get(category.toLowerCase());
        if (keys == null) {
            return List.of();
        }
        List<IAGlyph> result = new ArrayList<>();
        for (String key : keys) {
            IAGlyph glyph = glyphs.get(key);
            if (glyph != null) {
                result.add(glyph);
            }
        }
        return result;
    }

    @NotNull
    public Set<String> getCategories() {
        return Collections.unmodifiableSet(categoryToKeys.keySet());
    }

    @NotNull
    public Set<String> getAliases() {
        return Collections.unmodifiableSet(glyphs.keySet());
    }

    public void unregister(@NotNull String alias) {
        glyphs.remove(alias);
        aliasToKey.remove(alias.toLowerCase());
        categoryToKeys.values().forEach(set -> set.remove(alias));
    }

    public void clear() {
        glyphs.clear();
        aliasToKey.clear();
        categoryToKeys.clear();
    }

    public int size() {
        return glyphs.size();
    }
}
