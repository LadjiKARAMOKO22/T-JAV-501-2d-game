package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Fighters;

/**
 * Recherche d'une place sûre, testée seule. Écran 0 : x de 1920 à 2560, sol à 48.
 * Le corps du chevalier mesure 20 px : centre entre 1962 et 2518 avec la marge de 32 px.
 */
class SafeSpawnFinderTest {
    private static final float SCREEN_LEFT = 1920f;
    private static final float GROUND = 48f;
    private static final List<Box> FLOOR = List.of(new Box(0f, 0f, 4480f, GROUND));
    private static final float RIGHT_EDGE = 2518f;
    private static final float LEFT_EDGE = 1962f;

    private final Fighter dead = Fighters.knight(2000f, GROUND, GROUND);

    @Test void prefersTheScreenEdgeOnTheLeaderSide() {
        SafeSpawnFinder finder = new SafeSpawnFinder(FLOOR, List.of());
        Fighter leader = Fighters.knight(2240f, GROUND, GROUND);
        assertEquals(new SafeSpawnFinder.Spawn(RIGHT_EDGE, GROUND), finder.find(dead, leader, 1, SCREEN_LEFT).get());
        assertEquals(new SafeSpawnFinder.Spawn(LEFT_EDGE, GROUND), finder.find(dead, leader, -1, SCREEN_LEFT).get());
    }

    @Test void holeAtTheEdgeMovesTheSpawnToTheNearestFullSupport() {
        // Trou de 2490 à 2530 : le corps (20 px) doit tenir entièrement sur le sol de gauche.
        List<Box> floorWithHole = List.of(new Box(0f, 0f, 2490f, GROUND), new Box(2530f, 0f, 1950f, GROUND));
        SafeSpawnFinder finder = new SafeSpawnFinder(floorWithHole, List.of());
        Fighter leader = Fighters.knight(2240f, GROUND, GROUND);
        assertEquals(new SafeSpawnFinder.Spawn(2480f, GROUND), finder.find(dead, leader, 1, SCREEN_LEFT).get());
    }

    @Test void leaderOnTheEdgeSendsTheSpawnJustBehindHim() {
        // Corps du vivant de 2500 à 2520 : plus aucune place devant lui dans l'écran.
        SafeSpawnFinder finder = new SafeSpawnFinder(FLOOR, List.of());
        Fighter leader = Fighters.knight(2510f, GROUND, GROUND);
        assertEquals(new SafeSpawnFinder.Spawn(2490f, GROUND), finder.find(dead, leader, 1, SCREEN_LEFT).get());
    }

    @Test void deathZoneIsNeverASafePlace() {
        SafeSpawnFinder finder = new SafeSpawnFinder(FLOOR, List.of(new Box(2400f, GROUND, 160f, 40f)));
        Fighter leader = Fighters.knight(2240f, GROUND, GROUND);
        // Le corps (x-10 à x+10) doit finir avant 2400.
        assertEquals(new SafeSpawnFinder.Spawn(2390f, GROUND), finder.find(dead, leader, 1, SCREEN_LEFT).get());
    }

    @Test void noGroundMeansNoSpawn() {
        SafeSpawnFinder finder = new SafeSpawnFinder(List.of(), List.of());
        Fighter leader = Fighters.knight(2240f, GROUND, GROUND);
        assertTrue(finder.find(dead, leader, 1, SCREEN_LEFT).isEmpty());
    }
}
