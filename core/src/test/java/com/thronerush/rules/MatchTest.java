package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.thronerush.model.PlayerId;

class MatchTest {

    @Test
    void screenIndexMatchesTiledLayout() {
        assertEquals(-3, Match.screenIndexAt(0f));
        assertEquals(-1, Match.screenIndexAt(1919f));
        assertEquals(0, Match.screenIndexAt(1920f));
        assertEquals(0, Match.screenIndexAt(2240f));
        assertEquals(3, Match.screenIndexAt(4479f));
    }

    @Test
    void screenIndexIsClampedOutsideTheArena() {
        assertEquals(-3, Match.screenIndexAt(-500f));
        assertEquals(3, Match.screenIndexAt(9000f));
    }

    @Test
    void screenCenterOfScreenZeroIsMapCenter() {
        assertEquals(2240f, Match.screenCenterX(0), 0.001f);
        assertEquals(320f, Match.screenCenterX(-3), 0.001f);
    }

    @Test
    void cameraFollowsPriorityPlayer() {
        Match match = new Match(PlayerId.P1);
        assertEquals(0, match.getCurrentScreen());
        match.followPriority(2600f);
        assertEquals(1, match.getCurrentScreen());
    }

    @Test
    void followPriorityReportsOnlyForwardScreenChanges() {
        Match match = new Match(PlayerId.P1);
        assertFalse(match.followPriority(2500f));   // reste sur l'écran 0
        assertTrue(match.followPriority(2600f));    // J1 avance vers la droite : écran +1
        assertFalse(match.followPriority(2500f));   // recul sur l'écran 0
        assertTrue(match.followPriority(2600f));    // il repasse : nouvelle réapparition
    }

    @Test
    void followPriorityForwardIsLeftForP2() {
        Match match = new Match(PlayerId.P2);
        assertFalse(match.followPriority(2600f));   // vers la droite : recul pour J2
        assertTrue(match.followPriority(2500f));
        assertTrue(match.followPriority(1900f));    // écran -1
    }

    @Test
    void onlyPriorityPlayerCanWin() {
        Match match = new Match(PlayerId.P1);
        assertFalse(match.reachGoal(PlayerId.P2));
        assertFalse(match.isOver());
        assertTrue(match.reachGoal(PlayerId.P1));
        assertEquals(PlayerId.P1, match.getWinner());
    }

    @Test
    void priorityIsFrozenOnceMatchIsOver() {
        Match match = new Match(PlayerId.P1);
        match.reachGoal(PlayerId.P1);
        match.givePriority(PlayerId.P2);
        assertEquals(PlayerId.P1, match.getPriority());
    }

    @Test
    void respawnCountdownEndsAfterDelay() {
        Match match = new Match(PlayerId.P1);
        match.startRespawn(PlayerId.P2, 3f);
        match.update(1f);
        assertEquals(PlayerId.P2, match.getRespawningPlayer());
        assertEquals(2f, match.getRespawnRemaining(), 0.001f);
        match.update(2.5f);
        // L'identité reste disponible jusqu'au placement effectif, qui peut devoir être reporté.
        assertEquals(PlayerId.P2, match.getRespawningPlayer());
        assertTrue(match.isRespawnReady());
        assertEquals(0f, match.getRespawnRemaining(), 0.001f);
        match.completeRespawn(PlayerId.P2);
        assertNull(match.getRespawningPlayer());
    }

    @Test
    void startsWithoutPriorityAndCannotWinBeforeFirstKill() {
        Match match = new Match();
        assertNull(match.getPriority());
        assertNull(new Match(null).getPriority());
        assertFalse(match.reachGoal(PlayerId.P1));
        assertFalse(match.reachGoal(PlayerId.P2));
        assertFalse(match.reachGoal(null));
        match.followPriority(4000f);
        assertEquals(0, match.getCurrentScreen());
        assertThrows(IllegalArgumentException.class, () -> match.givePriority(null));
    }

    @Test
    void killGivesPriorityToOpponentWithoutCountdown() {
        Match match = new Match(PlayerId.P1);
        assertTrue(match.kill(PlayerId.P1));
        assertEquals(PlayerId.P2, match.getPriority());
        assertNull(match.getRespawningPlayer());
        assertTrue(match.kill(PlayerId.P2));
        assertEquals(PlayerId.P1, match.getPriority());
    }

    @Test
    void noKillOnceMatchIsOver() {
        Match match = new Match(PlayerId.P1);
        match.reachGoal(PlayerId.P1);
        assertFalse(match.kill(PlayerId.P2));
        assertThrows(IllegalArgumentException.class, () -> match.kill(null));
    }
}
