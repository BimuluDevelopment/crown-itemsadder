package com.crownfall.ia.layout;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaginationTest {

    @Test
    void pageCountRoundsUpAndNeverZero() {
        assertThat(Pagination.pageCount(0, 7)).isEqualTo(1);
        assertThat(Pagination.pageCount(7, 7)).isEqualTo(1);
        assertThat(Pagination.pageCount(8, 7)).isEqualTo(2);
        assertThat(Pagination.pageCount(21, 7)).isEqualTo(3);
    }

    @Test
    void clampPageStaysInRange() {
        assertThat(Pagination.clampPage(-3, 20, 7)).isZero();
        assertThat(Pagination.clampPage(99, 20, 7)).isEqualTo(Pagination.maxPage(20, 7));
        assertThat(Pagination.clampPage(1, 20, 7)).isEqualTo(1);
    }

    @Test
    void startIndexIsPageTimesPerPage() {
        assertThat(Pagination.startIndex(0, 21)).isZero();
        assertThat(Pagination.startIndex(2, 21)).isEqualTo(42);
    }
}
