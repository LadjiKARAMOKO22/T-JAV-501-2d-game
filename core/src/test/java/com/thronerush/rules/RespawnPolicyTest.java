package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.thronerush.model.AttackHeight;
import com.thronerush.model.Fighter;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;

class RespawnPolicyTest {
    /** Seule la largeur de son corps compte pour le calcul du point de réapparition. */
    private static final Fighter RETURNING = Fighters.knight(0f, 48f, 48f);

    @Test
    void respawnsAtRightEdgeWhenP1HasPriority() {
        // Écran +1 : x de 2560 à 3200, bord droit moins la marge de 48.
        assertEquals(3158f, RespawnPolicy.respawnX(1, PlayerId.P1, RETURNING), 0.001f);
        assertFalse(RespawnPolicy.respawnFacingRight(PlayerId.P1));
    }

    @Test
    void respawnsAtLeftEdgeWhenP2HasPriority() {
        // Écran -1 : x de 1280 à 1920, bord gauche plus la marge de 48.
        assertEquals(1322f, RespawnPolicy.respawnX(-1, PlayerId.P2, RETURNING), 0.001f);
        assertTrue(RespawnPolicy.respawnFacingRight(PlayerId.P2));
    }

    @Test
    void lastScreenRespawnStaysBeforeTheThrone() {
        // La zone victoire de J1 commence en x = 4448 : l'adversaire réapparaît juste devant.
        assertTrue(RespawnPolicy.respawnX(3, PlayerId.P1, RETURNING) < 4448f);
        assertTrue(RespawnPolicy.respawnX(-3, PlayerId.P2, RETURNING) > 32f);
    }

    @Test
    void respawnAheadMovesOpponentAndClearsItsActions() {
        Fighter opponent = Fighters.knight(2400f, 48f, 48f, false);
        opponent.attack(AttackHeight.MID);
        new RespawnPolicy(48f).respawnAhead(opponent, PlayerId.P1, 1);

        assertEquals(3158f, opponent.getX(), 0.001f);
        assertEquals(48f, opponent.getY(), 0.001f);
        assertFalse(opponent.isFacingRight());
        assertFalse(opponent.isAttacking());
        assertFalse(opponent.isMoving());
    }

    @Test
    void rejectsNullArguments() {
        RespawnPolicy policy = new RespawnPolicy(48f);
        Fighter knight = Fighters.knight(0f, 48f, 48f);
        assertThrows(IllegalArgumentException.class, () -> policy.respawnAhead(null, PlayerId.P1, 0));
        assertThrows(IllegalArgumentException.class, () -> policy.respawnAhead(knight, null, 0));
    }
}
