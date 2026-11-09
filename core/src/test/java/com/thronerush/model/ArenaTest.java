package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ArenaTest {

    @Test
    void keepsAnUnmodifiableCopyOfTheLists() {
        List<Box> solids = new ArrayList<>(List.of(new Box(0f, 0f, 10f, 10f)));
        Arena arena = new Arena(solids, List.of());
        solids.add(new Box(20f, 0f, 10f, 10f));
        assertEquals(1, arena.getSolids().size());
        assertThrows(UnsupportedOperationException.class, () -> arena.getSolids().clear());
        assertTrue(arena.getPlatforms().isEmpty());
    }

    @Test
    void rejectsNullLists() {
        assertThrows(IllegalArgumentException.class, () -> new Arena(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Arena(List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new Arena(List.of(), List.of(), null));
    }

    @Test
    void deathZoneAndBottomOfTheMapAreDeadly() {
        // Zone « mort » du trou de l'écran +2 dans le repère du jeu : x 3520 à 3568, y 0 à 32.
        Arena arena = new Arena(List.of(), List.of(), List.of(new Box(3520f, 0f, 48f, 32f)));
        assertTrue(arena.isDeadly(new Box(3534f, 20f, 20f, 36f)));
        assertFalse(arena.isDeadly(new Box(3534f, 48f, 20f, 36f)));
        assertFalse(arena.isDeadly(new Box(2000f, 20f, 20f, 36f)));
        assertTrue(arena.isDeadly(new Box(2000f, -100f, 20f, 36f)));
    }

    @Test
    void flatGroundTopIsAtGroundY() {
        Arena arena = Arena.flatGround(48f);
        assertEquals(1, arena.getSolids().size());
        assertEquals(48f, arena.getSolids().get(0).top(), 0.0001f);
    }
}
