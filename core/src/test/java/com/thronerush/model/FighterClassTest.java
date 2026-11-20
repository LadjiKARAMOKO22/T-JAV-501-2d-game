package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class FighterClassTest {
    private static final Arena GROUND = Arena.flatGround(0f);

    @Test void eachClassCreatesAFighterWithItsOwnStats() {
        for (FighterClass type : FighterClass.values()) {
            assertSame(type.getStats(), type.create(0f, 0f, true, GROUND).getStats(), type.name());
        }
    }

    @Test void createdFighterStartsWhereAsked() {
        Fighter fighter = FighterClass.SPEARMAN.create(120f, 0f, false, GROUND);
        assertEquals(120f, fighter.getX());
        assertFalse(fighter.isFacingRight());
    }

    /** Deux classes identiques n'auraient aucun intérêt dans l'écran de choix. */
    @Test void everyClassHasDistinctStatsAndId() {
        Set<FighterStats> stats = new HashSet<>();
        Set<String> ids = new HashSet<>();
        for (FighterClass type : FighterClass.values()) {
            assertTrue(stats.add(type.getStats()), "stats en double : " + type);
            assertTrue(ids.add(type.getId()), "identifiant en double : " + type);
        }
    }

    /** Le texte de l'écran de choix doit dire vrai : le chevalier frappe plus vite, le lancier plus loin. */
    @Test void selectionTextMatchesTheStats() {
        FighterStats knight = FighterClass.KNIGHT.getStats();
        FighterStats spearman = FighterClass.SPEARMAN.getStats();
        assertTrue(knight.attackFrameDuration() < spearman.attackFrameDuration());
        assertTrue(spearman.reach() > knight.reach());
        assertNotEquals(FighterClass.KNIGHT.getStrength(), FighterClass.SPEARMAN.getStrength());
    }

    @Test void idsMatchTheSpriteFolders() {
        assertEquals("knight", FighterClass.KNIGHT.getId());
        assertEquals("spearman", FighterClass.SPEARMAN.getId());
    }
}
