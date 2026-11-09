package com.thronerush.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Règles d'intersection réutilisables pour les futurs joueurs, sans objets de gameplay temporaires. */
class BoxTest {
    /** Intersection stricte : les simples contacts par bord ou coin ne comptent pas. */
    @Test void strictOverlapAndNegativeCoordinates() {
        Box box = new Box(-10f, -10f, 20f, 20f);
        assertTrue(box.overlaps(new Box(-5f, -5f, 2f, 2f)));
        assertTrue(box.overlaps(box));
        Box crossing = new Box(9f, 9f, 2f, 2f);
        assertTrue(box.overlaps(crossing));
        assertTrue(crossing.overlaps(box));
        assertFalse(box.overlaps(new Box(10f, -5f, 2f, 2f)));
        assertFalse(box.overlaps(new Box(10f, 10f, 2f, 2f)));
        assertFalse(box.overlaps(new Box(11f, 0f, 2f, 2f)));
        assertFalse(box.overlaps(new Box(0f, 0f, 0f, 2f)));
        assertFalse(new Box(0f, 0f, 2f, 0f).overlaps(box));
    }

    /** Recouvrement sur X seul, bords droit et haut. */
    @Test void horizontalOverlapAndEdges() {
        Box box = new Box(0f, 0f, 20f, 36f);
        assertTrue(box.overlapsHorizontally(new Box(10f, 500f, 20f, 1f)));
        assertFalse(box.overlapsHorizontally(new Box(20f, 0f, 5f, 5f)));
        assertEquals(20f, box.right());
        assertEquals(36f, box.top());
    }

    /** Une transformation ne modifie pas les données locales et rejette les boîtes incohérentes. */
    @Test void immutableTransformAndInvalidDimensions() {
        Box local = new Box(4f, 5f, 6f, 7f);
        assertEquals(new Box(14f, 25f, 6f, 7f), local.at(10f, 20f, true));
        assertEquals(new Box(0f, 25f, 6f, 7f), local.at(10f, 20f, false));
        assertEquals(4f, local.x());
        assertThrows(IllegalArgumentException.class, () -> new Box(0f, 0f, -1f, 1f));
        assertThrows(IllegalArgumentException.class, () -> new Box(Float.NaN, 0f, 1f, 1f));
    }
}
