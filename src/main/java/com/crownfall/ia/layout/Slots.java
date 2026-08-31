package com.crownfall.ia.layout;

/**
 * Slot geometry for chest inventories. Results are plain int arrays so layout code stays
 * allocation-light: {@code Slots.border(6)} instead of a handwritten list of magic numbers.
 */
public final class Slots {

    public static final int COLUMNS = 9;

    private Slots() {
    }

    public static int at(int row, int column) {
        return row * COLUMNS + column;
    }

    public static int rowOf(int slot) {
        return slot / COLUMNS;
    }

    public static int columnOf(int slot) {
        return slot % COLUMNS;
    }

    public static int[] row(int row) {
        int[] slots = new int[COLUMNS];
        for (int column = 0; column < COLUMNS; column++) {
            slots[column] = at(row, column);
        }
        return slots;
    }

    public static int[] column(int rows, int column) {
        int[] slots = new int[rows];
        for (int row = 0; row < rows; row++) {
            slots[row] = at(row, column);
        }
        return slots;
    }

    public static int[] border(int rows) {
        if (rows <= 2) {
            return all(rows);
        }
        int[] slots = new int[COLUMNS * 2 + (rows - 2) * 2];
        int index = 0;
        for (int column = 0; column < COLUMNS; column++) {
            slots[index++] = at(0, column);
            slots[index++] = at(rows - 1, column);
        }
        for (int row = 1; row < rows - 1; row++) {
            slots[index++] = at(row, 0);
            slots[index++] = at(row, COLUMNS - 1);
        }
        return slots;
    }

    public static int[] inner(int rows) {
        if (rows <= 2) {
            return new int[0];
        }
        int[] slots = new int[(rows - 2) * (COLUMNS - 2)];
        int index = 0;
        for (int row = 1; row < rows - 1; row++) {
            for (int column = 1; column < COLUMNS - 1; column++) {
                slots[index++] = at(row, column);
            }
        }
        return slots;
    }

    public static int[] all(int rows) {
        int[] slots = new int[rows * COLUMNS];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = i;
        }
        return slots;
    }

    public static int[] range(int fromInclusive, int toInclusive) {
        if (toInclusive < fromInclusive) {
            return new int[0];
        }
        int[] slots = new int[toInclusive - fromInclusive + 1];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = fromInclusive + i;
        }
        return slots;
    }

    public static int centre(int row) {
        return at(row, COLUMNS / 2);
    }

    public static int size(int rows) {
        return clampRows(rows) * COLUMNS;
    }

    public static int clampRows(int rows) {
        return Math.max(1, Math.min(6, rows));
    }
}
