package com.thronerush.rules;

import java.util.Map;
import java.util.Set;

import com.thronerush.config.GameConfig;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Arbitre de la progression : jusqu'où chacun peut aller, quel écran suit la caméra, et qui gagne.
 * Java pur, sans LibGDX. Les morts et leurs réapparitions sont l'affaire de {@link DeathRules}.
 *
 * <ul>
 *   <li>Sans priorité, les deux combattants restent sur l'écran central. Avec la priorité, seul le sens
 *       de son trône est ouvert ; l'adversaire reste sur l'écran courant.</li>
 *   <li>Quand le prioritaire entre dans un nouvel écran, l'adversaire est replacé au bord opposé,
 *       sans protection : ce n'est pas une mort.</li>
 *   <li>Le prioritaire gagne la manche dès qu'il entre dans sa zone « victoire », ou la dépasse.</li>
 * </ul>
 */
final class Referee {
    private final Match match;
    private final Fighter first, second;
    /** Zone « victoire » de chaque joueur ; un joueur sans zone ne peut pas gagner. */
    private final Map<PlayerId, Box> goals;
    private final float arenaWidth;
    private final RespawnPolicy respawnPolicy;
    /**
     * Dernier écran vu par l'arbitre. Les règles de mort peuvent déjà avoir déplacé la caméra :
     * comparer à cet écran détecte quand même l'avancée du prioritaire.
     */
    private int lastScreen;

    /**
     * @param match état du match
     * @param first combattant J1
     * @param second combattant J2
     * @param goals zone « victoire » de chaque joueur
     * @param arenaWidth largeur totale de la carte
     * @param respawnPolicy placement de l'adversaire quand le prioritaire change d'écran
     */
    Referee(Match match, Fighter first, Fighter second, Map<PlayerId, Box> goals, float arenaWidth,
            RespawnPolicy respawnPolicy) {
        if (match == null || first == null || second == null || goals == null || respawnPolicy == null) {
            throw new IllegalArgumentException("match, combattants, trônes et politique de réapparition obligatoires");
        }
        this.match = match;
        this.first = first;
        this.second = second;
        this.goals = Map.copyOf(goals);
        this.arenaWidth = arenaWidth;
        this.respawnPolicy = respawnPolicy;
        this.lastScreen = match.getCurrentScreen();
    }

    /**
     * Ferme les sorties interdites à partir des bords réels de la hurtbox.
     * Sans priorité, les deux restent au centre. Avec priorité, seul son sens d'objectif est ouvert.
     * Après une transition, le nouveau bord arrière devient fermé ; l'adversaire est ramené dans
     * ce nouvel écran pour rester visible et ne pas contourner les règles par l'arrière.
     */
    void constrainProgression() {
        float left = Match.screenLeftX(match.getCurrentScreen());
        float right = Math.min(arenaWidth, left + GameConfig.SCREEN_WIDTH);
        PlayerId priority = match.getPriority();
        if (priority == null) {
            first.constrainTo(left, right);
            second.constrainTo(left, right);
            return;
        }
        Fighter leader = fighter(priority);
        boolean forwardRight = priority.getGoalDirection() > 0;
        leader.constrainTo(forwardRight ? left : 0f, forwardRight ? arenaWidth : right);
        if (!leader.isDead()) match.followPriority(leader.getX());
        left = Match.screenLeftX(match.getCurrentScreen());
        right = Math.min(arenaWidth, left + GameConfig.SCREEN_WIDTH);
        leader.constrainTo(forwardRight ? left : 0f, forwardRight ? arenaWidth : right);
        fighter(priority.opponent()).constrainTo(left, right);
    }

    /**
     * À appeler une fois par image, après la simulation et les chutes : caméra, replacement, victoire.
     * @param justRespawned joueurs déjà replacés à cette image par les règles de mort, à ne pas déplacer
     */
    void update(Set<PlayerId> justRespawned) {
        if (match.isOver()) return;
        PlayerId priority = match.getPriority();
        if (priority == null) return; // duel central avant le premier kill : pas d'écran à suivre
        Fighter leader = fighter(priority);
        if (leader.isDead()) return;

        match.followPriority(leader.getX());
        int screen = match.getCurrentScreen();
        boolean advanced = (screen - lastScreen) * priority.getGoalDirection() > 0;
        lastScreen = screen;

        Fighter opponent = fighter(priority.opponent());
        if (advanced && !opponent.isDead() && !justRespawned.contains(priority.opponent())) {
            respawnPolicy.respawnAhead(opponent, priority, screen);
        }
        if (hasReachedGoal(priority, leader)) match.reachGoal(priority);
    }

    /** Un joueur atteint son trône dès qu'il entre dans sa zone « victoire », ou la dépasse. */
    private boolean hasReachedGoal(PlayerId player, Fighter fighter) {
        Box goal = goals.get(player);
        if (goal == null) return false;
        return player.getGoalDirection() > 0 ? fighter.getX() >= goal.x() : fighter.getX() <= goal.right();
    }

    /** @return l'unique instance de modèle de ce joueur */
    private Fighter fighter(PlayerId player) {
        return player.select(first, second);
    }
}
