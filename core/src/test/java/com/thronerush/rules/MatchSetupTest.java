package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.thronerush.config.MapChoice;
import com.thronerush.model.FighterClass;
import com.thronerush.model.PlayerId;

class MatchSetupTest {

    @Test
    void defaultsKeepTheHistoricMatchup() {
        MatchSetup setup = new MatchSetup();
        assertEquals(MatchSetup.DEFAULT_ROUNDS, setup.getRounds());
        assertEquals(FighterClass.KNIGHT, setup.getFighter(PlayerId.P1));
        assertEquals(FighterClass.SPEARMAN, setup.getFighter(PlayerId.P2));
        assertEquals(MapChoice.CHATEAU, setup.getMap());
    }

    @Test
    void everyProposedRoundCountIsAccepted() {
        MatchSetup setup = new MatchSetup();
        for (int rounds : MatchSetup.ROUND_OPTIONS) {
            setup.setRounds(rounds);
            assertEquals(rounds, setup.getRounds());
            // Une série doit pouvoir être créée avec chaque valeur proposée.
            assertEquals(rounds, new RoundSeries(rounds).getRounds());
        }
    }

    @Test
    void unproposedRoundCountIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MatchSetup().setRounds(2));
    }

    @Test
    void playersChooseTheirClassIndependently() {
        MatchSetup setup = new MatchSetup();
        setup.setFighter(PlayerId.P2, FighterClass.KNIGHT);
        assertEquals(FighterClass.KNIGHT, setup.getFighter(PlayerId.P1));
        assertEquals(FighterClass.KNIGHT, setup.getFighter(PlayerId.P2));
    }

    @Test
    void nullChoicesAreRejected() {
        MatchSetup setup = new MatchSetup();
        assertThrows(IllegalArgumentException.class, () -> setup.setFighter(null, FighterClass.KNIGHT));
        assertThrows(IllegalArgumentException.class, () -> setup.setFighter(PlayerId.P1, null));
        assertThrows(IllegalArgumentException.class, () -> setup.setMap(null));
    }
}
