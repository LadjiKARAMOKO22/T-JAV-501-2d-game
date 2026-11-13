package com.thronerush.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Le lancier frappe plus loin que le chevalier, mais ses coups durent plus longtemps et rechargent. */
class SpearmanTest {
    private static final Arena ARENA = Arena.flatGround(0f);

    @Test void attacksFiftyPercentSlowerThanTheKnight() {
        float spear = Spearman.STATS.attackFrameDuration();
        float knight = Knight.STATS.attackFrameDuration();
        assertEquals(0.75f, AttackHeight.HIGH.getDuration(spear), 0.0001f);
        assertEquals(0.5f, AttackHeight.MID.getDuration(spear), 0.0001f);
        assertEquals(1.5f, AttackHeight.MID.getDuration(spear) / AttackHeight.MID.getDuration(knight), 0.0001f);
    }

    /** Juste après la préparation du chevalier (1/12 s), le lancier prépare encore son coup (1/8 s). */
    @Test void bladeComesOutLaterThanTheKnightOne() {
        AbstractFighter knight = new Knight(0f, 0f, true, ARENA);
        AbstractFighter spearman = new Spearman(0f, 0f, true, ARENA);
        knight.attack(AttackHeight.MID);
        spearman.attack(AttackHeight.MID);
        knight.update(0.09f);
        spearman.update(0.09f);

        assertEquals(AttackPhase.ACTIVE, knight.getAttackPhase());
        assertEquals(AttackPhase.PREPARATION, spearman.getAttackPhase());
    }

    /** Quand le coup du chevalier est fini, celui du lancier ne l'est pas encore. */
    @Test void stillAttackingWhenTheKnightHasRecovered() {
        Fighter knight = new Knight(0f, 0f, true, ARENA);
        Fighter spearman = new Spearman(0f, 0f, true, ARENA);
        knight.attack(AttackHeight.MID);
        spearman.attack(AttackHeight.MID);
        float knightDuration = AttackHeight.MID.getDuration(Knight.STATS.attackFrameDuration());
        knight.update(knightDuration);
        spearman.update(knightDuration);

        assertFalse(knight.isAttacking());
        assertTrue(spearman.isAttacking());
    }

    /** Le chevalier peut enchaîner dès la fin de son coup. */
    @Test void knightCanAttackAgainRightAway() {
        AbstractFighter knight = new Knight(0f, 0f, true, ARENA);
        finishMidAttack(knight);

        assertFalse(knight.isAttackCoolingDown());
        knight.attack(AttackHeight.MID);
        assertTrue(knight.isAttacking());
    }

    /** Le lancier doit attendre 0,45 s après la fin de son coup avant d'en relancer un. */
    @Test void spearmanWaitsForItsCooldownBeforeAttackingAgain() {
        AbstractFighter spearman = new Spearman(0f, 0f, true, ARENA);
        finishMidAttack(spearman);

        assertTrue(spearman.isAttackCoolingDown());
        spearman.attack(AttackHeight.HIGH);
        assertFalse(spearman.isAttacking(), "refusé juste après le coup");

        spearman.update(0.44f);
        spearman.attack(AttackHeight.HIGH);
        assertFalse(spearman.isAttacking(), "refusé à 0,44 s");

        spearman.update(0.02f);
        assertFalse(spearman.isAttackCoolingDown());
        spearman.attack(AttackHeight.HIGH);
        assertTrue(spearman.isAttacking(), "accepté après 0,45 s");
    }

    /** Une nouvelle vie repart sans recharge héritée de la précédente. */
    @Test void respawnClearsTheCooldown() {
        AbstractFighter spearman = new Spearman(0f, 0f, true, ARENA);
        finishMidAttack(spearman);
        spearman.die();
        spearman.respawn(0f, 0f, true);

        assertFalse(spearman.isAttackCoolingDown());
    }

    @Test void everyAttackReachesAboutTenPixelsFurtherThanTheKnight() {
        for (AttackHeight height : AttackHeight.values()) {
            float knightReach = Knight.STATS.attackFrames().get(height).get(0).width();
            float spearReach = Spearman.STATS.attackFrames().get(height).get(0).width();
            assertTrue(spearReach >= knightReach + 9f, height + " : " + spearReach + " contre " + knightReach);
        }
    }

    @Test void statsRefuseInvalidTempoOrCooldown() {
        for (float tempo : new float[]{0f, -0.1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> stats(tempo, 0f), "tempo " + tempo);
        }
        for (float cooldown : new float[]{-0.1f, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> stats(0.1f, cooldown), "recharge " + cooldown);
        }
    }

    /** Lance un MID et le laisse se terminer entièrement, au tempo du combattant. */
    private static void finishMidAttack(AbstractFighter fighter) {
        fighter.attack(AttackHeight.MID);
        fighter.update(AttackHeight.MID.getDuration(fighter.getStats().attackFrameDuration()));
        assertFalse(fighter.isAttacking());
    }

    private static FighterStats stats(float tempo, float cooldown) {
        Box body = new Box(-10f, 0f, 20f, 36f);
        return new FighterStats(1f, 1f, 1f, 1f, tempo, cooldown, body, body, Map.of(
                AttackHeight.HIGH, List.of(body), AttackHeight.MID, List.of(body), AttackHeight.LOW, List.of(body)));
    }
}
