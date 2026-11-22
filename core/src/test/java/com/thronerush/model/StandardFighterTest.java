package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Vérifie qu'un second personnage ne change que ses données, jamais la physique commune. */
class StandardFighterTest {
    private static final float FD = FighterClass.KNIGHT.getStats().attackFrameDuration();
    private static final Box FLOOR = new Box(0f, 0f, 1000f, 48f);
    private static final Box WALL = new Box(400f, 48f, 16f, 200f);
    private static final Box PLATFORM = new Box(150f, 100f, 80f, 12f);

    private static Arena arena() {
        return new Arena(List.of(FLOOR, WALL), List.of(PLATFORM));
    }

    @Test void longerReachChangesOnlyTheAttackHitbox() {
        Fighter knight = Fighters.knight(100f, 48f, true, arena());
        Fighter spear = Fighters.longReach(100f, 48f, true, arena());
        knight.attack(AttackHeight.MID);
        spear.attack(AttackHeight.MID);
        knight.update(1.5f * FD);
        spear.update(1.5f * FD);
        assertEquals(new Box(100f, 48f, 44f, 42f), knight.getAttackHitbox());
        assertEquals(new Box(100f, 48f, 88f, 42f), spear.getAttackHitbox());
        assertEquals(knight.getHurtbox(), spear.getHurtbox());

        Fighter left = Fighters.longReach(300f, 48f, false, arena());
        left.attack(AttackHeight.MID);
        left.update(1.5f * FD);
        assertEquals(new Box(212f, 48f, 88f, 42f), left.getAttackHitbox());
    }

    /** Même script de commandes, image par image : positions et états doivent rester identiques. */
    @Test void physicsIsIdenticalForEveryFighter() {
        Fighter knight = Fighters.knight(100f, 48f, true, arena());
        Fighter other = Fighters.longReach(100f, 48f, true, arena());
        for (int frame = 0; frame < 400; frame++) {
            for (Fighter fighter : List.of(knight, other)) {
                if (frame == 0) fighter.move(1);
                if (frame == 5 || frame == 120) fighter.jump();   // saut vers la plateforme, puis vers le mur
                if (frame == 200) fighter.roll();
                if (frame == 260) fighter.move(-1);
                if (frame == 300) fighter.crouch(true);
                if (frame == 330) fighter.crouch(false);
                fighter.update(1f / 60f);
            }
            String at = "image " + frame;
            assertEquals(knight.getX(), other.getX(), at);
            assertEquals(knight.getY(), other.getY(), at);
            assertEquals(knight.isOnGround(), other.isOnGround(), at);
            assertEquals(knight.isFacingRight(), other.isFacingRight(), at);
            assertEquals(knight.getHurtbox(), other.getHurtbox(), at);
        }
    }

    /** Une seule lame par hauteur : la même boîte sur les deux images actives, absente avant et après. */
    @Test void bladeIsTheStatsBladeDuringTheWholeActivePhase() {
        Fighter knight = Fighters.knight(100f, 48f, true, arena());
        Box expected = FighterClass.KNIGHT.getStats().blade(AttackHeight.MID).at(100f, 48f, true);
        knight.attack(AttackHeight.MID);
        assertNull(knight.getAttackHitbox());           // préparation
        knight.update(1.5f * FD);
        assertEquals(expected, knight.getAttackHitbox()); // première image active
        knight.update(FD);
        assertEquals(expected, knight.getAttackHitbox()); // seconde image active
        knight.update(FD);
        assertNull(knight.getAttackHitbox());           // retour
    }

    @Test void statsRefuseAMissingBodyOrAnInvalidReach() {
        Box body = FighterStats.STANDING_BODY;
        assertThrows(IllegalArgumentException.class,
                () -> new FighterStats(1f, 1f, 1f, 1f, 1f, 0f, 10f, null, body));
        assertThrows(IllegalArgumentException.class,
                () -> new FighterStats(1f, 1f, 1f, 1f, 1f, 0f, 10f, body, null));
        for (float reach : new float[]{0f, -1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> FighterStats.of(0.1f, 0f, reach), "portée " + reach);
        }
    }

    @Test void fighterRequiresAnArenaAndStats() {
        assertThrows(IllegalArgumentException.class,
                () -> Fighters.longReach(0f, 0f, true, null));
        assertThrows(IllegalArgumentException.class,
                () -> new StandardFighter(0f, 0f, true, arena(), null));
    }
}
