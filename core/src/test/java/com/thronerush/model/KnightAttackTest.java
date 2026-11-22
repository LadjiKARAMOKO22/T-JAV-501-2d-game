package com.thronerush.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import com.thronerush.input.command.AttackCommand;

/** Vérifie les phases et les restrictions de combat sans charger LibGDX ni ouvrir de fenêtre. */
class KnightAttackTest {
    /** Chaque hauteur doit traverser les trois phases et se terminer, même avec un grand delta. */
    @Test void phasesAndDurationsForEveryHeight() {
        for (AttackHeight height : AttackHeight.values()) {
            Fighter knight = Fighters.knight(0f, 48f, 48f);
            new AttackCommand(height).execute(knight);
            assertEquals(height, knight.getAttackHeight());
            assertEquals(AttackPhase.PREPARATION, knight.getAttackPhase());
            float preparation = (height == AttackHeight.HIGH ? 2 : 1) * FighterClass.KNIGHT.getStats().attackFrameDuration();
            knight.update(preparation);
            assertEquals(AttackPhase.ACTIVE, knight.getAttackPhase());
            knight.update(2 * FighterClass.KNIGHT.getStats().attackFrameDuration());
            assertEquals(AttackPhase.RECOVERY, knight.getAttackPhase());
            knight.update(1f);
            assertFalse(knight.isAttacking());
            assertNull(knight.getAttackHeight());
            assertEquals(AttackPhase.NONE, knight.getAttackPhase());
        }
        assertEquals(0.5f, AttackHeight.HIGH.getDuration(FighterClass.KNIGHT.getStats().attackFrameDuration()), 0.0001f);
        assertEquals(1f / 3f, AttackHeight.MID.getDuration(FighterClass.KNIGHT.getStats().attackFrameDuration()), 0.0001f);
        assertEquals(4, AttackHeight.LOW.getFrameCount());
    }

    /** Aucun changement de direction, posture, coup ou mouvement ne peut interrompre l'attaque. */
    @Test void attackLocksActionsAndDoesNotQueueThem() {
        Fighter knight = Fighters.knight(10f, 48f, 48f);
        knight.move(-1);
        knight.attack(AttackHeight.HIGH);
        knight.move(1);
        knight.jump();
        knight.roll();
        knight.crouch(true);
        knight.attack(AttackHeight.LOW);
        knight.update(0.1f);
        assertEquals(10f, knight.getX());
        assertEquals(48f, knight.getY());
        assertFalse(knight.isFacingRight());
        assertFalse(knight.isRolling());
        assertFalse(knight.isCrouching());
        assertFalse(knight.isRising());
        assertEquals(AttackHeight.HIGH, knight.getAttackHeight());
        assertEquals(0.1f, knight.getAttackElapsed(), 0.0001f);
        knight.update(1f);
        knight.update(0.1f);
        assertEquals(10f, knight.getX());
        knight.move(1);
        knight.update(0.1f);
        assertTrue(knight.getX() > 10f);
        knight.jump();
        knight.update(0.1f);
        assertTrue(knight.isRising());
    }

    /** Un coup ne fige pas un saut déjà amorcé et ne remplace pas une roulade existante. */
    @Test void jumpingAndRollingRemainAvailableOutsideAttack() {
        Fighter knight = Fighters.knight(0f, 48f, 48f);
        knight.jump();
        knight.attack(AttackHeight.MID);
        assertFalse(knight.isAttacking());
        knight.update(0.1f);
        assertTrue(knight.getY() > 48f);
        knight.attack(AttackHeight.HIGH);
        assertFalse(knight.isAttacking());
        knight.update(2f);
        assertTrue(knight.isOnGround());
        knight.roll();
        knight.attack(AttackHeight.LOW);
        assertFalse(knight.isAttacking());
        knight.update(0.1f);
        assertTrue(knight.isRolling());
        assertTrue(knight.getX() > 0f);
    }

    /** Après LOW, la lecture suivante de S restaure immédiatement la posture demandée. */
    @Test void lowPostureAndReturnToNormal() {
        Fighter knight = Fighters.knight(0f, 48f, 48f);
        knight.crouch(true);
        knight.attack(AttackHeight.LOW);
        assertTrue(knight.isCrouching());
        knight.update(0f); // delta nul : même horloge que pendant une pause.
        assertEquals(0f, knight.getAttackElapsed());
        knight.update(AttackHeight.LOW.getDuration(FighterClass.KNIGHT.getStats().attackFrameDuration()));
        assertFalse(knight.isAttacking());
        knight.crouch(false);
        assertFalse(knight.isCrouching());
        knight.attack(AttackHeight.MID);
        assertTrue(knight.isAttacking());
        assertThrows(IllegalArgumentException.class, () -> knight.attack(null));
    }
}
