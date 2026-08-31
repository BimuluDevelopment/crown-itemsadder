package com.crownfall.ia.layout;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TickIntervalTest {

    @Test
    void firesWhenAccumulatedTimeReachesInterval() {
        TickInterval clock = new TickInterval(4);
        assertThat(clock.due(2)).isFalse();
        assertThat(clock.due(2)).isTrue();
        assertThat(clock.due(2)).isFalse();
        assertThat(clock.due(2)).isTrue();
    }

    @Test
    void zeroIntervalNeverFires() {
        TickInterval clock = new TickInterval(0);
        assertThat(clock.animated()).isFalse();
        assertThat(clock.due(100)).isFalse();
    }

    @Test
    void resetClearsAccumulator() {
        TickInterval clock = new TickInterval(5);
        assertThat(clock.due(4)).isFalse();
        clock.reset();
        assertThat(clock.due(4)).isFalse();
        assertThat(clock.due(1)).isTrue();
    }
}
