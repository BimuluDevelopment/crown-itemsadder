package com.crownfall.ia.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MiniMessage parsing with an optional PlaceholderAPI pass.
 *
 * <p>Constant strings (menu titles, lore, button names) are parsed thousands of times a second
 * across a full server, so parses with no placeholders go through a bounded cache. Parses that
 * carry a player or extra resolvers bypass it.</p>
 */
public final class TextUtil {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer SECTION = LegacyComponentSerializer.legacySection();
    private static final int CACHE_LIMIT = 8_192;
    private static final ConcurrentHashMap<String, Component> PARSE_CACHE = new ConcurrentHashMap<>();

    private static Boolean papiEnabled;

    private TextUtil() {
    }

    @NotNull
    public static Component parse(@NotNull String text, @NotNull TagResolver... resolvers) {
        return parse(null, text, resolvers);
    }

    @NotNull
    public static Component parse(@Nullable Player player, @NotNull String text, @NotNull TagResolver... resolvers) {
        String processed = processPlaceholders(player, text);
        if (resolvers.length == 0 && player == null) {
            return cached(processed);
        }
        if (resolvers.length == 0) {
            return MINI.deserialize(processed);
        }
        return MINI.deserialize(processed, resolvers);
    }

    @NotNull
    public static Component parse(@NotNull String text, @NotNull Map<String, String> placeholders) {
        if (placeholders.isEmpty()) {
            return parse(text);
        }
        TagResolver[] resolvers = new TagResolver[placeholders.size()];
        int index = 0;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            resolvers[index++] = Placeholder.unparsed(entry.getKey(), String.valueOf(entry.getValue()));
        }
        return MINI.deserialize(text, resolvers);
    }

    @NotNull
    public static List<Component> parseList(@Nullable Player player, @NotNull List<String> lines,
                                            @NotNull TagResolver... resolvers) {
        List<Component> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            out.add(item(parse(player, line, resolvers)));
        }
        return out;
    }

    /** Strips the italic default the vanilla client applies to item names and lore. */
    @NotNull
    public static Component item(@NotNull Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    @NotNull
    public static String toLegacy(@NotNull Component component) {
        return SECTION.serialize(component);
    }

    @NotNull
    public static MiniMessage miniMessage() {
        return MINI;
    }

    public static boolean isPapiEnabled() {
        Boolean cached = papiEnabled;
        if (cached != null) {
            return cached;
        }
        try {
            papiEnabled = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
        } catch (Throwable ignored) {
            papiEnabled = false;
        }
        return papiEnabled;
    }

    public static void invalidateCache() {
        PARSE_CACHE.clear();
    }

    @NotNull
    private static Component cached(@NotNull String text) {
        if (text.isEmpty()) {
            return Component.empty();
        }
        Component existing = PARSE_CACHE.get(text);
        if (existing != null) {
            return existing;
        }
        if (PARSE_CACHE.size() >= CACHE_LIMIT) {
            PARSE_CACHE.clear();
        }
        Component parsed = MINI.deserialize(text);
        PARSE_CACHE.put(text, parsed);
        return parsed;
    }

    @NotNull
    private static String processPlaceholders(@Nullable Player player, @NotNull String text) {
        if (player == null || !isPapiEnabled()) {
            return text;
        }
        try {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(player, text);
        } catch (Throwable ignored) {
            return text;
        }
    }
}
