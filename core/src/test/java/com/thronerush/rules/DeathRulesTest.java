package com.thronerush.rules;

import java.util.List;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Scénarios communs aux deux joueurs : conséquences, progression et placement sur un vrai support. */
class MatchGameplayTest {
    private static final float WIDTH = 4480f;
    private static final List<Box> FLOOR = List.of(new Box(0f, 0f, WIDTH, 48f));

    /** @param killer auteur ; @return événement synthétique pour isoler les règles de match. */
    private CombatResult hit(PlayerId killer) {
        return new CombatResult(CombatResult.Type.HIT, killer, killer.opponent(),
                AttackHeight.MID, null);
    }

    /** Chaque kill donne la priorité à son auteur, une seule fois, avec un délai initial de 1 s. */
    @Test void killTransfersPriorityAndIgnoresDuplicatesIncludingAfterRespawn() {
        for (PlayerId killer : PlayerId.values()) {
            Match match = new Match();
            Fighter a = Fighters.knight(2200f, 48f, 48f);
            Fighter b = Fighters.knight(2230f, 48f, 48f, false);
            Fighter attacker = killer == PlayerId.P1 ? a : b;
            Fighter victim = killer == PlayerId.P1 ? b : a;
            attacker.attack(AttackHeight.MID);
            MatchGameplay gameplay = new MatchGameplay(match, a, b, FLOOR, List.of(), WIDTH);
            assertTrue(gameplay.handleCombat(hit(killer)));
            assertTrue(victim.isDead()); assertFalse(attacker.isDead());
            assertEquals(killer, match.getPriority());
            assertEquals(1f, match.getRespawnRemaining());
            assertFalse(gameplay.handleCombat(hit(killer)));
            assertEquals(1, match.getConsecutiveDeaths(killer.opponent()));
            gameplay.update(0.999f); assertTrue(victim.isDead());
            gameplay.update(0.001f); assertFalse(victim.isDead());
            assertNull(match.getRespawningPlayer());
            // Bord de l'écran courant côté trône du tueur, comme au changement d'écran.
            assertEquals(RespawnPolicy.respawnX(match.getCurrentScreen(), killer, victim), victim.getX());
            assertEquals(victim.getX() < attacker.getX(), victim.isFacingRight());
            long life = victim.getLifeSequence();
            gameplay.update(4f); assertEquals(life, victim.getLifeSequence());
            assertFalse(gameplay.handleCombat(hit(killer)));
        }
    }

    /** Les séries persistent à la réapparition, plafonnent à 3 s et se remettent à zéro en tuant. */
    @Test void consecutiveDeathsIncreaseIndependentlyAndResetOnKill() {
        Match match = new Match();
        for (int death = 1; death <= 7; death++) {
            assertTrue(match.registerKill(PlayerId.P1, PlayerId.P2));
            assertEquals(Math.min(3f, 1f + (death - 1) * 0.5f), match.getRespawnRemaining());
            assertEquals(death, match.getConsecutiveDeaths(PlayerId.P2));
            assertEquals(0, match.getConsecutiveDeaths(PlayerId.P1));
            assertFalse(match.registerKill(PlayerId.P1, PlayerId.P2));
            match.update(4f); match.completeRespawn(PlayerId.P2);
        }
        assertTrue(match.registerKill(PlayerId.P2, PlayerId.P1));
        assertEquals(0, match.getConsecutiveDeaths(PlayerId.P2));
        assertEquals(1f, match.getRespawnRemaining());
        match.update(1f); match.completeRespawn(PlayerId.P1);
        assertTrue(match.registerKill(PlayerId.P1, PlayerId.P2));
        assertEquals(1f, match.getRespawnRemaining());
        assertThrows(IllegalArgumentException.class, () -> Match.respawnDelayFor(0));
    }

    /** Le duel neutre ferme les deux sorties en tenant compte des 20 pixels du corps. */
    @Test void neutralPlayersCannotLeaveCentralScreenByRunningOrRolling() {
        Match match = new Match();
        Fighter a = Fighters.knight(1931f, 48f, 48f, false);
        Fighter b = Fighters.knight(2549f, 48f, 48f);
        MatchGameplay gameplay = new MatchGameplay(match, a, b, FLOOR, List.of(), WIDTH);
        a.move(-1); b.roll(); a.update(1f); b.update(1f);
        gameplay.constrainProgression();
        assertEquals(1920f, a.getHurtbox().x());
        assertEquals(2560f, b.getHurtbox().x() + b.getHurtbox().width());
        assertNull(match.getPriority()); assertEquals(0, match.getCurrentScreen());
    }

    /** Seul le prioritaire franchit son bord avant ; le bord arrière reste fermé après transition. */
    @Test void progressionAndCameraUsePriorityDirectionForBothPlayers() {
        for (PlayerId player : PlayerId.values()) {
            Match match = new Match(player);
            Fighter a = Fighters.knight(2240f, 48f, 48f);
            Fighter b = Fighters.knight(2240f, 48f, 48f);
            Fighter leader = player == PlayerId.P1 ? a : b;
            Fighter other = player == PlayerId.P1 ? b : a;
            int direction = player.getGoalDirection();
            MatchGameplay gameplay = new MatchGameplay(match, a, b, FLOOR, List.of(), WIDTH);
            other.move(direction); other.update(10f);
            gameplay.constrainProgression();
            assertEquals(0, Match.screenIndexAt(other.getX()));
            leader.move(-direction); leader.update(10f);
            gameplay.constrainProgression();
            assertEquals(0, match.getCurrentScreen());
            leader.move(direction); leader.update(6f);
            gameplay.constrainProgression();
            assertEquals(direction, match.getCurrentScreen());
            assertEquals(direction, Match.screenIndexAt(other.getX()));
            leader.move(-direction); leader.update(10f);
            gameplay.constrainProgression();
            assertEquals(direction, match.getCurrentScreen());
        }
    }

    /** À un bord, un repli sûr derrière vaut mieux qu'une superposition ou une sortie d'écran. */
    @Test void nearEdgeRespawnUsesSafeFallbackAndKeepsWholeBodyInsideMargin() {
        for (PlayerId player : PlayerId.values()) {
            Match match = new Match();
            Fighter a = Fighters.knight(player == PlayerId.P1 ? 2540f : 2100f, 48f, 48f);
            Fighter b = Fighters.knight(player == PlayerId.P2 ? 1940f : 2200f, 48f, 48f, false);
            Fighter leader = player == PlayerId.P1 ? a : b;
            Fighter returning = player == PlayerId.P1 ? b : a;
            MatchGameplay gameplay = new MatchGameplay(match, a, b, FLOOR, List.of(), WIDTH);
            gameplay.handleCombat(hit(player)); gameplay.update(1f);
            assertFalse(returning.isDead());
            Box body = returning.getHurtbox();
            assertTrue(body.x() >= 1952f);
            assertTrue(body.x() + body.width() <= 2528f);
            assertFalse(body.overlaps(leader.getHurtbox()));
            assertTrue((returning.getX() - leader.getX()) * player.getGoalDirection() < 0f);
        }
    }

    /** Un trou ou une zone mortelle sous le point idéal impose une autre place réellement supportée. */
    @Test void placementAvoidsHolesHazardsAndSolidObstacles() {
        Match match = new Match();
        Fighter a = Fighters.knight(2200f, 48f, 48f);
        Fighter b = Fighters.knight(2230f, 48f, 48f);
        List<Box> terrain = List.of(new Box(1920f, 0f, 450f, 48f),
                new Box(2430f, 0f, 130f, 48f), new Box(2320f, 48f, 40f, 64f));
        List<Box> hazards = List.of(new Box(2430f, 48f, 60f, 32f));
        MatchGameplay gameplay = new MatchGameplay(match, a, b, terrain, hazards, WIDTH);
        gameplay.handleCombat(hit(PlayerId.P1)); gameplay.update(1f);
        assertFalse(b.isDead());
        assertFalse(b.getHurtbox().overlaps(a.getHurtbox()));
        for (Box solid : terrain) assertFalse(b.getHurtbox().overlaps(solid));
        for (Box hazard : hazards) assertFalse(b.getHurtbox().overlaps(hazard));
        assertTrue(b.getX() <= 2360f || b.getX() >= 2500f);
    }

    /** Une carte sans place sûre n'invente pas un sol ; l'attente peut aboutir après déplacement du vivant. */
    @Test void impossiblePlacementWaitsAtZeroAndRetriesExactlyOnce() {
        Match match = new Match();
        Fighter a = Fighters.knight(2200f, 48f, 48f);
        Fighter b = Fighters.knight(2230f, 48f, 48f);
        List<Box> narrowSupport = List.of(new Box(2190f, 0f, 20f, 48f));
        MatchGameplay gameplay = new MatchGameplay(match, a, b, narrowSupport, List.of(), WIDTH);
        gameplay.handleCombat(hit(PlayerId.P1)); gameplay.update(1f);
        assertTrue(b.isDead()); assertTrue(match.isRespawnReady());
        assertEquals(PlayerId.P2, match.getRespawningPlayer());
        a.move(1); a.update(1f); gameplay.update(0.01f);
        assertFalse(b.isDead()); assertEquals(2200f, b.getX());
        gameplay.update(1f); assertEquals(1L, b.getLifeSequence());
    }

    /** Les morts ne participent plus au resolver, et une parade n'affecte ni séries ni priorité. */
    @Test void deadKnightsAndParriesNeverRegisterKills() {
        Match match = new Match();
        Fighter a = Fighters.knight(2200f, 48f, 48f);
        Fighter b = Fighters.knight(2230f, 48f, 48f, false);
        MatchGameplay gameplay = new MatchGameplay(match, a, b, FLOOR, List.of(), WIDTH);
        assertFalse(gameplay.handleCombat(new CombatResult(CombatResult.Type.PARRY,
                null, null, AttackHeight.MID, AttackHeight.MID)));
        assertNull(match.getPriority()); assertNull(match.getRespawningPlayer());
        a.attack(AttackHeight.MID); a.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
        b.die();
        assertEquals(CombatResult.Type.NONE, new CombatResolver().resolve(a, b).type());
        assertFalse(gameplay.handleCombat(hit(PlayerId.P1)));
        assertFalse(gameplay.handleCombat(hit(PlayerId.P2)));
        assertEquals(0, match.getConsecutiveDeaths(PlayerId.P2));
    }

    /**
     * Écran +3 de castle.tmx : le bord droit est en haut de l'escalier du trône (marches à 64, 80, 96).
     * Le réapparu doit être posé sur la marche du haut, au bord de l'écran, et pas au pied de l'escalier.
     */
    @Test void respawnClimbsOnTheStairsAtTheScreenEdge() {
        List<Box> lastScreen = List.of(
                new Box(3568f, 0f, 912f, 48f),     // sol
                new Box(4160f, 48f, 320f, 16f),    // marche à 64
                new Box(4224f, 64f, 256f, 16f),    // marche à 80
                new Box(4288f, 80f, 192f, 16f));   // marche à 96
        Match match = new Match();
        Fighter a = Fighters.knight(4000f, 48f, 48f);
        Fighter b = Fighters.knight(4030f, 48f, 48f, false);
        a.attack(AttackHeight.MID);
        MatchGameplay gameplay = new MatchGameplay(match, a, b, lastScreen, List.of(), WIDTH);
        assertTrue(gameplay.handleCombat(hit(PlayerId.P1)));
        gameplay.update(1f);
        assertEquals(3, match.getCurrentScreen());
        assertFalse(b.isDead());
        assertEquals(4438f, b.getX());   // corps à 32 px du bord droit (4480)
        assertEquals(96f, b.getY());     // sur la marche du haut
        assertTrue(b.isProtected());
    }
}
