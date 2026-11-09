package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.thronerush.config.GameConfig;

/** Chevalier branché sur un décor : sol, briques, plateformes et fosses à fond solide (on n'y meurt pas). */
class KnightTerrainTest {
    private static final float DT = 1f / 60f;
    /** Sol de 0 à 48 en y ; fosse entre x = 200 et x = 248, dont le fond est en y = 0 (comme dans les maps). */
    private static final Box FLOOR_LEFT = new Box(0f, 0f, 200f, 48f);
    private static final Box FLOOR_RIGHT = new Box(248f, 0f, 400f, 48f);
    private static final Box PIT_BOTTOM = new Box(0f, -16f, 648f, 16f);
    private static final Terrain PIT = new Terrain(List.of(FLOOR_LEFT, FLOOR_RIGHT, PIT_BOTTOM));

    private static Knight knightOn(Terrain terrain, float x) {
        Knight knight = new Knight(x, 48f, 48f);
        knight.setTerrain(terrain);
        knight.update(DT); // se pose sur le sol
        return knight;
    }

    private static void run(Knight knight, float seconds) {
        for (float t = 0f; t < seconds; t += DT) {
            knight.update(DT);
        }
    }

    @Test
    void standsOnTheFloor() {
        Knight knight = knightOn(PIT, 100f);
        run(knight, 1f);
        assertEquals(48f, knight.getY(), 0.001f);
        assertTrue(knight.isOnGround());
    }

    @Test
    void brickBlocksTheWayUntilJumpedOver() {
        Box brick = new Box(150f, 48f, 100f, 48f); // 48 px de haut : trop haut pour une simple marche
        Knight knight = knightOn(new Terrain(List.of(FLOOR_LEFT, brick)), 100f);
        knight.move(1);
        run(knight, 1f);
        assertEquals(150f - GameConfig.BODY_WIDTH / 2f, knight.getX(), 0.001f);

        knight.jump();
        run(knight, 0.7f);
        knight.move(0);
        run(knight, 0.5f);
        assertEquals(96f, knight.getY(), 0.001f); // posé sur la brique
        assertTrue(knight.isOnGround());
    }

    @Test
    void climbsLowStepWithoutJumping() {
        Box step = new Box(150f, 48f, 50f, 16f);
        Knight knight = knightOn(new Terrain(List.of(FLOOR_LEFT, step)), 100f);
        knight.move(1);
        run(knight, 0.6f);
        assertEquals(64f, knight.getY(), 0.001f);
    }

    @Test
    void fallsIntoPitAndLandsOnItsBottom() {
        Knight knight = knightOn(PIT, 180f);
        knight.move(1);
        run(knight, 0.3f);
        knight.move(0);
        run(knight, 0.5f);
        assertEquals(0f, knight.getY(), 0.001f); // au fond, vivant et contrôlable
        assertTrue(knight.isOnGround());
        assertTrue(knight.getX() > 200f && knight.getX() < 248f);
    }

    @Test
    void jumpsOutOfPit() {
        Knight knight = knightOn(PIT, 180f);
        knight.move(1);
        run(knight, 1f);             // tombe puis bute contre la paroi droite
        assertTrue(knight.isOnGround());
        knight.jump();
        run(knight, 1f);
        assertTrue(knight.getX() > 248f);
        assertEquals(48f, knight.getY(), 0.001f);
        assertTrue(knight.isOnGround());
    }

    @Test
    void walksOutOfPitByStairs() {
        // Cuvette de 200 à 300 : deux marches de 16 px contre la paroi droite, montées sans sauter.
        Box step1 = new Box(252f, 0f, 48f, 16f);
        Box step2 = new Box(276f, 0f, 24f, 32f);
        Box rightWall = new Box(300f, 0f, 400f, 48f);
        Terrain bowl = new Terrain(List.of(FLOOR_LEFT, rightWall, PIT_BOTTOM, step1, step2));
        Knight knight = knightOn(bowl, 220f);
        run(knight, 0.6f);           // tombe au fond (48 px en environ 0,33 s)
        assertEquals(0f, knight.getY(), 0.001f);
        knight.move(1);
        run(knight, 1.5f);
        assertTrue(knight.getX() > 300f);
        assertEquals(48f, knight.getY(), 0.001f);
    }

    @Test
    void jumpsOverPit() {
        Knight knight = knightOn(PIT, 190f);
        knight.move(1);
        knight.jump();
        run(knight, 1f);
        assertTrue(knight.getX() > 248f);
        assertEquals(48f, knight.getY(), 0.001f);
    }

    @Test
    void platformAbovePitCarriesTheKnight() {
        Box platform = new Box(200f, 80f, 48f, 16f);
        Knight knight = knightOn(new Terrain(List.of(FLOOR_LEFT, FLOOR_RIGHT, PIT_BOTTOM, platform)), 190f);
        knight.move(1);
        knight.jump();
        run(knight, 0.25f);
        knight.move(0);
        run(knight, 1f);
        assertEquals(96f, knight.getY(), 0.001f); // posé sur la plateforme, au-dessus de la fosse
        assertTrue(knight.isOnGround());
    }

    @Test
    void headHitsCeiling() {
        Box ceiling = new Box(0f, 100f, 400f, 16f);
        Knight knight = knightOn(new Terrain(List.of(FLOOR_LEFT, ceiling)), 100f);
        knight.jump();
        float highest = 0f;
        for (int i = 0; i < 60; i++) {
            knight.update(DT);
            highest = Math.max(highest, knight.getY());
        }
        assertEquals(100f - GameConfig.BODY_HEIGHT, highest, 0.001f);
    }
}
