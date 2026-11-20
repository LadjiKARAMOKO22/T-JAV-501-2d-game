package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.thronerush.model.Arena;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;

/**
 * Scénarios complets chute / réapparition sur l'écran +2 de castle.tmx (x 3200 à 3840),
 * dont le trou va de x = 3520 à 3568 avec sa zone « mort » de y = 0 à 32.
 */
class RefereeTest {
    private static final Arena SCREEN_PLUS_2 = new Arena(
            List.of(new Box(3200f, 0f, 320f, 48f), new Box(3568f, 0f, 272f, 48f)),
            List.of(),
            List.of(new Box(3520f, 0f, 48f, 32f)));
    /** Bords de réapparition de l'écran +2 : corps à 32 px des bords, donc centre à 42 px. */
    private static final float LEFT_EDGE = 3242f;
    private static final float RIGHT_EDGE = 3798f;

    private Match match;
    private Referee referee;

    @BeforeEach
    void setUp() {
        match = new Match(PlayerId.P1);
        match.followPriority(3300f);   // la caméra est sur l'écran +2
        referee = new Referee(match, new RespawnPolicy(48f));
    }

    @Test
    void priorityPlayerFallsAndRespawnsAtOnceOnTheSideHeCameFrom() {
        Fighter knight1 = Fighters.knight(3544f, 20f, true, SCREEN_PLUS_2);   // dans la zone « mort »
        Fighter knight2 = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);

        referee.update(knight1, knight2);

        assertEquals(PlayerId.P2, match.getPriority());
        assertEquals(2, match.getCurrentScreen());
        assertEquals(LEFT_EDGE, knight1.getX(), 0.001f);
        assertEquals(48f, knight1.getY(), 0.001f);
        assertTrue(knight1.isFacingRight());
        assertTrue(knight1.isProtected());
        assertEquals(3700f, knight2.getX(), 0.001f);         // le survivant n'est pas déplacé
        assertFalse(knight2.isProtected());
    }

    @Test
    void opponentFallsAndRespawnsOnHisSideWhilePriorityIsKept() {
        Fighter knight1 = Fighters.knight(3300f, 48f, true, SCREEN_PLUS_2);
        Fighter knight2 = Fighters.knight(3544f, 20f, false, SCREEN_PLUS_2);

        referee.update(knight1, knight2);

        assertEquals(PlayerId.P1, match.getPriority());
        assertEquals(RIGHT_EDGE, knight2.getX(), 0.001f);
        assertFalse(knight2.isFacingRight());
        assertTrue(knight2.isProtected());
    }

    @Test
    void fallingThroughTheHoleIsDetectedFrameAfterFrame() {
        Fighter knight1 = Fighters.knight(3544f, 48f, true, SCREEN_PLUS_2);   // au-dessus du trou
        Fighter knight2 = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);
        for (int i = 0; i < 60 && match.getPriority() == PlayerId.P1; i++) {
            knight1.update(1f / 60f);
            referee.update(knight1, knight2);
        }
        assertEquals(PlayerId.P2, match.getPriority());
        assertEquals(LEFT_EDGE, knight1.getX(), 0.001f);
    }

    @Test
    void bothFallingRespawnFacingEachOther() {
        Fighter knight1 = Fighters.knight(3540f, 20f, true, SCREEN_PLUS_2);
        Fighter knight2 = Fighters.knight(3548f, 20f, false, SCREEN_PLUS_2);

        referee.update(knight1, knight2);

        assertEquals(PlayerId.P1, match.getPriority());      // la mort de J2, traitée en dernier, décide
        assertEquals(LEFT_EDGE, knight1.getX(), 0.001f);
        assertTrue(knight1.isFacingRight());
        assertEquals(RIGHT_EDGE, knight2.getX(), 0.001f);
        assertFalse(knight2.isFacingRight());
        assertTrue(knight1.isProtected());
        assertTrue(knight2.isProtected());
    }

    @Test
    void enteringANewScreenRespawnsTheOpponentAhead() {
        Match fresh = new Match(PlayerId.P1);
        Referee freshReferee = new Referee(fresh, new RespawnPolicy(48f));
        Fighter knight1 = Fighters.knight(2600f, 48f, 48f, true);        // vient d'entrer sur l'écran +1
        Fighter knight2 = Fighters.knight(2300f, 48f, 48f, false);

        freshReferee.update(knight1, knight2);

        assertEquals(1, fresh.getCurrentScreen());
        assertEquals(3158f, knight2.getX(), 0.001f);
        assertFalse(knight2.isProtected());               // simple replacement : pas de protection
    }

    @Test
    void nothingMovesWithoutFallOrScreenChange() {
        Fighter knight1 = Fighters.knight(3300f, 48f, true, SCREEN_PLUS_2);
        Fighter knight2 = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);

        referee.update(knight1, knight2);

        assertEquals(3300f, knight1.getX(), 0.001f);
        assertEquals(3700f, knight2.getX(), 0.001f);
        assertFalse(knight1.isProtected());
        assertFalse(knight2.isProtected());
    }

    @Test
    void rejectsMissingCollaborators() {
        assertThrows(IllegalArgumentException.class, () -> new Referee(null, new RespawnPolicy(48f)));
        assertThrows(IllegalArgumentException.class, () -> new Referee(match, null));
    }
}
