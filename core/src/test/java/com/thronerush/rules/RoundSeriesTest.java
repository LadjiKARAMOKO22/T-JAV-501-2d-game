package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.thronerush.model.PlayerId;

class RoundSeriesTest {

    @Test
    void majorityOfRoundsIsNeeded() {
        assertEquals(1, RoundSeries.winsNeeded(1));
        assertEquals(2, RoundSeries.winsNeeded(3));
        assertEquals(3, RoundSeries.winsNeeded(5));
    }

    @Test
    void evenOrNonPositiveRoundCountsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RoundSeries(0));
        assertThrows(IllegalArgumentException.class, () -> new RoundSeries(2));
        assertThrows(IllegalArgumentException.class, () -> new RoundSeries(-3));
    }

    @Test
    void singleRoundEndsOnFirstWin() {
        RoundSeries series = new RoundSeries(1);
        series.recordWin(PlayerId.P2);
        assertTrue(series.isOver());
        assertEquals(PlayerId.P2, series.getChampion());
    }

    @Test
    void bestOfThreeGoesOnUntilTwoWins() {
        RoundSeries series = new RoundSeries(3);
        assertEquals(1, series.getCurrentRound());

        series.recordWin(PlayerId.P1);
        series.recordWin(PlayerId.P2);
        assertFalse(series.isOver());
        assertNull(series.getChampion());
        assertEquals(3, series.getCurrentRound());

        series.recordWin(PlayerId.P1);
        assertTrue(series.isOver());
        assertEquals(PlayerId.P1, series.getChampion());
        assertEquals(2, series.getWins(PlayerId.P1));
        assertEquals(1, series.getWins(PlayerId.P2));
    }

    @Test
    void noWinCanBeRecordedAfterTheEnd() {
        RoundSeries series = new RoundSeries(1);
        series.recordWin(PlayerId.P1);
        assertThrows(IllegalStateException.class, () -> series.recordWin(PlayerId.P2));
    }

    @Test
    void nullWinnerIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new RoundSeries(3).recordWin(null));
    }
}
