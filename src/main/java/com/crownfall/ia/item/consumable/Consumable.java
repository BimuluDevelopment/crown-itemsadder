package com.crownfall.ia.item.consumable;

import com.crownfall.ia.item.CustomItem;
import com.crownfall.ia.item.action.ActionTrigger;
import com.crownfall.ia.util.TextUtil;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Builder that produces a {@link CustomItem} with a {@link ActionTrigger#CONSUME} action.
 */
public final class Consumable {

    private final String iaNamespacedId;
    private double healAmount;
    private int feedAmount;
    private float saturation;
    private final List<PotionEffect> potionEffects = new ArrayList<>();
    private String consumeMessage;
    private Sound sound;
    private float soundVolume = 1.0f;
    private float soundPitch = 1.0f;
    private boolean removeOnConsume = true;
    private int removeAmount = 1;
    private Consumer<Player> customEffect;
    private long cooldownMs;
    private String cooldownMessage;

    private Consumable(@NotNull String iaNamespacedId) {
        this.iaNamespacedId = iaNamespacedId;
    }

    @NotNull
    public static Consumable create(@NotNull String iaNamespacedId) {
        return new Consumable(iaNamespacedId);
    }

    @NotNull
    public Consumable healAmount(double amount) {
        this.healAmount = amount;
        return this;
    }

    @NotNull
    public Consumable feedAmount(int amount) {
        this.feedAmount = amount;
        return this;
    }

    @NotNull
    public Consumable saturation(float saturation) {
        this.saturation = saturation;
        return this;
    }

    @NotNull
    public Consumable potionEffect(@NotNull PotionEffectType type, int durationTicks, int amplifier) {
        this.potionEffects.add(new PotionEffect(type, durationTicks, amplifier, true, false, true));
        return this;
    }

    @NotNull
    public Consumable potionEffect(@NotNull PotionEffect effect) {
        this.potionEffects.add(effect);
        return this;
    }

    @NotNull
    public Consumable consumeMessage(@NotNull String miniMessage) {
        this.consumeMessage = miniMessage;
        return this;
    }

    @NotNull
    public Consumable sound(@NotNull Sound sound) {
        this.sound = sound;
        return this;
    }

    @NotNull
    public Consumable sound(@NotNull Sound sound, float volume, float pitch) {
        this.sound = sound;
        this.soundVolume = volume;
        this.soundPitch = pitch;
        return this;
    }

    @NotNull
    public Consumable removeOnConsume(boolean remove) {
        this.removeOnConsume = remove;
        return this;
    }

    @NotNull
    public Consumable removeAmount(int amount) {
        this.removeAmount = amount;
        return this;
    }

    @NotNull
    public Consumable customEffect(@NotNull Consumer<Player> effect) {
        this.customEffect = effect;
        return this;
    }

    @NotNull
    public Consumable cooldown(long millis, @Nullable String cooldownMsg) {
        this.cooldownMs = millis;
        this.cooldownMessage = cooldownMsg;
        return this;
    }

    @NotNull
    public CustomItem build() {
        CustomItem item = CustomItem.create(iaNamespacedId);
        item.onAction(ActionTrigger.CONSUME, (player, itemStack, event) -> apply(player, itemStack));
        if (cooldownMs > 0) {
            item.withCooldown(ActionTrigger.CONSUME, cooldownMs, cooldownMessage);
        }
        return item;
    }

    private void apply(@NotNull Player player, @NotNull ItemStack itemStack) {
        if (healAmount > 0) {
            var attribute = player.getAttribute(Attribute.MAX_HEALTH);
            double max = attribute == null ? 20.0 : attribute.getValue();
            player.setHealth(Math.min(player.getHealth() + healAmount, max));
        }
        if (feedAmount > 0) {
            player.setFoodLevel(Math.min(player.getFoodLevel() + feedAmount, 20));
        }
        if (saturation > 0) {
            player.setSaturation(Math.min(player.getSaturation() + saturation, (float) player.getFoodLevel()));
        }
        for (PotionEffect effect : potionEffects) {
            player.addPotionEffect(effect);
        }
        if (sound != null) {
            player.playSound(player.getLocation(), sound, soundVolume, soundPitch);
        }
        if (consumeMessage != null) {
            player.sendMessage(TextUtil.parse(player, consumeMessage));
        }
        if (customEffect != null) {
            customEffect.accept(player);
        }
        if (removeOnConsume) {
            itemStack.setAmount(Math.max(0, itemStack.getAmount() - removeAmount));
        }
    }
}
