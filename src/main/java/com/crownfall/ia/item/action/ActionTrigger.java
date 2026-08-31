package com.crownfall.ia.item.action;

/**
 * When a {@link ItemAction} on a registered custom item should fire.
 */
public enum ActionTrigger {

    RIGHT_CLICK,
    LEFT_CLICK,
    SHIFT_RIGHT_CLICK,
    SHIFT_LEFT_CLICK,
    DROP,
    INVENTORY_TICK,
    ARMOR_EQUIP,
    ARMOR_UNEQUIP,
    ARMOR_TICK,
    CONSUME,
    ATTACK_ENTITY,
    DAMAGE_TAKEN,
    BREAK_BLOCK,
    PLACE_BLOCK
}
