package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Tests de caractérisation : figent les valeurs du chevalier (vitesses, trajectoires, boîtes).
 * Un échec signale un changement de gameplay : ne les modifier que si ce changement est voulu.
 * Dernier changement voulu : une seule lame par hauteur, de 44 px de portée, sur toute la phase active.
 */
class KnightCharacterizationTest {
    private static final float EPS = 0.001f;
    private static final float FD = FighterClass.KNIGHT.getStats().attackFrameDuration();

    @Test void runsAt120PixelsPerSecondAndTurnsTowardsItsDirection() {
        Fighter knight = Fighters.knight(100f, 48f, 48f);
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
        Fighter knight = Fighters.knight(100f, 48f, 48f);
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
        Fighter right = Fighters.knight(100f, 48f, 48f);
        right.roll();
        right.update(0.5f);
        assertEquals(200f, right.getX(), EPS);
        assertTrue(right.isRolling());
        right.update(0.2f);                          // la vitesse est lue avant la fin du minuteur
        assertEquals(240f, right.getX(), EPS);
        assertFalse(right.isRolling());
        right.update(0.1f);
        assertEquals(240f, right.getX(), EPS);

        Fighter left = Fighters.knight(100f, 48f, 48f, false);
        left.roll();
        left.update(0.5f);
        assertEquals(0f, left.getX(), EPS);
    }

    @Test void hurtboxIsCenteredWhicheverTheFacing() {
        Fighter left = Fighters.knight(100f, 48f, 48f, false);
        assertEquals(new Box(90f, 48f, 20f, 36f), left.getHurtbox());
        left.crouch(true);
        assertEquals(new Box(90f, 48f, 20f, 22f), left.getHurtbox());
        Fighter right = Fighters.knight(100f, 48f, 48f, true);
        assertEquals(new Box(90f, 48f, 20f, 36f), right.getHurtbox());
        right.roll();
        assertEquals(new Box(90f, 48f, 20f, 22f), right.getHurtbox());
    }

    @Test void highAttackHitboxesFacingRightThenLeft() {
        assertBlade(AttackHeight.HIGH, 2, true, new Box(100f, 50f, 44f, 38f));
        assertBlade(AttackHeight.HIGH, 2, false, new Box(56f, 50f, 44f, 38f));
    }

    @Test void midAttackHitboxesFacingRightThenLeft() {
        assertBlade(AttackHeight.MID, 1, true, new Box(100f, 48f, 44f, 42f));
        assertBlade(AttackHeight.MID, 1, false, new Box(56f, 48f, 44f, 42f));
    }

    @Test void lowAttackHitboxesFacingRightThenLeftAndLoweredHurtbox() {
        assertBlade(AttackHeight.LOW, 1, true, new Box(100f, 50f, 44f, 22f));
        assertBlade(AttackHeight.LOW, 1, false, new Box(56f, 50f, 44f, 22f));
        Fighter knight = Fighters.knight(100f, 48f, 48f);
        knight.attack(AttackHeight.LOW);
        assertEquals(new Box(90f, 48f, 20f, 22f), knight.getHurtbox());
    }

    @Test void dieThenRespawnResetsStateSpeedAndPosition() {
        Fighter knight = Fighters.knight(100f, 48f, 48f);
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
     * Vérifie la lame au milieu de chacune des deux images actives, pour ne pas dépendre des arrondis
     * aux frontières (déjà couvertes par KnightBoxesTest) : c'est la même boîte sur les deux.
     */
    private static void assertBlade(AttackHeight height, int preparationFrames, boolean facingRight, Box expected) {
        Fighter knight = Fighters.knight(100f, 48f, 48f, facingRight);
        knight.attack(height);
        knight.update((preparationFrames + 0.5f) * FD);
        assertEquals(expected, knight.getAttackHitbox(), height + " image 1, droite=" + facingRight);
        knight.update(FD);
        assertEquals(expected, knight.getAttackHitbox(), height + " image 2, droite=" + facingRight);
    }
}
