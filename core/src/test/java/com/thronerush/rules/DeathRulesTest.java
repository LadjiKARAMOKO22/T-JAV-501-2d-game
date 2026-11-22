package com.thronerush.rules;

import java.util.List;
import java.util.Set;
import com.thronerush.model.Arena;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Morts à l'épée et par chute, pour les deux joueurs : priorité, délai, placement sur un vrai support, protection. */
class DeathRulesTest {
    private static final float WIDTH = 4480f;
    private static final List<Box> FLOOR = List.of(new Box(0f, 0f, WIDTH, 48f));
    private static final RespawnPolicy POLICY = new RespawnPolicy(48f);
    /**
     * Écran +2 de castle.tmx (x 3200 à 3840) : son trou va de x = 3520 à 3568,
     * avec sa zone « mort » de y = 0 à 32.
     */
    private static final Arena SCREEN_PLUS_2 = new Arena(
            List.of(new Box(3200f, 0f, 320f, 48f), new Box(3568f, 0f, 272f, 48f)),
            List.of(),
            List.of(new Box(3520f, 0f, 48f, 32f)));
    /** Bords de réapparition de l'écran +2 : corps à 32 px des bords, donc centre à 42 px. */
    private static final float LEFT_EDGE = 3242f;
    private static final float RIGHT_EDGE = 3798f;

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
            DeathRules deaths = new DeathRules(match, a, b, FLOOR, List.of(), POLICY);
            assertTrue(deaths.handleCombat(hit(killer)));
            assertTrue(victim.isDead()); assertFalse(attacker.isDead());
            assertEquals(killer, match.getPriority());
            assertEquals(1f, match.getRespawnRemaining());
            assertFalse(deaths.handleCombat(hit(killer)));
            assertEquals(1, match.getConsecutiveDeaths(killer.opponent()));
            deaths.update(0.999f); assertTrue(victim.isDead());
            deaths.update(0.001f); assertFalse(victim.isDead());
            assertNull(match.getRespawningPlayer());
            // Bord de l'écran courant côté trône du tueur, comme au changement d'écran.
            assertEquals(RespawnPolicy.respawnX(match.getCurrentScreen(), killer, victim), victim.getX());
            assertEquals(victim.getX() < attacker.getX(), victim.isFacingRight());
            long life = victim.getLifeSequence();
            deaths.update(4f); assertEquals(life, victim.getLifeSequence());
            assertFalse(deaths.handleCombat(hit(killer)));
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



    /** À un bord, un repli sûr derrière vaut mieux qu'une superposition ou une sortie d'écran. */
    @Test void nearEdgeRespawnUsesSafeFallbackAndKeepsWholeBodyInsideMargin() {
        for (PlayerId player : PlayerId.values()) {
            Match match = new Match();
            Fighter a = Fighters.knight(player == PlayerId.P1 ? 2540f : 2100f, 48f, 48f);
            Fighter b = Fighters.knight(player == PlayerId.P2 ? 1940f : 2200f, 48f, 48f, false);
            Fighter leader = player == PlayerId.P1 ? a : b;
            Fighter returning = player == PlayerId.P1 ? b : a;
            DeathRules deaths = new DeathRules(match, a, b, FLOOR, List.of(), POLICY);
            deaths.handleCombat(hit(player)); deaths.update(1f);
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
        DeathRules deaths = new DeathRules(match, a, b, terrain, hazards, POLICY);
        deaths.handleCombat(hit(PlayerId.P1)); deaths.update(1f);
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
        DeathRules deaths = new DeathRules(match, a, b, narrowSupport, List.of(), POLICY);
        deaths.handleCombat(hit(PlayerId.P1)); deaths.update(1f);
        assertTrue(b.isDead()); assertTrue(match.isRespawnReady());
        assertEquals(PlayerId.P2, match.getRespawningPlayer());
        a.move(1); a.update(1f); deaths.update(0.01f);
        assertFalse(b.isDead()); assertEquals(2200f, b.getX());
        deaths.update(1f); assertEquals(1L, b.getLifeSequence());
    }

    /** Les morts ne participent plus au resolver, et une parade n'affecte ni séries ni priorité. */
    @Test void deadKnightsAndParriesNeverRegisterKills() {
        Match match = new Match();
        Fighter a = Fighters.knight(2200f, 48f, 48f);
        Fighter b = Fighters.knight(2230f, 48f, 48f, false);
        DeathRules deaths = new DeathRules(match, a, b, FLOOR, List.of(), POLICY);
        assertFalse(deaths.handleCombat(new CombatResult(CombatResult.Type.PARRY,
                null, null, AttackHeight.MID, AttackHeight.MID)));
        assertNull(match.getPriority()); assertNull(match.getRespawningPlayer());
        a.attack(AttackHeight.MID); a.update(FighterClass.KNIGHT.getStats().attackFrameDuration());
        b.die();
        assertEquals(CombatResult.Type.NONE, new CombatResolver().resolve(a, b).type());
        assertFalse(deaths.handleCombat(hit(PlayerId.P1)));
        assertFalse(deaths.handleCombat(hit(PlayerId.P2)));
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
        DeathRules deaths = new DeathRules(match, a, b, lastScreen, List.of(), POLICY);
        assertTrue(deaths.handleCombat(hit(PlayerId.P1)));
        deaths.update(1f);
        assertEquals(3, match.getCurrentScreen());
        assertFalse(b.isDead());
        assertEquals(4438f, b.getX());   // corps à 32 px du bord droit (4480)
        assertEquals(96f, b.getY());     // sur la marche du haut
        assertTrue(b.isProtected());
    }

    /** Match avec la priorité à J1 et la caméra sur l'écran +2. */
    private static Match onScreenPlus2() {
        Match match = new Match(PlayerId.P1);
        match.followPriority(3300f);
        return match;
    }

    private static DeathRules fallRules(Match match, Fighter first, Fighter second) {
        return new DeathRules(match, first, second, SCREEN_PLUS_2.getSolids(), SCREEN_PLUS_2.getDeathZones(), POLICY);
    }

    @Test void priorityPlayerFallsAndRespawnsAtOnceOnTheSideHeCameFrom() {
        Match match = onScreenPlus2();
        Fighter first = Fighters.knight(3544f, 20f, true, SCREEN_PLUS_2);   // dans la zone « mort »
        Fighter second = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);
        assertEquals(Set.of(PlayerId.P1), fallRules(match, first, second).handleFalls());
        assertEquals(PlayerId.P2, match.getPriority());
        assertEquals(2, match.getCurrentScreen());
        assertEquals(LEFT_EDGE, first.getX(), 0.001f);
        assertEquals(48f, first.getY(), 0.001f);
        assertTrue(first.isFacingRight());
        assertTrue(first.isProtected());
        assertEquals(3700f, second.getX(), 0.001f);         // le survivant n'est pas déplacé
        assertFalse(second.isProtected());
    }

    @Test void opponentFallsAndRespawnsOnHisSideWhilePriorityIsKept() {
        Match match = onScreenPlus2();
        Fighter first = Fighters.knight(3300f, 48f, true, SCREEN_PLUS_2);
        Fighter second = Fighters.knight(3544f, 20f, false, SCREEN_PLUS_2);
        fallRules(match, first, second).handleFalls();
        assertEquals(PlayerId.P1, match.getPriority());
        assertEquals(RIGHT_EDGE, second.getX(), 0.001f);
        assertFalse(second.isFacingRight());
        assertTrue(second.isProtected());
    }

    @Test void fallingThroughTheHoleIsDetectedFrameAfterFrame() {
        Match match = onScreenPlus2();
        Fighter first = Fighters.knight(3544f, 48f, true, SCREEN_PLUS_2);   // au-dessus du trou
        Fighter second = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);
        DeathRules deaths = fallRules(match, first, second);
        for (int i = 0; i < 60 && match.getPriority() == PlayerId.P1; i++) {
            first.update(1f / 60f);
            deaths.handleFalls();
        }
        assertEquals(PlayerId.P2, match.getPriority());
        assertEquals(LEFT_EDGE, first.getX(), 0.001f);
    }

    @Test void bothFallingRespawnFacingEachOther() {
        Match match = onScreenPlus2();
        Fighter first = Fighters.knight(3540f, 20f, true, SCREEN_PLUS_2);
        Fighter second = Fighters.knight(3548f, 20f, false, SCREEN_PLUS_2);
        assertEquals(Set.of(PlayerId.P1, PlayerId.P2), fallRules(match, first, second).handleFalls());
        assertEquals(PlayerId.P1, match.getPriority());      // la mort de J2, traitée en dernier, décide
        assertEquals(LEFT_EDGE, first.getX(), 0.001f);
        assertTrue(first.isFacingRight());
        assertEquals(RIGHT_EDGE, second.getX(), 0.001f);
        assertFalse(second.isFacingRight());
        assertTrue(first.isProtected());
        assertTrue(second.isProtected());
    }

    @Test void nothingHappensWithoutAFall() {
        Match match = onScreenPlus2();
        Fighter first = Fighters.knight(3300f, 48f, true, SCREEN_PLUS_2);
        Fighter second = Fighters.knight(3700f, 48f, false, SCREEN_PLUS_2);
        assertTrue(fallRules(match, first, second).handleFalls().isEmpty());
        assertEquals(3300f, first.getX(), 0.001f);
        assertEquals(3700f, second.getX(), 0.001f);
        assertFalse(first.isProtected());
        assertFalse(second.isProtected());
    }

    /** Une chute et un coup d'épée donnent la même protection : la règle n'est écrite qu'une fois. */
    @Test void everyDeathCauseGivesTheSameProtection() {
        Match fallMatch = onScreenPlus2();
        Fighter fallen = Fighters.knight(3544f, 20f, false, SCREEN_PLUS_2);
        fallRules(fallMatch, Fighters.knight(3300f, 48f, true, SCREEN_PLUS_2), fallen).handleFalls();

        Match swordMatch = new Match();
        Fighter a = Fighters.knight(2200f, 48f, 48f);
        Fighter slain = Fighters.knight(2230f, 48f, 48f, false);
        a.attack(AttackHeight.MID);
        DeathRules deaths = new DeathRules(swordMatch, a, slain, FLOOR, List.of(), POLICY);
        deaths.handleCombat(hit(PlayerId.P1));
        deaths.update(1f);

        assertTrue(fallen.isProtected());
        assertTrue(slain.isProtected());
        assertEquals(fallen.getProtectionRemaining(), slain.getProtectionRemaining());
    }

    @Test void rejectsMissingCollaborators() {
        Fighter a = Fighters.knight(0f, 48f, 48f);
        assertThrows(IllegalArgumentException.class, () -> new DeathRules(null, a, a, FLOOR, List.of(), POLICY));
        assertThrows(IllegalArgumentException.class, () -> new DeathRules(new Match(), a, a, FLOOR, List.of(), null));
    }
}
