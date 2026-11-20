package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Vérifie qu'un second personnage ne change que ses données, jamais la physique commune. */
class AbstractFighterTest {
    private static final float FD = Knight.STATS.attackFrameDuration();
    private static final Box FLOOR = new Box(0f, 0f, 1000f, 48f);
    private static final Box WALL = new Box(400f, 48f, 16f, 200f);
    private static final Box PLATFORM = new Box(150f, 100f, 80f, 12f);

    private static Arena arena() {
        return new Arena(List.of(FLOOR, WALL), List.of(PLATFORM));
    }

    @Test void longerReachChangesOnlyTheAttackHitbox() {
        Knight knight = new Knight(100f, 48f, true, arena());
        TestFighter spear = new TestFighter(100f, 48f, true, arena());
        knight.attack(AttackHeight.MID);
        spear.attack(AttackHeight.MID);
        knight.update(1.5f * FD);
        spear.update(1.5f * FD);
        assertEquals(new Box(100f, 48f, 44f, 42f), knight.getAttackHitbox());
        assertEquals(new Box(100f, 48f, 88f, 42f), spear.getAttackHitbox());
        assertEquals(knight.getHurtbox(), spear.getHurtbox());

        TestFighter left = new TestFighter(300f, 48f, false, arena());
        left.attack(AttackHeight.MID);
        left.update(1.5f * FD);
        assertEquals(new Box(212f, 48f, 88f, 42f), left.getAttackHitbox());
    }

    /** Même script de commandes, image par image : positions et états doivent rester identiques. */
    @Test void physicsIsIdenticalForEveryFighter() {
        Fighter knight = new Knight(100f, 48f, true, arena());
        Fighter other = new TestFighter(100f, 48f, true, arena());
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

    @Test void computeAttackHitboxIsTheOnlyExtensionPointAndRespectsPhases() {
        Box blade = new Box(1f, 2f, 3f, 4f);
        Fighter custom = new AbstractFighter(100f, 48f, true, arena(), Knight.STATS) {
            @Override
            protected Box computeAttackHitbox(AttackHeight height) {
                return blade;
            }
        };
        custom.attack(AttackHeight.MID);
        assertNull(custom.getAttackHitbox());           // préparation : jamais appelé
        custom.update(1.5f * FD);
        assertSame(blade, custom.getAttackHitbox());
        custom.update(2f * FD);
        assertNull(custom.getAttackHitbox());           // retour
    }

    @Test void statsRequireABladeForEveryHeight() {
        Box body = new Box(-10f, 0f, 20f, 36f);
        Map<AttackHeight, List<Box>> missingLow = Map.of(
                AttackHeight.HIGH, List.of(body), AttackHeight.MID, List.of(body));
        assertThrows(IllegalArgumentException.class,
                () -> new FighterStats(1f, 1f, 1f, 1f, 1f, 0f, body, body, missingLow));
        assertThrows(IllegalArgumentException.class,
                () -> new TestFighter(0f, 0f, true, null));
    }
}
