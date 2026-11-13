package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests de caractérisation : figent les valeurs ACTUELLES du chevalier (vitesses, trajectoires,
 * boîtes) avant l'extraction d'une abstraction de combattant. Ils ne doivent pas être modifiés
 * pendant le refactoring : un échec signale un changement de gameplay.
 */
class KnightCharacterizationTest {
    private static final float EPS = 0.001f;
    private static final float FD = Knight.STATS.attackFrameDuration();

    @Test void runsAt120PixelsPerSecondAndTurnsTowardsItsDirection() {
        Knight knight = new Knight(100f, 48f, 48f);
        knight.move(1);
        knight.update(0.5f);
        assertEquals(160f, knight.getX(), EPS);
        assertEquals(48f, knight.getY(), EPS);
        assertTrue(knight.isFacingRight());
        knight.move(-1);
        knight.update(0.25f);
        assertEquals(130f, knight.getX(), EPS);
        assertFalse(knight.isFacingRight());
        knight.move(0);
        knight.update(0.25f);
        assertEquals(130f, knight.getX(), EPS);
        assertFalse(knight.isFacingRight());
    }

    @Test void jumpStartsAt360AndGravityRemoves900PerSecond() {
        Knight knight = new Knight(100f, 48f, 48f);
        assertTrue(knight.isOnGround());
        knight.jump();
        knight.update(0.1f);                         // vy = 360 - 90 = 270 ; y = 48 + 27
        assertEquals(75f, knight.getY(), EPS);
        assertFalse(knight.isOnGround());
        assertTrue(knight.isRising());
        knight.update(0.1f);                         // vy = 180 ; y = 75 + 18
        assertEquals(93f, knight.getY(), EPS);
        for (int i = 0; i < 100; i++) knight.update(0.01f);
        assertEquals(48f, knight.getY(), EPS);
        assertTrue(knight.isOnGround());
        assertFalse(knight.isRising());
        assertFalse(knight.isFalling());
    }

    @Test void rollMovesAt200PixelsPerSecondForSixTenths() {
        Knight right = new Knight(100f, 48f, 48f);
        right.roll();
        right.update(0.5f);
        assertEquals(200f, right.getX(), EPS);
        assertTrue(right.isRolling());
        right.update(0.2f);                          // la vitesse est lue avant la fin du minuteur
        assertEquals(240f, right.getX(), EPS);
        assertFalse(right.isRolling());
        right.update(0.1f);
        assertEquals(240f, right.getX(), EPS);

        Knight left = new Knight(100f, 48f, 48f, false);
        left.roll();
        left.update(0.5f);
        assertEquals(0f, left.getX(), EPS);
    }

    @Test void hurtboxIsCenteredWhicheverTheFacing() {
        Knight left = new Knight(100f, 48f, 48f, false);
        assertEquals(new Box(90f, 48f, 20f, 36f), left.getHurtbox());
        left.crouch(true);
        assertEquals(new Box(90f, 48f, 20f, 22f), left.getHurtbox());
        Knight right = new Knight(100f, 48f, 48f, true);
        assertEquals(new Box(90f, 48f, 20f, 36f), right.getHurtbox());
        right.roll();
        assertEquals(new Box(90f, 48f, 20f, 22f), right.getHurtbox());
    }

    @Test void highAttackHitboxesFacingRightThenLeft() {
        assertAttackFrames(AttackHeight.HIGH, 2, true,
                new Box(100f, 50f, 43f, 38f), new Box(100f, 53f, 27f, 11f));
        assertAttackFrames(AttackHeight.HIGH, 2, false,
                new Box(57f, 50f, 43f, 38f), new Box(73f, 53f, 27f, 11f));
    }

    @Test void midAttackHitboxesFacingRightThenLeft() {
        assertAttackFrames(AttackHeight.MID, 1, true,
                new Box(100f, 48f, 44f, 42f), new Box(101f, 48f, 44f, 35f));
        assertAttackFrames(AttackHeight.MID, 1, false,
                new Box(56f, 48f, 44f, 42f), new Box(55f, 48f, 44f, 35f));
    }

    @Test void lowAttackHitboxesFacingRightThenLeftAndLoweredHurtbox() {
        assertAttackFrames(AttackHeight.LOW, 1, true,
                new Box(100f, 50f, 39f, 22f), new Box(100f, 53f, 12f, 5f));
        assertAttackFrames(AttackHeight.LOW, 1, false,
                new Box(61f, 50f, 39f, 22f), new Box(88f, 53f, 12f, 5f));
        Knight knight = new Knight(100f, 48f, 48f);
        knight.attack(AttackHeight.LOW);
        assertEquals(new Box(90f, 48f, 20f, 22f), knight.getHurtbox());
    }

    @Test void dieThenRespawnResetsStateSpeedAndPosition() {
        Knight knight = new Knight(100f, 48f, 48f);
        knight.move(1);
        knight.jump();
        knight.update(0.05f);
        assertTrue(knight.die());
        knight.respawn(300f, 48f, false);
        assertFalse(knight.isDead());
        assertEquals(300f, knight.getX(), EPS);
        assertEquals(48f, knight.getY(), EPS);
        assertFalse(knight.isFacingRight());
        assertFalse(knight.isMoving());
        assertFalse(knight.isRising());
        assertFalse(knight.isAttacking());
        assertTrue(knight.isOnGround());
        knight.update(0.1f);                         // aucune vitesse résiduelle
        assertEquals(300f, knight.getX(), EPS);
        assertEquals(48f, knight.getY(), EPS);
    }

    /**
     * Vérifie les deux images actives au milieu de chacune, pour ne pas dépendre des arrondis
     * aux frontières (déjà couvertes par KnightBoxesTest).
     */
    private static void assertAttackFrames(AttackHeight height, int preparationFrames, boolean facingRight,
                                           Box firstFrame, Box secondFrame) {
        Knight knight = new Knight(100f, 48f, 48f, facingRight);
        knight.attack(height);
        knight.update((preparationFrames + 0.5f) * FD);
        assertEquals(firstFrame, knight.getAttackHitbox(), height + " image 1, droite=" + facingRight);
        knight.update(FD);
        assertEquals(secondFrame, knight.getAttackHitbox(), height + " image 2, droite=" + facingRight);
    }
}
