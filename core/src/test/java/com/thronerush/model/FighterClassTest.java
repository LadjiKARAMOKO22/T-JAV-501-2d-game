package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class FighterClassTest {
    private static final Arena GROUND = Arena.flatGround(0f);

    @Test
    void eachClassCreatesItsOwnFighter() {
        assertSame(Knight.STATS, FighterClass.KNIGHT.create(0f, 0f, true, GROUND).getStats());
        assertSame(Spearman.STATS, FighterClass.SPEARMAN.create(0f, 0f, true, GROUND).getStats());
    }

    @Test
    void createdFighterStartsWhereAsked() {
        Fighter fighter = FighterClass.SPEARMAN.create(120f, 0f, false, GROUND);
        assertEquals(120f, fighter.getX());
        assertFalse(fighter.isFacingRight());
    }

    @Test
    void idsMatchTheSpriteFolders() {
        assertEquals("knight", FighterClass.KNIGHT.getId());
        assertEquals("spearman", FighterClass.SPEARMAN.getId());
    }
}
