package com.thronerush.rules;

import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Arbitre : relie à chaque image les chevaliers au {@link Match}. Java pur, sans LibGDX.
 *
 * <ul>
 *   <li>Un chevalier qui tombe dans un trou meurt : l'adversaire prend la priorité.</li>
 *   <li>Le mort réapparaît aussitôt sur l'écran courant, au bord d'où il vient, face au prioritaire.</li>
 *   <li>Quand le prioritaire entre dans un nouvel écran, l'adversaire est replacé au bord opposé.</li>
 * </ul>
 * Seule la réapparition après une mort donne une seconde de protection (voir {@link Fighter#protect}) ;
 * le replacement au changement d'écran n'en donne pas.
 * Les morts au coup d'épée (et leur délai) restent gérés par {@link MatchGameplay}.
 */
public class Referee {
    private final Match match;
    private final RespawnPolicy respawnPolicy;
    /**
     * Dernier écran vu par l'arbitre. MatchGameplay peut déjà avoir déplacé la caméra pendant
     * le combat : comparer à cet écran détecte quand même l'avancée du prioritaire.
     */
    private int lastScreen;

    public Referee(Match match, RespawnPolicy respawnPolicy) {
        if (match == null || respawnPolicy == null) {
            throw new IllegalArgumentException("match et respawnPolicy sont obligatoires");
        }
        this.match = match;
        this.respawnPolicy = respawnPolicy;
        this.lastScreen = match.getCurrentScreen();
    }

    /**
     * À appeler après la mise à jour des chevaliers.
     *
     * @param knight1 chevalier du joueur 1
     * @param knight2 chevalier du joueur 2 (null accepté : partie à un seul chevalier)
     */
    public void update(Fighter knight1, Fighter knight2) {
        if (match.isOver()) {
            return;
        }
        // 1. Chutes. Si les deux tombent dans la même image, la dernière mort décide de la priorité.
        boolean fell1 = hasFallen(knight1);
        boolean fell2 = hasFallen(knight2);
        if (fell1) match.kill(PlayerId.P1);
        if (fell2) match.kill(PlayerId.P2);

        PlayerId priority = match.getPriority();
        if (priority == null) {
            return; // duel central avant le premier kill : pas d'écran à suivre
        }
        Fighter priorityKnight = knightOf(priority, knight1, knight2);
        Fighter opponent = knightOf(priority.opponent(), knight1, knight2);
        boolean opponentFell = priority == PlayerId.P1 ? fell2 : fell1;
        boolean priorityFell = priority == PlayerId.P1 ? fell1 : fell2;
        if (priorityKnight == null || priorityKnight.isDead()) {
            return;
        }

        // 2. Caméra sur le prioritaire (vivant : il n'est pas tombé, sauf double chute).
        match.followPriority(priorityKnight.getX());
        int screen = match.getCurrentScreen();
        boolean advanced = (screen - lastScreen) * priority.getGoalDirection() > 0;
        lastScreen = screen;

        // 3. Réapparitions sur l'écran courant. Seul un mort est protégé, pas un simple replacement.
        // Un adversaire tué à l'épée attend son délai : MatchGameplay le replacera.
        if (opponent != null && !opponent.isDead() && (advanced || opponentFell)) {
            respawnPolicy.respawnAhead(opponent, priority, screen);
            if (opponentFell) opponent.protect();
        }
        if (priorityFell) {
            // Double chute : le prioritaire revient au bord d'où il vient, face à l'adversaire.
            respawnPolicy.respawnAhead(priorityKnight, priority.opponent(), screen);
            priorityKnight.protect();
        }
    }

    private static boolean hasFallen(Fighter knight) {
        return knight != null && !knight.isDead() && knight.isInDeathZone();
    }

    private static Fighter knightOf(PlayerId player, Fighter knight1, Fighter knight2) {
        return player == PlayerId.P1 ? knight1 : knight2;
    }
}
