package com.thronerush.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifie la mort et la remise à zéro du modèle sans fenêtre ni ressources graphiques. */
class KnightLifecycleTest {
    /** Le décès efface la lame active et rejette toutes les intentions, même après plusieurs secondes. */
    @Test void deathIsIdempotentAndLocksEveryAction() {
        Fighter knight = Fighters.knight(100f, 48f, 48f);
        knight.attack(AttackHeight.MID);
        knight.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
        assertNotNull(knight.getAttackHitbox());
        assertTrue(knight.die());
        knight.update(0.2f);
        assertFalse(knight.die());
        assertEquals(0.2f, knight.getDeathElapsed());
        knight.move(-1); knight.jump(); knight.roll(); knight.crouch(true);
        knight.attack(AttackHeight.HIGH);
        knight.applyParry(24f, 0.3f, 0f, 1000f);
        knight.update(2f);
        assertTrue(knight.isDead());
        assertEquals(100f, knight.getX()); assertEquals(48f, knight.getY());
        assertFalse(knight.isMoving()); assertFalse(knight.isRising());
        assertFalse(knight.isRolling()); assertFalse(knight.isCrouching());
        assertFalse(knight.isParryBlocked()); assertFalse(knight.isAttacking());
        assertEquals(AttackPhase.NONE, knight.getAttackPhase());
        assertNull(knight.getAttackHitbox());
    }

    /** La réapparition supprime les actions obsolètes mais conserve la numérotation des coups. */
    @Test void respawnResetsMotionAttackDeathAndParryThenAcceptsFreshActions() {
        Fighter knight = Fighters.knight(100f, 48f, 48f);
        knight.attack(AttackHeight.LOW);
        long sequence = knight.getAttackSequence();
        knight.applyParry(-24f, 0.3f, 0f, 1000f);
        knight.die(); knight.update(0.2f);
        knight.respawn(300f, 48f, false);
        assertFalse(knight.isDead()); assertFalse(knight.isParryBlocked());
        assertEquals(0f, knight.getDeathElapsed()); assertEquals(0f, knight.getAttackElapsed());
        assertEquals(sequence, knight.getAttackSequence());
        assertEquals(1L, knight.getLifeSequence()); assertFalse(knight.isFacingRight());
        knight.update(0.1f);
        assertEquals(300f, knight.getX()); assertEquals(48f, knight.getY());
        knight.attack(AttackHeight.MID);
        assertEquals(sequence + 1, knight.getAttackSequence());
        knight.die(); knight.respawn(300f, 48f, true);
        knight.roll(); assertTrue(knight.isRolling());
        knight.die(); knight.respawn(300f, 48f, true);
        knight.jump(); knight.update(0.01f); assertTrue(knight.isRising());
        knight.die(); knight.respawn(300f, 48f, true);
        knight.crouch(true); assertTrue(knight.isCrouching());
        knight.crouch(false); knight.move(1); knight.update(0.1f);
        assertTrue(knight.getX() > 300f);
    }
}
