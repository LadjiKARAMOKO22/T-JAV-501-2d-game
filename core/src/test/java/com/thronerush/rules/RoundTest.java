package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Arena;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;

/** La façade d'une manche : simulation, chutes, victoire et score de la série, sans fenêtre. */
class RoundTest {
    private static final Box FLOOR = new Box(0f, 0f, 4480f, 48f);
    private static final Box THRONE_P1 = new Box(4400f, 48f, 80f, 96f);
    private static final Box THRONE_P2 = new Box(0f, 48f, 80f, 96f);
    private static final Arena ARENA = new Arena(List.of(FLOOR), List.of(), List.of(),
            Map.of(PlayerId.P1, THRONE_P1, PlayerId.P2, THRONE_P2));

    private static Round round(Fighter first, Fighter second, RoundSeries series) {
        return new Round(first, second, ARENA, 4480f, 48f, series, result -> { });
    }

    /** J1 tue J2 à l'épée, puis court jusqu'à son trône : la manche est gagnée et comptée dans la série. */
    @Test void killThenRunToTheThroneWinsTheRoundAndCountsIt() {
        Fighter first = Fighters.knight(2200f, 48f, true, ARENA);
        Fighter second = Fighters.knight(2230f, 48f, false, ARENA);
        RoundSeries series = new RoundSeries(3);
        Round round = round(first, second, series);
        assertEquals(1, round.getNumber());

        first.attack(AttackHeight.MID);
        round.advance(0.1f);
        assertTrue(second.isDead());
        assertEquals(PlayerId.P1, round.getMatch().getPriority());

        // J2 ne riposte pas : J1 traverse les écrans jusqu'à son trône.
        // La commande est répétée à chaque image, comme le clavier : elle est ignorée pendant le coup.
        for (int frame = 0; frame < 60 * 30 && !round.isOver(); frame++) {
            first.move(1);
            round.advance(1f / 60f);
        }
        assertTrue(round.isOver());
        assertEquals(PlayerId.P1, round.getMatch().getWinner());
        assertEquals(1, series.getWins(PlayerId.P1));
        assertEquals(0, series.getWins(PlayerId.P2));

        // Une manche finie ne bouge plus et ne compte pas deux fois la victoire.
        float x = first.getX();
        round.advance(1f);
        assertEquals(x, first.getX());
        assertEquals(1, series.getWins(PlayerId.P1));
    }

    @Test void noVictoryWithoutPriorityEvenOnTheThrone() {
        Fighter first = Fighters.knight(4450f, 48f, true, ARENA);
        Fighter second = Fighters.knight(4200f, 48f, false, ARENA);
        RoundSeries series = new RoundSeries(3);
        Round round = new Round(first, second, ARENA, 4480f, 48f, series, result -> { });
        // Sans priorité, personne ne peut gagner, même sur le trône.
        round.advance(1f / 60f);
        assertFalse(round.isOver());
    }

    /** Une chute passe aussi par la façade : priorité à l'adversaire et réapparition immédiate. */
    @Test void fallsAreHandledEveryFrame() {
        Arena withHole = new Arena(List.of(new Box(0f, 0f, 2240f, 48f), new Box(2288f, 0f, 2192f, 48f)),
                List.of(), List.of(new Box(2240f, 0f, 48f, 32f)));
        Fighter first = Fighters.knight(2264f, 20f, true, withHole);   // dans la zone « mort »
        Fighter second = Fighters.knight(2400f, 48f, false, withHole);
        List<CombatResult> events = new ArrayList<>();
        Round round = new Round(first, second, withHole, 4480f, 48f, new RoundSeries(1), events::add);
        round.advance(1f / 60f);
        assertEquals(PlayerId.P2, round.getMatch().getPriority());
        assertTrue(first.isProtected());
        assertFalse(first.isInDeathZone());
        assertTrue(events.isEmpty());
    }

    @Test void secondRoundKnowsItsNumber() {
        RoundSeries series = new RoundSeries(3);
        series.recordWin(PlayerId.P2);
        Round round = round(Fighters.knight(2200f, 48f, true, ARENA), Fighters.knight(2300f, 48f, false, ARENA), series);
        assertEquals(2, round.getNumber());
    }

    @Test void rejectsMissingArenaOrSeries() {
        Fighter a = Fighters.knight(0f, 48f, 48f);
        assertThrows(IllegalArgumentException.class, () -> new Round(a, a, null, 4480f, 48f, new RoundSeries(1), r -> { }));
        assertThrows(IllegalArgumentException.class, () -> new Round(a, a, ARENA, 4480f, 48f, null, r -> { }));
    }
}
