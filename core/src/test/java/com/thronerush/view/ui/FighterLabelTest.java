package com.thronerush.view.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.thronerush.model.FighterClass;

class FighterLabelTest {
    /** Chaque classe a ses propres textes, tous renseignés. */
    @Test void everyClassHasItsOwnNonBlankTexts() {
        Set<String> titles = new HashSet<>();
        for (FighterClass type : FighterClass.values()) {
            FighterLabel label = FighterLabel.of(type);
            assertFalse(label.title().isBlank(), type.name());
            assertTrue(label.strength().startsWith("+ "), type.name());
            assertTrue(label.weakness().startsWith("- "), type.name());
            assertTrue(titles.add(label.title()), "titre en double : " + label.title());
        }
    }

    @Test void titlesAreTheFrenchClassNames() {
        assertEquals("CHEVALIER", FighterLabel.of(FighterClass.KNIGHT).title());
        assertEquals("LANCIER", FighterLabel.of(FighterClass.SPEARMAN).title());
    }
}
