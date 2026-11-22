package com.thronerush.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifie la géométrie du personnage sans fenêtre et sans créer de cible dans le jeu. */
class KnightBoxesTest {
    /** Le corps garde son ancrage et adopte seulement la hauteur de la posture courante. */
    @Test void bodyDimensionsAndPostures() {
        Fighter knight = Fighters.knight(-30f, 48f, 48f);
        assertEquals(new Box(-40f, 48f, 20f, 36f), knight.getHurtbox());
        knight.crouch(true);
        assertEquals(new Box(-40f, 48f, 20f, 22f), knight.getHurtbox());
        knight.crouch(false);
        knight.roll();
        assertEquals(22f, knight.getHurtbox().height());
        knight.update(0.1f);
        assertEquals(knight.getX() - 10f, knight.getHurtbox().x());
        assertEquals(knight.getY(), knight.getHurtbox().y());
    }

    /** Le corps suit la position réelle du saut et reste centré après retournement. */
    @Test void bodyTracksMovementJumpAndFacing() {
        Fighter knight = Fighters.knight(100f, 48f, 48f);
        knight.move(-1);
        knight.jump();
        knight.update(0.1f);
        Box box = knight.getHurtbox();
        assertEquals(knight.getX() - 10f, box.x());
        assertEquals(knight.getY(), box.y());
        assertTrue(box.y() > 48f);
        assertEquals(36f, box.height());
    }

    /** Les limites sont testées juste avant, exactement à, et juste après chaque frontière. */
    @Test void hitboxesFollowExistingPhasesAtBoundaries() {
        for (AttackHeight height : AttackHeight.values()) {
            float start = (height == AttackHeight.HIGH ? 2 : 1) * FighterClass.KNIGHT.getStats().attackFrameDuration();
            float end = start + 2 * FighterClass.KNIGHT.getStats().attackFrameDuration();
            for (float time : new float[]{0f, Math.nextDown(start), start, Math.nextUp(start),
                    start + FighterClass.KNIGHT.getStats().attackFrameDuration(), Math.nextDown(end), end,
                    Math.nextUp(end), height.getDuration(FighterClass.KNIGHT.getStats().attackFrameDuration()), height.getDuration(FighterClass.KNIGHT.getStats().attackFrameDuration()) + 1f}) {
                Fighter knight = Fighters.knight(100f, 48f, 48f);
                assertNull(knight.getAttackHitbox());
                knight.attack(height);
                knight.update(time);
                assertEquals(time >= start && time < end, knight.getAttackHitbox() != null,
                        height + " au temps " + time);
            }
        }
    }

    /** La lame reste la même sur les deux images actives ; le miroir conserve dimensions et Y. */
    @Test void activeFramesAndHorizontalMirror() {
        for (AttackHeight height : AttackHeight.values()) {
            Fighter right = Fighters.knight(100f, 48f, 48f);
            Fighter left = Fighters.knight(-100f, 48f, 48f);
            left.move(-1);
            right.attack(height);
            left.attack(height);
            float start = (height == AttackHeight.HIGH ? 2 : 1) * FighterClass.KNIGHT.getStats().attackFrameDuration();
            right.update(start);
            left.update(start);
            Box first = right.getAttackHitbox();
            Box mirrored = left.getAttackHitbox();
            assertNotNull(first);
            assertEquals(-100f - (first.x() - 100f) - first.width(), mirrored.x());
            assertEquals(first.y(), mirrored.y());
            assertEquals(first.width(), mirrored.width());
            assertEquals(first.height(), mirrored.height());
            assertTrue(first.x() >= right.getX());
            assertTrue(mirrored.x() + mirrored.width() <= left.getX());
            right.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
            assertEquals(first, right.getAttackHitbox());
            // Lire les boîtes ne doit jamais faire avancer le coup.
            float elapsed = right.getAttackElapsed();
            right.getHurtbox();
            right.getAttackHitbox();
            assertEquals(elapsed, right.getAttackElapsed());
        }
    }
}
