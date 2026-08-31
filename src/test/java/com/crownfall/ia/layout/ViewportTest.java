package com.crownfall.ia.layout;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ViewportTest {

    @Test
    void slotsCoverTheRectangle() {
        int[] slots = Viewport.slots(1, 2, 1, 2);
        assertThat(slots).containsExactly(10, 11, 19, 20);
    }

    @Test
    void verticalIndexFillsRowsLeftToRight() {
        // width 3, first visible row at scroll 1
        assertThat(Viewport.verticalContentIndex(1, 3, 0, 0, 20)).isEqualTo(3);
        assertThat(Viewport.verticalContentIndex(1, 3, 0, 2, 20)).isEqualTo(5);
        assertThat(Viewport.verticalContentIndex(0, 3, 0, 0, 0)).isEqualTo(-1);
    }

    @Test
    void horizontalIndexFillsColumnsTopToBottom() {
        // height 2, scroll 1 column, cell (row 1, col 0) of the viewport
        assertThat(Viewport.horizontalContentIndex(1, 2, 1, 0, 20)).isEqualTo(3);
        assertThat(Viewport.horizontalContentIndex(0, 2, 0, 1, 20)).isEqualTo(2);
    }

    @Test
    void maxOffsets() {
        assertThat(Viewport.maxVerticalOffset(10, 5, 2)).isZero(); // 2 content rows, 2 viewport rows
        assertThat(Viewport.maxVerticalOffset(11, 5, 2)).isEqualTo(1);
        assertThat(Viewport.maxHorizontalOffset(6, 2, 2)).isEqualTo(1); // 3 cols, 2 visible
        assertThat(Viewport.maxHorizontalOffset(4, 2, 2)).isZero();
    }

    @Test
    void clampOffset() {
        assertThat(Viewport.clampOffset(-4, 3)).isZero();
        assertThat(Viewport.clampOffset(9, 3)).isEqualTo(3);
    }
}
