package com.crownfall.ia.layout;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlotMaskTest {

    @Test
    void storageSlotsAreWritableAndChromeIsLocked() {
        SlotMask mask = SlotMask.storage(27, 10, 11, 12);
        assertThat(mask.writable(10)).isTrue();
        assertThat(mask.writable(11)).isTrue();
        assertThat(mask.isLocked(0)).isTrue();
        assertThat(mask.isLocked(13)).isTrue();
        assertThat(mask.writableCount()).isEqualTo(3);
        assertThat(mask.writableSlots()).containsExactly(10, 11, 12);
    }

    @Test
    void outOfRangeSlotsAreIgnored() {
        SlotMask mask = SlotMask.storage(9, -1, 0, 8, 9, 99);
        assertThat(mask.writableCount()).isEqualTo(2);
        assertThat(mask.writable(0)).isTrue();
        assertThat(mask.writable(8)).isTrue();
    }

    @Test
    void lockedMaskHasNoWritableSlots() {
        SlotMask mask = SlotMask.locked(54);
        assertThat(mask.writableCount()).isZero();
        assertThat(mask.writable(13)).isFalse();
    }
}
