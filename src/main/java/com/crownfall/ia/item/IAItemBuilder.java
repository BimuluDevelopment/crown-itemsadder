package com.crownfall.ia.item;

import com.crownfall.ia.util.IAUtil;
import com.crownfall.ia.util.TextUtil;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Fluent item construction for ItemsAdder stacks and vanilla materials.
 *
 * <p>Every mutation is applied to a single {@link ItemMeta} and written back once in
 * {@link #build()}. Fetching meta, changing one field, and writing it back per call copies
 * the meta on every setter — that shows up immediately when a menu paints sixty icons.</p>
 */
public final class IAItemBuilder {

    private final ItemStack baseItem;
    private String name;
    private List<String> lore;
    private TagResolver[] tagResolvers = new TagResolver[0];
    private int amount = 1;
    private final Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
    private final Set<ItemFlag> flags = new LinkedHashSet<>();
    private boolean unbreakable;
    private Boolean glow;
    private Integer customModelData;
    private Consumer<ItemMeta> metaModifier;
    private final List<PersistentDataEntry<?>> persistentData = new ArrayList<>();

    private IAItemBuilder(@NotNull ItemStack baseItem) {
        this.baseItem = baseItem;
    }

    @NotNull
    public static IAItemBuilder custom(@NotNull String namespacedId) {
        return IAUtil.getItemStack(namespacedId)
                .map(IAItemBuilder::new)
                .orElseThrow(() -> new IllegalArgumentException("ItemsAdder item not found: " + namespacedId));
    }

    @NotNull
    public static IAItemBuilder customOrFallback(@NotNull String namespacedId, @NotNull Material fallback) {
        return IAUtil.getItemStack(namespacedId)
                .map(IAItemBuilder::new)
                .orElseGet(() -> new IAItemBuilder(new ItemStack(fallback)));
    }

    @NotNull
    public static IAItemBuilder vanilla(@NotNull Material material) {
        return new IAItemBuilder(new ItemStack(material));
    }

    @NotNull
    public static IAItemBuilder vanilla(@NotNull Material material, int amount) {
        return new IAItemBuilder(new ItemStack(material, amount));
    }

    @NotNull
    public static IAItemBuilder from(@NotNull ItemStack itemStack) {
        return new IAItemBuilder(itemStack.clone());
    }

    @NotNull
    public IAItemBuilder name(@NotNull String miniMessageName) {
        this.name = miniMessageName;
        return this;
    }

    @NotNull
    public IAItemBuilder lore(@NotNull String... lines) {
        this.lore = new ArrayList<>(Arrays.asList(lines));
        return this;
    }

    @NotNull
    public IAItemBuilder lore(@NotNull List<String> lines) {
        this.lore = new ArrayList<>(lines);
        return this;
    }

    @NotNull
    public IAItemBuilder appendLore(@NotNull String line) {
        if (this.lore == null) {
            this.lore = new ArrayList<>();
        }
        this.lore.add(line);
        return this;
    }

    @NotNull
    public IAItemBuilder insertLore(int index, @NotNull String line) {
        if (this.lore == null) {
            this.lore = new ArrayList<>();
        }
        this.lore.add(Math.min(index, this.lore.size()), line);
        return this;
    }

    @NotNull
    public IAItemBuilder tagResolvers(@NotNull TagResolver... resolvers) {
        this.tagResolvers = resolvers;
        return this;
    }

    @NotNull
    public IAItemBuilder amount(int amount) {
        this.amount = Math.max(1, amount);
        return this;
    }

    @NotNull
    public IAItemBuilder enchant(@NotNull Enchantment enchantment, int level) {
        this.enchantments.put(enchantment, level);
        return this;
    }

    @NotNull
    public IAItemBuilder flags(@NotNull ItemFlag... flags) {
        Collections.addAll(this.flags, flags);
        return this;
    }

    @NotNull
    public IAItemBuilder hideAll() {
        Collections.addAll(this.flags, ItemFlag.values());
        return this;
    }

    @NotNull
    public IAItemBuilder unbreakable(boolean unbreakable) {
        this.unbreakable = unbreakable;
        return this;
    }

    @NotNull
    public IAItemBuilder glow(boolean glow) {
        this.glow = glow;
        return this;
    }

    @NotNull
    public IAItemBuilder customModelData(int data) {
        this.customModelData = data;
        return this;
    }

    @NotNull
    public <Z> IAItemBuilder persistentData(@NotNull NamespacedKey key,
                                            @NotNull PersistentDataType<?, Z> type,
                                            @NotNull Z value) {
        this.persistentData.add(new PersistentDataEntry<>(key, type, value));
        return this;
    }

    @NotNull
    public IAItemBuilder modifyMeta(@NotNull Consumer<ItemMeta> modifier) {
        this.metaModifier = modifier;
        return this;
    }

    @NotNull
    public ItemStack build() {
        return buildInternal(null);
    }

    @NotNull
    public ItemStack buildFor(@NotNull Player player) {
        return buildInternal(player);
    }

    @NotNull
    private ItemStack buildInternal(@Nullable Player player) {
        ItemStack item = baseItem.clone();
        item.setAmount(amount);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        if (name != null) {
            meta.displayName(TextUtil.item(TextUtil.parse(player, name, tagResolvers)));
        }
        if (lore != null && !lore.isEmpty()) {
            meta.lore(TextUtil.parseList(player, lore, tagResolvers));
        }
        for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
            meta.addEnchant(entry.getKey(), entry.getValue(), true);
        }
        if (glow != null) {
            meta.setEnchantmentGlintOverride(glow);
        }
        if (!flags.isEmpty()) {
            meta.addItemFlags(flags.toArray(ItemFlag[]::new));
        }
        meta.setUnbreakable(unbreakable);
        if (customModelData != null) {
            meta.setCustomModelData(customModelData);
        }
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        for (PersistentDataEntry<?> entry : persistentData) {
            entry.apply(pdc);
        }
        if (metaModifier != null) {
            metaModifier.accept(meta);
        }
        item.setItemMeta(meta);
        return item;
    }

    private record PersistentDataEntry<Z>(NamespacedKey key, PersistentDataType<?, Z> type, Z value) {
        void apply(PersistentDataContainer pdc) {
            pdc.set(key, type, value);
        }
    }
}
