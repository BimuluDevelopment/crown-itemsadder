package com.crownfall.ia.item.armor;

import com.crownfall.ia.item.ItemRegistry;
import com.crownfall.ia.util.IAUtil;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * An armour set identified by ItemsAdder piece ids, with bonuses that fire when N pieces are worn.
 */
public final class ArmorSet {

    private final String setId;
    private String helmetId;
    private String chestplateId;
    private String leggingsId;
    private String bootsId;
    private final Map<Integer, Consumer<Player>> setBonuses = new TreeMap<>();

    private ArmorSet(@NotNull String setId) {
        this.setId = setId;
    }

    @NotNull
    public static ArmorSet create(@NotNull String setId) {
        return new ArmorSet(setId);
    }

    @NotNull
    public ArmorSet helmet(@NotNull String iaNamespacedId) {
        this.helmetId = iaNamespacedId;
        return this;
    }

    @NotNull
    public ArmorSet chestplate(@NotNull String iaNamespacedId) {
        this.chestplateId = iaNamespacedId;
        return this;
    }

    @NotNull
    public ArmorSet leggings(@NotNull String iaNamespacedId) {
        this.leggingsId = iaNamespacedId;
        return this;
    }

    @NotNull
    public ArmorSet boots(@NotNull String iaNamespacedId) {
        this.bootsId = iaNamespacedId;
        return this;
    }

    @NotNull
    public ArmorSet setBonus(int minPieces, @NotNull Consumer<Player> bonus) {
        this.setBonuses.put(Math.max(1, Math.min(4, minPieces)), bonus);
        return this;
    }

    public int countWornPieces(@NotNull Player player) {
        ItemStack[] armor = player.getInventory().getArmorContents();
        int count = 0;
        // Boots = 0, Leggings = 1, Chestplate = 2, Helmet = 3
        if (matchesPiece(piece(armor, 3), helmetId)) {
            count++;
        }
        if (matchesPiece(piece(armor, 2), chestplateId)) {
            count++;
        }
        if (matchesPiece(piece(armor, 1), leggingsId)) {
            count++;
        }
        if (matchesPiece(piece(armor, 0), bootsId)) {
            count++;
        }
        return count;
    }

    /** @deprecated use {@link #countWornPieces(Player)} — registry lookup is no longer required */
    @Deprecated
    public int countWornPieces(@NotNull Player player, @NotNull ItemRegistry registry) {
        return countWornPieces(player);
    }

    public void applyBonuses(@NotNull Player player) {
        int worn = countWornPieces(player);
        for (Map.Entry<Integer, Consumer<Player>> entry : setBonuses.entrySet()) {
            if (worn >= entry.getKey()) {
                entry.getValue().accept(player);
            }
        }
    }

    /** @deprecated use {@link #applyBonuses(Player)} */
    @Deprecated
    public void applyBonuses(@NotNull Player player, @NotNull ItemRegistry registry) {
        applyBonuses(player);
    }

    public boolean isFullSet(@NotNull Player player) {
        return countWornPieces(player) >= 4;
    }

    public boolean hasBonuses() {
        return !setBonuses.isEmpty();
    }

    @NotNull
    public Map<Integer, Consumer<Player>> bonuses() {
        return Collections.unmodifiableMap(setBonuses);
    }

    @NotNull
    public String getSetId() {
        return setId;
    }

    @Nullable
    public String getHelmetId() {
        return helmetId;
    }

    @Nullable
    public String getChestplateId() {
        return chestplateId;
    }

    @Nullable
    public String getLeggingsId() {
        return leggingsId;
    }

    @Nullable
    public String getBootsId() {
        return bootsId;
    }

    @Nullable
    private static ItemStack piece(@Nullable ItemStack[] armor, int index) {
        if (armor == null || index < 0 || index >= armor.length) {
            return null;
        }
        return armor[index];
    }

    private static boolean matchesPiece(@Nullable ItemStack armor, @Nullable String expectedId) {
        if (IAUtil.isEmpty(armor) || expectedId == null) {
            return false;
        }
        return IAUtil.getNamespacedId(armor).filter(expectedId::equals).isPresent();
    }
}
