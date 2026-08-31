package com.crownfall.ia.menu;

import com.crownfall.ia.menu.slot.SlotPattern;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SlotPatternTest {

    @Test
    void mapsCharactersToChestSlots() {
        SlotPattern pattern = SlotPattern.create(
                "XXXXXXXXX",
                "X#######X",
                "XXXXXXXXX"
        );
        assertThat(pattern.getRows()).isEqualTo(3);
        assertThat(pattern.getSize()).isEqualTo(27);
        assertThat(pattern.getSlots('#')).containsExactly(10, 11, 12, 13, 14, 15, 16);
        assertThat(pattern.getChar(13)).contains('#');
        assertThat(pattern.getChar(0)).contains('X');
    }

    @Test
    void rejectsInvalidRowCounts() {
        assertThatThrownBy(() -> SlotPattern.create())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> SlotPattern.create("X", "X", "X", "X", "X", "X", "X"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
