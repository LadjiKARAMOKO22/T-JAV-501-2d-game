package com.thronerush.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Fighters;
import com.thronerush.model.PlayerId;

/** Progression : limites d'écran, caméra, replacement de l'adversaire et victoire sur le trône. */
class RefereeTest {
    private static final float WIDTH = 4480f;
    private static final RespawnPolicy POLICY = new RespawnPolicy(48f);
    /** Trônes aux deux extrémités de la carte, comme dans castle.tmx. */
    private static final Map<PlayerId, Box> GOALS = Map.of(
            PlayerId.P1, new Box(4400f, 48f, 80f, 96f),
            PlayerId.P2, new Box(0f, 48f, 80f, 96f));

    private static Referee referee(Match match, Fighter first, Fighter second) {
        return new Referee(match, first, second, GOALS, WIDTH, POLICY);
    }

    /** Le duel neutre ferme les deux sorties en tenant compte des 20 pixels du corps. */
    @Test void neutralPlayersCannotLeaveCentralScreenByRunningOrRolling() {
        Match match = new Match();
        Fighter a = Fighters.knight(1931f, 48f, 48f, false);
        Fighter b = Fighters.knight(2549f, 48f, 48f);
        Referee referee = referee(match, a, b);
        a.move(-1); b.roll(); a.update(1f); b.update(1f);
        referee.constrainProgression();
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
            Referee referee = referee(match, a, b);
            other.move(direction); other.update(10f);
            referee.constrainProgression();
            assertEquals(0, Match.screenIndexAt(other.getX()));
            leader.move(-direction); leader.update(10f);
            referee.constrainProgression();
            assertEquals(0, match.getCurrentScreen());
            leader.move(direction); leader.update(6f);
            referee.constrainProgression();
            assertEquals(direction, match.getCurrentScreen());
            assertEquals(direction, Match.screenIndexAt(other.getX()));
            leader.move(-direction); leader.update(10f);
            referee.constrainProgression();
            assertEquals(direction, match.getCurrentScreen());
        }
    }

    @Test void enteringANewScreenRespawnsTheOpponentAhead() {
        Match match = new Match(PlayerId.P1);
        Fighter first = Fighters.knight(2600f, 48f, 48f, true);        // vient d'entrer sur l'écran +1
        Fighter second = Fighters.knight(2300f, 48f, 48f, false);
        referee(match, first, second).update(Set.of());
        assertEquals(1, match.getCurrentScreen());
        assertEquals(3158f, second.getX(), 0.001f);
        assertFalse(second.isProtected());               // simple replacement : pas de protection
    }

    /** Un adversaire que les règles de mort viennent de replacer garde sa place et sa protection. */
    @Test void aJustRespawnedOpponentIsNotMovedAgain() {
        Match match = new Match(PlayerId.P1);
        Fighter first = Fighters.knight(2600f, 48f, 48f, true);
        Fighter second = Fighters.knight(2300f, 48f, 48f, false);
        second.protect();
        referee(match, first, second).update(Set.of(PlayerId.P2));
        assertEquals(1, match.getCurrentScreen());
        assertEquals(2300f, second.getX(), 0.001f);
        assertTrue(second.isProtected());
    }

    @Test void nothingMovesWithoutScreenChange() {
        Match match = new Match(PlayerId.P1);
        Fighter first = Fighters.knight(2200f, 48f, 48f, true);
        Fighter second = Fighters.knight(2400f, 48f, 48f, false);
        referee(match, first, second).update(Set.of());
        assertEquals(2200f, first.getX(), 0.001f);
        assertEquals(2400f, second.getX(), 0.001f);
        assertFalse(match.isOver());
    }

    /** Le prioritaire gagne en entrant dans sa zone, pour chaque joueur et chaque sens. */
    @Test void priorityPlayerWinsOnReachingHisThrone() {
        for (PlayerId player : PlayerId.values()) {
            Match match = new Match(player);
            float goalEdge = player == PlayerId.P1 ? 4400f : 80f;
            Fighter leader = Fighters.knight(goalEdge, 48f, 48f, player == PlayerId.P1);
            Fighter other = Fighters.knight(2240f, 48f, 48f);
            Fighter first = player == PlayerId.P1 ? leader : other;
            Fighter second = player == PlayerId.P1 ? other : leader;
            match.followPriority(goalEdge);
            referee(match, first, second).update(Set.of());
            assertEquals(player, match.getWinner(), player.name());
        }
    }

    /** Juste avant la zone, ou dans la zone sans la priorité, la manche continue. */
    @Test void noVictoryBeforeTheThroneOrWithoutPriority() {
        Match before = new Match(PlayerId.P1);
        before.followPriority(4399f);
        referee(before, Fighters.knight(4399f, 48f, 48f), Fighters.knight(4200f, 48f, 48f)).update(Set.of());
        assertFalse(before.isOver());

        Match neutral = new Match();
        referee(neutral, Fighters.knight(4450f, 48f, 48f), Fighters.knight(2240f, 48f, 48f)).update(Set.of());
        assertFalse(neutral.isOver());

        Match noThrone = new Match(PlayerId.P1);
        noThrone.followPriority(4450f);
        new Referee(noThrone, Fighters.knight(4450f, 48f, 48f), Fighters.knight(4200f, 48f, 48f),
                Map.of(), WIDTH, POLICY).update(Set.of());
        assertFalse(noThrone.isOver());
    }

    @Test void rejectsMissingCollaborators() {
        Fighter a = Fighters.knight(0f, 48f, 48f);
        assertThrows(IllegalArgumentException.class, () -> new Referee(null, a, a, GOALS, WIDTH, POLICY));
        assertThrows(IllegalArgumentException.class, () -> new Referee(new Match(), a, a, null, WIDTH, POLICY));
        assertThrows(IllegalArgumentException.class, () -> new Referee(new Match(), a, a, GOALS, WIDTH, null));
    }
}
