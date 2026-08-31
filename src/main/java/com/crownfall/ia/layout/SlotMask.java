package com.crownfall.ia.layout;

/**
 * Bit mask of writable vs locked slots for storage GUIs.
 */
public final class SlotMask {

    private final boolean[] writable;
    private final int writableCount;

    private SlotMask(boolean[] writable, int writableCount) {
        this.writable = writable;
        this.writableCount = writableCount;
    }

    public static SlotMask locked(int size) {
        return new SlotMask(new boolean[Math.max(0, size)], 0);
    }

    public static SlotMask storage(int size, int... storageSlots) {
        boolean[] writable = new boolean[Math.max(0, size)];
        int count = 0;
        if (storageSlots != null) {
            for (int slot : storageSlots) {
                if (slot >= 0 && slot < writable.length && !writable[slot]) {
                    writable[slot] = true;
                    count++;
                }
            }
        }
        return new SlotMask(writable, count);
    }

    public boolean writable(int slot) {
        return slot >= 0 && slot < writable.length && writable[slot];
    }

    public boolean isLocked(int slot) {
        return !writable(slot);
    }

    public int size() {
        return writable.length;
    }

    public int writableCount() {
        return writableCount;
    }

    public int[] writableSlots() {
        int[] slots = new int[writableCount];
        int index = 0;
        for (int i = 0; i < writable.length; i++) {
            if (writable[i]) {
                slots[index++] = i;
            }
        }
        return slots;
    }
}
