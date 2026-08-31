package com.crownfall.ia.menu.slot;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Chest layout described as character rows.
 *
 * <pre>
 * SlotPattern.create(
 *     "XXXXXXXBX",
 *     "X#######X",
 *     "X#######X",
 *     "XLXXNXXRX"
 * );
 * </pre>
 */
public final class SlotPattern {

    private final String[] rows;
    private final Map<Character, List<Integer>> charToSlots;

    private SlotPattern(@NotNull String[] rows) {
        this.rows = rows;
        this.charToSlots = new HashMap<>();
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length() && col < 9; col++) {
                char c = line.charAt(col);
                charToSlots.computeIfAbsent(c, ignored -> new ArrayList<>()).add(row * 9 + col);
            }
        }
    }

    @NotNull
    public static SlotPattern create(@NotNull String... rows) {
        if (rows.length < 1 || rows.length > 6) {
            throw new IllegalArgumentException("Pattern must have 1-6 rows");
        }
        return new SlotPattern(rows);
    }

    @NotNull
    public List<Integer> getSlots(char character) {
        List<Integer> slots = charToSlots.get(character);
        return slots == null ? List.of() : Collections.unmodifiableList(slots);
    }

    @NotNull
    public int[] slots(char character) {
        List<Integer> list = charToSlots.get(character);
        if (list == null || list.isEmpty()) {
            return new int[0];
        }
        int[] array = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            array[i] = list.get(i);
        }
        return array;
    }

    @NotNull
    public Optional<Character> getChar(int slot) {
        int row = slot / 9;
        int col = slot % 9;
        if (row < 0 || row >= rows.length || col < 0 || col >= rows[row].length()) {
            return Optional.empty();
        }
        return Optional.of(rows[row].charAt(col));
    }

    @NotNull
    public Set<Character> getCharacters() {
        return Collections.unmodifiableSet(charToSlots.keySet());
    }

    public int getRows() {
        return rows.length;
    }

    public int getSize() {
        return rows.length * 9;
    }
}
