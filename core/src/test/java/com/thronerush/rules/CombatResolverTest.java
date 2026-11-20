package com.thronerush.rules;

import com.thronerush.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests métier : vraies boîtes et vraie horloge du modèle, sans rendu ni clavier. */
class CombatResolverTest {
    /**
     * Crée une attaque sur sa première image active.
     * @param x position de l'attaquant
     * @param right orientation effective
     * @param height hauteur à tester
     * @return chevalier prêt pour une comparaison géométrique
     */
    private Fighter active(float x, boolean right, AttackHeight height) {
        Fighter knight = Fighters.knight(x, 48f, 48f, right);
        knight.attack(height);
        knight.update((height == AttackHeight.HIGH ? 2 : 1) * FighterClass.KNIGHT.getStats().attackFrameDuration());
        return knight;
    }

    /** Les 12 cases de la matrice gardent un chevauchement réel, dans les deux sens. */
    @Test void completeMatrixWithOverlappingGeometryAndMirroredRoles() {
        for (AttackHeight height : AttackHeight.values()) {
            for (int posture = 0; posture < 4; posture++) {
                for (boolean mirrored : new boolean[]{false, true}) {
                    Fighter attacker = active(mirrored ? 130f : 100f, !mirrored, height);
                    Fighter defender = Fighters.knight(mirrored ? 100f : 130f, 48f, 48f);
                    if (posture == 1) defender.crouch(true);
                    if (posture == 2) { defender.jump(); defender.update(0.01f); }
                    if (posture == 3) defender.roll();
                    assertTrue(attacker.getAttackHitbox().overlaps(defender.getHurtbox()));
                    boolean expected = posture == 1 ? height != AttackHeight.HIGH
                            : posture == 2 ? height != AttackHeight.LOW
                            : posture == 3 ? height == AttackHeight.LOW : true;
                    CombatResult result = mirrored ? new CombatResolver().resolve(defender, attacker)
                            : new CombatResolver().resolve(attacker, defender);
                    assertEquals(expected ? CombatResult.Type.HIT : CombatResult.Type.EVADED,
                            result.type(), height + " posture=" + posture + " miroir=" + mirrored);
                    if (expected) {
                        assertEquals(mirrored ? PlayerId.P2 : PlayerId.P1, result.attacker());
                        assertEquals(mirrored ? PlayerId.P1 : PlayerId.P2, result.defender());
                        assertEquals(height, mirrored ? result.secondHeight() : result.firstHeight());
                    }
                }
            }
        }
    }

    /** Préparation, retour, expiration, distance, sens et saut hors portée restent sans coup. */
    @Test void geometryAndPhasesAreMandatory() {
        for (AttackHeight height : AttackHeight.values()) {
            Fighter target = Fighters.knight(130f, 48f, 48f);
            Fighter attacker = Fighters.knight(100f, 48f, 48f);
            attacker.attack(height);
            CombatResolver resolver = new CombatResolver();
            assertEquals(CombatResult.Type.NONE, resolver.resolve(attacker, target).type());
            float start = (height == AttackHeight.HIGH ? 2 : 1) * FighterClass.KNIGHT.getStats().attackFrameDuration();
            attacker.update(start + 2 * FighterClass.KNIGHT.getStats().attackFrameDuration());
            assertEquals(AttackPhase.RECOVERY, attacker.getAttackPhase());
            assertEquals(CombatResult.Type.NONE, resolver.resolve(attacker, target).type());
            attacker.update(1f);
            assertEquals(CombatResult.Type.NONE, resolver.resolve(attacker, target).type());
            assertEquals(CombatResult.Type.NONE,
                    resolver.resolve(active(0f, true, height), target).type());
            assertEquals(CombatResult.Type.NONE,
                    resolver.resolve(active(100f, false, height), target).type());
            Fighter jumping = Fighters.knight(130f, 48f, 48f);
            // Deux pas conservent la montée réelle ; un unique pas de 0,3 s sous-estime
            // fortement sa hauteur avec l'intégration d'Euler déjà utilisée par le modèle.
            jumping.jump(); jumping.update(0.1f); jumping.update(0.1f);
            assertEquals(CombatResult.Type.NONE,
                    resolver.resolve(active(100f, true, height), jumping).type());
        }
    }

    /** Un numéro de coup consommé reste muet ; un nouveau coup est reconnu même sans repos observé. */
    @Test void oneImpactPerAttackAndResetOnNewAttack() {
        Fighter first = active(100f, true, AttackHeight.MID);
        Fighter second = Fighters.knight(130f, 48f, 48f);
        CombatResolver resolver = new CombatResolver();
        assertEquals(CombatResult.Type.HIT, resolver.resolve(first, second).type());
        assertEquals(CombatResult.Type.NONE, resolver.resolve(first, second).type());
        first.update(0.02f);
        assertEquals(CombatResult.Type.NONE, resolver.resolve(first, second).type());
        first.update(1f);
        first.attack(AttackHeight.MID); first.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
        assertEquals(CombatResult.Type.HIT, resolver.resolve(first, second).type());
    }

    /** Les lames seules peuvent parer ; simultanéité sans contact ne suffit jamais. */
    @Test void sameHeightBladeContactAndDistanceForEveryHeight() {
        for (AttackHeight height : AttackHeight.values()) {
            for (boolean swapped : new boolean[]{false, true}) {
                Fighter left = active(100f, true, height);
                Fighter right = active(160f, false, height);
                assertFalse(left.getAttackHitbox().overlaps(right.getHurtbox()));
                assertFalse(right.getAttackHitbox().overlaps(left.getHurtbox()));
                CombatResolver resolver = new CombatResolver();
                CombatResult result = swapped ? resolver.resolve(right, left) : resolver.resolve(left, right);
                assertEquals(CombatResult.Type.PARRY, result.type());
                assertNull(result.attacker());
                assertEquals(CombatResult.Type.NONE, resolver.resolve(left, right).type());
            }
            assertEquals(CombatResult.Type.NONE, new CombatResolver().resolve(
                    active(100f, true, height), active(300f, false, height)).type());
        }
    }

    /** Deux contacts valides de hauteurs différentes donnent une parade indépendante de l'ordre. */
    @Test void differentHeightSimultaneousHitsAndFirstValidHitWins() {
        for (boolean swapped : new boolean[]{false, true}) {
            Fighter left = active(100f, true, AttackHeight.HIGH);
            Fighter right = active(130f, false, AttackHeight.MID);
            assertEquals(CombatResult.Type.PARRY, (swapped ? new CombatResolver().resolve(right, left)
                    : new CombatResolver().resolve(left, right)).type());
            // HIGH est encore en préparation quand MID touche : un seul gagnant.
            left = Fighters.knight(100f, 48f, 48f);
            left.attack(AttackHeight.HIGH); left.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
            right = active(130f, false, AttackHeight.MID);
            CombatResolver resolver = new CombatResolver();
            CombatResult result = swapped ? resolver.resolve(right, left) : resolver.resolve(left, right);
            assertEquals(CombatResult.Type.HIT, result.type());
            assertEquals(swapped ? PlayerId.P1 : PlayerId.P2, result.attacker());
            left.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
            assertEquals(CombatResult.Type.NONE, resolver.resolve(left, right).type());
        }
    }

    /** Une esquive ne consomme pas le coup : sortir de la posture pendant l'activité expose le corps. */
    @Test void evasionCanEndDuringTheSameAttack() {
        Fighter attacker = active(100f, true, AttackHeight.HIGH);
        Fighter target = Fighters.knight(130f, 48f, 48f);
        target.crouch(true);
        CombatResolver resolver = new CombatResolver();
        assertEquals(CombatResult.Type.EVADED, resolver.resolve(attacker, target).type());
        target.crouch(false);
        assertEquals(CombatResult.Type.HIT, resolver.resolve(attacker, target).type());
    }
}
