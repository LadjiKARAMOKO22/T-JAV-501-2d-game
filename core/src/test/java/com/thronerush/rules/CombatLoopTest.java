package com.thronerush.rules;

import java.util.ArrayList;
import java.util.List;
import com.thronerush.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifie la boucle de combat réellement appelée par GameScreen, sans démarrer OpenGL. */
class CombatLoopTest {
    /** Le chemin réellement utilisé en partie transforme HIT en mort et synchronise le délai au sous-pas. */
    @Test void liveMatchKillsRespawnsAndFreezesDuringPauseForBothPlayers() {
        for (PlayerId killer : PlayerId.values()) {
            Match match = new Match();
            Fighter first = Fighters.knight(2200f, 48f, 48f);
            Fighter second = Fighters.knight(2230f, 48f, 48f, false);
            Fighter attacker = killer == PlayerId.P1 ? first : second;
            Fighter victim = killer == PlayerId.P1 ? second : first;
            MatchGameplay gameplay = new MatchGameplay(match, first, second,
                    List.of(new Box(0f, 0f, 4480f, 48f)), List.of(), 4480f);
            List<CombatResult> events = new ArrayList<>();
            CombatLoop loop = new CombatLoop(first, second, new CombatResolver(), 4480f, gameplay, events::add);
            attacker.attack(AttackHeight.MID);
            loop.advance(0.1f);
            assertTrue(victim.isDead()); assertEquals(killer, match.getPriority());
            assertEquals(1, events.size());
            assertTrue(match.getRespawnRemaining() > 0.97f);
            float countdown = match.getRespawnRemaining();
            float deathTime = victim.getDeathElapsed();
            loop.advance(0f);
            assertEquals(countdown, match.getRespawnRemaining());
            assertEquals(deathTime, victim.getDeathElapsed());
            loop.advance(1.1f);
            assertFalse(victim.isDead()); assertNull(match.getRespawningPlayer());
            assertEquals(1, events.size()); assertEquals(1L, victim.getLifeSequence());
            // Bord de l'écran courant côté trône du tueur, comme au changement d'écran.
            assertEquals(RespawnPolicy.respawnX(match.getCurrentScreen(), killer, victim), victim.getX());
        }
    }

    /** Une parade réelle conserve la phase neutre du match et n'amorce aucun délai de mort. */
    @Test void liveMatchParryDoesNotKillOrGrantPriority() {
        Fighter first = Fighters.knight(2200f, 48f, 48f);
        Fighter second = Fighters.knight(2260f, 48f, 48f, false);
        Match match = new Match();
        MatchGameplay gameplay = new MatchGameplay(match, first, second,
                List.of(new Box(0f, 0f, 4480f, 48f)), List.of(), 4480f);
        first.attack(AttackHeight.MID); second.attack(AttackHeight.MID);
        List<CombatResult> events = new ArrayList<>();
        new CombatLoop(first, second, new CombatResolver(), 4480f, gameplay, events::add).advance(0.1f);
        assertEquals(1, events.size()); assertEquals(CombatResult.Type.PARRY, events.get(0).type());
        assertNull(match.getPriority()); assertNull(match.getRespawningPlayer());
        assertFalse(first.isDead()); assertFalse(second.isDead());
        assertTrue(first.isParryBlocked()); assertTrue(second.isParryBlocked());
        assertEquals(2176f, first.getX()); assertEquals(2284f, second.getX());
    }
    /** Le grand delta ne saute pas MID, même s'il dépasse toute la durée du coup. */
    @Test void largeDeltaEmitsOnlyOneHitAndDoesNotChangeMatch() {
        Fighter a = Fighters.knight(100f, 48f, 48f);
        Fighter b = Fighters.knight(130f, 48f, 48f);
        a.attack(AttackHeight.MID);
        List<CombatResult> events = new ArrayList<>();
        new CombatLoop(a, b, new CombatResolver(), 1000f, events::add).advance(1f);
        assertEquals(1, events.size());
        assertEquals(CombatResult.Type.HIT, events.get(0).type());
        assertFalse(a.isAttacking());
        assertEquals(100f, a.getX());
        assertEquals(130f, b.getX());
        assertFalse(b.isParryBlocked());
    }

    /** Même blocage pour J1/J2, commandes rejetées, puis restitution de toutes les actions. */
    @Test void parryPushes24BlocksForPointThreeAndReturnsControl() {
        for (boolean swapped : new boolean[]{false, true}) {
            Fighter left = Fighters.knight(100f, 48f, 48f);
            Fighter right = Fighters.knight(160f, 48f, 48f, false);
            left.attack(AttackHeight.MID); right.attack(AttackHeight.MID);
            left.update(FighterClass.KNIGHT.getStats().attackFrameDuration()); right.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
            List<CombatResult> events = new ArrayList<>();
            CombatResolver resolver = new CombatResolver();
            new CombatLoop(swapped ? right : left, swapped ? left : right, resolver, 1000f, events::add)
                    .advance(0.001f);
            assertEquals(1, events.size());
            assertEquals(CombatResult.Type.PARRY, events.get(0).type());
            assertEquals(76f, left.getX()); assertEquals(184f, right.getX());
            for (Fighter knight : new Fighter[]{left, right}) {
                assertFalse(knight.isAttacking());
                assertNull(knight.getAttackHitbox());
                knight.move(1); knight.jump(); knight.roll(); knight.crouch(true);
                knight.attack(AttackHeight.HIGH);
                knight.update(0.299f);
                assertTrue(knight.isParryBlocked());
                assertFalse(knight.isMoving()); assertFalse(knight.isRising());
                assertFalse(knight.isRolling()); assertFalse(knight.isCrouching());
                assertFalse(knight.isAttacking());
                knight.update(0.001f);
                assertFalse(knight.isParryBlocked());
                knight.move(1); knight.update(0.01f); assertTrue(knight.isMoving());
                knight.crouch(true); assertTrue(knight.isCrouching());
                knight.crouch(false); knight.jump(); assertTrue(knight.isRising());
            }
            assertEquals(CombatResult.Type.NONE, resolver.resolve(left, right).type());
        }
    }

    /** Chaque hauteur survit à un delta couvrant préparation, activité et retour, dans les deux sens. */
    @Test void everyAttackIsDetectedAcrossLargeDeltaInBothDirections() {
        for (AttackHeight height : AttackHeight.values()) {
            for (boolean mirrored : new boolean[]{false, true}) {
                Fighter attacker = Fighters.knight(mirrored ? 130f : 100f, 48f, 48f, !mirrored);
                Fighter target = Fighters.knight(mirrored ? 100f : 130f, 48f, 48f);
                attacker.attack(height);
                List<CombatResult> events = new ArrayList<>();
                new CombatLoop(mirrored ? target : attacker, mirrored ? attacker : target,
                        new CombatResolver(), 1000f, events::add).advance(0.8f);
                assertEquals(1, events.size());
                assertEquals(CombatResult.Type.HIT, events.get(0).type());
                assertEquals(mirrored ? PlayerId.P2 : PlayerId.P1, events.get(0).attacker());
                assertFalse(attacker.isAttacking());
            }
        }
    }

    /** La pause ne simule rien ; le blocage ne progresse pas non plus avec un delta nul. */
    @Test void zeroDeltaFreezesCombatAndParryIsClampedToMap() {
        Fighter a = Fighters.knight(15f, 48f, 48f);
        Fighter b = Fighters.knight(75f, 48f, 48f, false);
        a.attack(AttackHeight.MID); b.attack(AttackHeight.MID);
        List<CombatResult> events = new ArrayList<>();
        CombatLoop loop = new CombatLoop(a, b, new CombatResolver(), 100f, events::add);
        loop.advance(0f);
        assertEquals(0f, a.getAttackElapsed()); assertTrue(events.isEmpty());
        a.update(FighterClass.KNIGHT.getStats().attackFrameDuration()); b.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
        loop.advance(0.001f);
        assertEquals(10f, a.getX()); assertEquals(90f, b.getX());
        loop.advance(0f);
        assertTrue(a.isParryBlocked()); assertEquals(1, events.size());
        loop.advance(0.31f);
        assertFalse(a.isParryBlocked()); assertFalse(b.isParryBlocked());
        assertEquals(1, events.size());
        // Chaque chevalier reste présent et peut à nouveau attaquer ou rouler.
        a.attack(AttackHeight.LOW); b.roll();
        assertTrue(a.isAttacking()); assertTrue(b.isRolling());
    }
}
