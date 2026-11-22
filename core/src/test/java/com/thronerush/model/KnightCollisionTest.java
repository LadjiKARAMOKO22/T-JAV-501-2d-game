package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Collisions avec le décor, sans fenêtre. Les rectangles reprennent les valeurs de castle.tmx
 * converties dans le repère du jeu (sol : dessus à 48, plateformes : 96 à 112, plafond bas : dessous à 112).
 */
class KnightCollisionTest {
    private static final float FRAME = 1f / 60f;
    private static final Box FLOOR = new Box(0f, 0f, 1000f, 48f);

    private static Arena arena(Box... solids) {
        return new Arena(List.of(solids), List.of());
    }

    private static void run(Fighter knight, int frames) {
        for (int i = 0; i < frames; i++) {
            knight.update(FRAME);
        }
    }

    @Test
    void landsExactlyOnTopOfTheGround() {
        Fighter knight = Fighters.knight(100f, 100f, true, arena(FLOOR));
        assertFalse(knight.isOnGround());
        run(knight, 60);
        assertEquals(48f, knight.getY(), 0.0001f);
        assertTrue(knight.isOnGround());
        assertFalse(knight.isFalling());
    }

    @Test
    void isOnGroundRightAfterConstructionAndRespawn() {
        Fighter knight = Fighters.knight(100f, 48f, true, arena(FLOOR));
        assertTrue(knight.isOnGround());
        knight.respawn(300f, 48f, false);
        assertTrue(knight.isOnGround());
    }

    @Test
    void wallOnTheRightStopsTheBodyAgainstIt() {
        Box wall = new Box(500f, 48f, 16f, 100f);
        Fighter knight = Fighters.knight(470f, 48f, true, arena(FLOOR, wall));
        knight.move(1);
        run(knight, 60);
        assertEquals(490f, knight.getX(), 0.0001f);   // bord gauche du mur - demi-largeur 10
    }

    @Test
    void wallOnTheLeftStopsTheBodyAgainstIt() {
        // Mur invisible de castle.tmx : x = -16, largeur 16.
        Box wall = new Box(-16f, 0f, 16f, 368f);
        Fighter knight = Fighters.knight(40f, 48f, false, arena(FLOOR, wall));
        knight.move(-1);
        run(knight, 60);
        assertEquals(10f, knight.getX(), 0.0001f);
    }

    @Test
    void rollIsBlockedByWallsToo() {
        Box wall = new Box(500f, 48f, 16f, 100f);
        Fighter knight = Fighters.knight(470f, 48f, true, arena(FLOOR, wall));
        knight.roll();
        run(knight, 30);
        assertEquals(490f, knight.getX(), 0.0001f);
    }

    @Test
    void lowCeilingStopsTheJumpAndKnightFallsBack() {
        // Plafond bas des écrans ±2 : dessous à 112, la tête (36 px) le touche quand les pieds sont à 76.
        Box ceiling = new Box(0f, 112f, 1000f, 64f);
        Fighter knight = Fighters.knight(100f, 48f, true, arena(FLOOR, ceiling));
        knight.jump();
        float highest = knight.getY();
        for (int i = 0; i < 120; i++) {
            knight.update(FRAME);
            highest = Math.max(highest, knight.getY());
        }
        assertEquals(76f, highest, 0.0001f);
        assertEquals(48f, knight.getY(), 0.0001f);
    }

    @Test
    void fallsIntoAHole() {
        // Trou de 48 px entre deux sols, comme entre x = 912 et 960 dans castle.tmx.
        Box left = new Box(0f, 0f, 912f, 48f);
        Box right = new Box(960f, 0f, 1000f, 48f);
        Fighter knight = Fighters.knight(936f, 48f, true, arena(left, right));
        assertFalse(knight.isOnGround());
        run(knight, 30);
        assertTrue(knight.getY() < 0f);
        assertFalse(knight.isOnGround());
    }

    @Test
    void fallingIntoTheHoleReachesTheDeathZone() {
        Arena castleHole = new Arena(List.of(new Box(0f, 0f, 912f, 48f), new Box(960f, 0f, 1000f, 48f)),
                List.of(), List.of(new Box(912f, 0f, 48f, 32f)));
        Fighter knight = Fighters.knight(936f, 48f, true, castleHole);
        assertFalse(knight.isInDeathZone());
        run(knight, 30);
        assertTrue(knight.isInDeathZone());
    }

    @Test
    void protectionLastsOneSecondAndBlocksAttacks() {
        Fighter knight = Fighters.knight(100f, 48f, true, arena(FLOOR));
        assertFalse(knight.isProtected());
        knight.respawn(200f, 48f, false);
        assertFalse(knight.isProtected());               // replacer ne protège pas
        knight.protect();
        assertTrue(knight.isProtected());
        knight.attack(AttackHeight.MID);
        assertFalse(knight.isAttacking());
        knight.move(-1);
        run(knight, 30);
        assertTrue(knight.getX() < 200f);              // il peut bouger pendant la protection
        assertTrue(knight.isProtected());
        run(knight, 31);
        assertFalse(knight.isProtected());
        assertEquals(0f, knight.getProtectionRemaining(), 0.0001f);
        knight.attack(AttackHeight.MID);
        assertTrue(knight.isAttacking());
    }

    @Test
    void walksOffALedgeAndFalls() {
        Box ledge = new Box(0f, 0f, 100f, 48f);
        Fighter knight = Fighters.knight(80f, 48f, true, arena(ledge));
        knight.move(1);
        run(knight, 30);
        assertTrue(knight.getY() < 48f);
    }

    @Test
    void stepBlocksRunningAndCanBeClimbedByJumping() {
        // Marche basse de l'écran +3 : x = 4160, dessus à 64.
        Box step = new Box(4160f, 48f, 320f, 16f);
        Fighter knight = Fighters.knight(4100f, 48f, true, arena(new Box(3568f, 0f, 912f, 48f), step));
        knight.move(1);
        run(knight, 60);
        assertEquals(4150f, knight.getX(), 0.0001f);
        knight.jump();
        run(knight, 60);
        assertEquals(64f, knight.getY(), 0.0001f);
        assertTrue(knight.getX() > 4150f);
    }

    @Test
    void respawnInsideStairsIsPushedOnTop() {
        // Escalier de l'écran +3 sous le point de réapparition x = 4432 : dessus à 64, 80 puis 96.
        Arena stairs = arena(new Box(3568f, 0f, 912f, 48f), new Box(4160f, 48f, 320f, 16f),
                new Box(4224f, 64f, 256f, 16f), new Box(4288f, 80f, 192f, 16f));
        Fighter knight = Fighters.knight(2240f, 48f, true, stairs);
        knight.respawn(4432f, 48f, false);
        knight.update(FRAME);
        assertEquals(96f, knight.getY(), 0.0001f);
        assertTrue(knight.isOnGround());
    }

    @Test
    void platformIsCrossedFromBelowAndHoldsFromAbove() {
        Box platform = new Box(80f, 96f, 64f, 16f);
        Fighter knight = Fighters.knight(112f, 48f, true, new Arena(List.of(FLOOR), List.of(platform)));
        knight.jump();
        boolean passedThrough = false;
        for (int i = 0; i < 120; i++) {
            knight.update(FRAME);
            passedThrough |= knight.getY() > 112f;
        }
        assertTrue(passedThrough);
        assertEquals(112f, knight.getY(), 0.0001f);
        assertTrue(knight.isOnGround());
    }

    @Test
    void crossingAPlatformFromBelowDoesNotAllowADoubleJump() {
        Box platform = new Box(80f, 96f, 64f, 16f);
        Fighter knight = Fighters.knight(112f, 48f, true, new Arena(List.of(FLOOR), List.of(platform)));
        knight.jump();
        // Avance jusqu'à ce que les pieds soient dans l'épaisseur de la plateforme, en montant.
        while (knight.getY() < 100f) {
            knight.update(FRAME);
        }
        assertTrue(knight.isRising());
        assertFalse(knight.isOnGround());
    }

    @Test
    void walkingOffAPlatformFalls() {
        Box platform = new Box(80f, 96f, 64f, 16f);
        Fighter knight = Fighters.knight(130f, 112f, true, new Arena(List.of(FLOOR), List.of(platform)));
        assertTrue(knight.isOnGround());
        knight.move(1);
        run(knight, 120);
        assertEquals(48f, knight.getY(), 0.0001f);
    }
}
