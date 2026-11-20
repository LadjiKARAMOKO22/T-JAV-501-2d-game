package com.thronerush.rules;

import java.util.List;
import com.thronerush.config.GameConfig;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Relie les décisions de combat aux chevaliers et au match, sans clavier ni rendu LibGDX.
 * Match conserve priorité, séries et compte à rebours ; ce composant applique les conséquences
 * physiques. La recherche d'une place sûre pour réapparaître est déléguée à {@link SafeSpawnFinder}.
 * La même logique sert aux deux joueurs grâce à PlayerId et à sa direction d'objectif.
 */
public final class MatchGameplay {
    private final Match match;
    private final Fighter first, second;
    /** Places sûres de réapparition, calculées sur le terrain de la manche. */
    private final SafeSpawnFinder spawnFinder;
    private final float arenaWidth;
    /** Un ancien événement ne doit pas tuer une nouvelle vie après sa réapparition. */
    private final long[] lastKillAttack = {-1L, -1L};

    /**
     * @param match source de vérité des règles de partie
     * @param first chevalier J1
     * @param second chevalier J2
     * @param solids obstacles et surfaces Tiled en coordonnées monde
     * @param hazards zones de mort Tiled en coordonnées monde
     * @param arenaWidth largeur totale de la carte
     */
    public MatchGameplay(Match match, Fighter first, Fighter second, List<Box> solids,
                         List<Box> hazards, float arenaWidth) {
        this.match = match;
        this.first = first;
        this.second = second;
        this.spawnFinder = new SafeSpawnFinder(solids, hazards);
        this.arenaWidth = arenaWidth;
    }

    /**
     * Applique uniquement HIT : une parade reste entièrement gérée par le code de combat existant.
     * @param result décision fraîche du resolver, transmise immédiatement par GameScreen
     * @return true pour un nouveau décès, false pour une parade, un doublon ou un match terminé
     */
    public boolean handleCombat(CombatResult result) {
        if (result.type() != CombatResult.Type.HIT || result.attacker() == null
                || result.defender() != result.attacker().opponent()) return false;
        Fighter attacker = knight(result.attacker());
        Fighter victim = knight(result.defender());
        // Pendant sa seconde de protection après une chute, le réapparu ne peut pas être touché.
        if (attacker.isDead() || victim.isDead() || victim.isProtected()
                || lastKillAttack[result.attacker().ordinal()] == attacker.getAttackSequence()) return false;
        if (!match.registerKill(result.attacker(), result.defender())) return false;
        victim.die();
        lastKillAttack[result.attacker().ordinal()] = attacker.getAttackSequence();
        return true;
    }

    /**
     * Avance le délai déjà engagé, puis replace au plus une fois le joueur attendu.
     * Appel avant l'arbitrage du sous-pas : un kill nouveau ne perd pas rétroactivement son délai.
     * @param delta secondes non suspendues du sous-pas commun aux deux chevaliers
     */
    public void update(float delta) {
        if (match.isOver()) return;
        match.update(delta);
        constrainProgression();
        if (!match.isRespawnReady() || match.getPriority() == null) return;
        PlayerId player = match.getRespawningPlayer();
        Fighter returning = knight(player);
        Fighter leader = knight(match.getPriority());
        spawnFinder.find(returning, leader, match.getPriority().getGoalDirection(), screenLeft())
                .ifPresent(spawn -> {
                    returning.respawn(spawn.x(), spawn.y(), spawn.x() < leader.getX());
                    returning.protect(); // une seconde sans attaquer ni être touché, avec clignotement
                    match.completeRespawn(player);
                });
        // Si aucun support sûr n'existe, conserver le mort et l'attente à zéro.
        // Le placement sera réessayé après le déplacement du vivant, sans inventer de terrain.
    }

    /** @return true si une expiration de délai doit être observée entre deux sous-pas de combat. */
    public boolean isWaitingForRespawn() { return match.getRespawningPlayer() != null; }

    /**
     * Ferme les sorties interdites à partir des bords réels de la hurtbox.
     * Sans priorité, les deux restent au centre. Avec priorité, seul son sens d'objectif est ouvert.
     * Après une transition, le nouveau bord arrière devient fermé ; l'adversaire vivant est
     * ramené dans ce nouvel écran pour rester visible et ne pas contourner les règles par l'arrière.
     */
    public void constrainProgression() {
        float left = screenLeft();
        float right = Math.min(arenaWidth, left + GameConfig.SCREEN_WIDTH);
        PlayerId priority = match.getPriority();
        if (priority == null) {
            first.constrainTo(left, right);
            second.constrainTo(left, right);
            return;
        }
        Fighter leader = knight(priority);
        boolean forwardRight = priority.getGoalDirection() > 0;
        leader.constrainTo(forwardRight ? left : 0f, forwardRight ? arenaWidth : right);
        if (!leader.isDead()) match.followPriority(leader.getX());
        left = screenLeft();
        right = Math.min(arenaWidth, left + GameConfig.SCREEN_WIDTH);
        leader.constrainTo(forwardRight ? left : 0f, forwardRight ? arenaWidth : right);
        knight(priority.opponent()).constrainTo(left, right);
    }

    /**
     * @param player identité du joueur
     * @return son unique instance de modèle
     */
    private Fighter knight(PlayerId player) { return player.select(first, second); }

    /** @return bord gauche de l'écran courant dans le repère de la carte. */
    private float screenLeft() {
        return Match.screenCenterX(match.getCurrentScreen()) - GameConfig.SCREEN_WIDTH / 2f;
    }
}
