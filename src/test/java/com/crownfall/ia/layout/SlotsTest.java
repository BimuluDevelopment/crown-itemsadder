package com.crownfall.ia.layout;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SlotsTest {

    @Test
    void atMapsRowAndColumn() {
        assertThat(Slots.at(0, 0)).isZero();
        assertThat(Slots.at(1, 8)).isEqualTo(17);
        assertThat(Slots.at(5, 4)).isEqualTo(49);
    }

    @Test
    void innerOfSixRowsIsTheUsualContentArea() {
        int[] inner = Slots.inner(6);
        assertThat(inner).hasSize(28);
        assertThat(inner[0]).isEqualTo(Slots.at(1, 1));
        assertThat(inner[inner.length - 1]).isEqualTo(Slots.at(4, 7));
    }

    @Test
    void borderDoesNotIncludeInnerSlots() {
        int[] border = Slots.border(3);
        assertThat(border).contains(0, 8, 9, 17, 18, 26);
        assertThat(border).doesNotContain(Slots.at(1, 4));
    }

    @Test
    void rangeIsInclusive() {
        assertThat(Slots.range(10, 12)).containsExactly(10, 11, 12);
        assertThat(Slots.range(5, 4)).isEmpty();
    }

    @Test
    void sizeClampsRows() {
        assertThat(Slots.size(0)).isEqualTo(9);
        assertThat(Slots.size(6)).isEqualTo(54);
        assertThat(Slots.size(99)).isEqualTo(54);
    }
}
