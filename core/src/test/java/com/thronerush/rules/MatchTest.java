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
        assertNull(match.getRespawningPlayer());
        assertEquals(0f, match.getRespawnRemaining(), 0.001f);
    }

    @Test
    void rejectsNullPriority() {
        assertThrows(IllegalArgumentException.class, () -> new Match(null));
    }
}
