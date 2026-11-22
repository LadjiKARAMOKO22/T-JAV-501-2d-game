package com.thronerush.rules;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Toutes les morts d'une manche, quelle qu'en soit la cause, et les réapparitions qui les suivent.
 * Java pur, sans LibGDX. C'est le seul endroit qui tue un combattant ou le fait revenir après une mort.
 *
 * <table>
 *   <caption>Règles communes et différences selon la cause</caption>
 *   <tr><th></th><th>Coup d'épée</th><th>Chute dans un trou</th></tr>
 *   <tr><td>Priorité</td><td colspan="2">donnée à l'adversaire du mort</td></tr>
 *   <tr><td>Délai</td><td>1 s, puis +0,5 s par mort d'affilée (3 s au plus)</td><td>aucun</td></tr>
 *   <tr><td>Placement</td><td>place sûre la plus proche du bord ({@link SafeSpawnFinder})</td>
 *       <td>bord de l'écran ({@link RespawnPolicy})</td></tr>
 *   <tr><td>Protection</td><td colspan="2">une seconde, sans attaquer ni être touché</td></tr>
 * </table>
 *
 * La même logique sert aux deux joueurs grâce à {@link PlayerId} et à sa direction d'objectif.
 */
final class DeathRules {
    /** État de la partie : compteur de morts, priorité, écran courant et délai de réapparition. */
    private final Match match;
    /** Combattant de J1, seule instance de modèle de ce joueur pendant la manche. */
    private final Fighter first;
    /** Combattant de J2, seule instance de modèle de ce joueur pendant la manche. */
    private final Fighter second;
    /** Places sûres après un coup d'épée, calculées sur le terrain de la manche. */
    private final SafeSpawnFinder spawnFinder;
    /** Bord de réapparition après une chute. */
    private final RespawnPolicy respawnPolicy;
    /** Un ancien événement ne doit pas tuer une nouvelle vie après sa réapparition. */
    private final long[] lastKillAttack = {-1L, -1L};

    /**
     * Prépare les règles de mort d'une manche. Les places sûres sont calculées une fois,
     * à partir du terrain fourni.
     *
     * @param match source de vérité des règles de partie
     * @param first combattant J1
     * @param second combattant J2
     * @param solids obstacles et surfaces en coordonnées monde
     * @param hazards zones de mort en coordonnées monde
     * @param respawnPolicy placement au bord de l'écran, utilisé après une chute
     * @throws IllegalArgumentException si {@code match}, un combattant ou {@code respawnPolicy} vaut {@code null}
     */
    DeathRules(Match match, Fighter first, Fighter second, List<Box> solids, List<Box> hazards,
               RespawnPolicy respawnPolicy) {
        if (match == null || first == null || second == null || respawnPolicy == null) {
            throw new IllegalArgumentException("match, combattants et politique de réapparition obligatoires");
        }
        this.match = match;
        this.first = first;
        this.second = second;
        this.spawnFinder = new SafeSpawnFinder(solids, hazards);
        this.respawnPolicy = respawnPolicy;
    }

    /**
     * Mort au coup d'épée. Applique uniquement HIT : une parade reste gérée par la boucle de combat.
     *
     * @param result décision fraîche du resolver
     * @return {@code true} pour un nouveau décès, {@code false} pour une parade, un doublon ou un match terminé
     */
    boolean handleCombat(CombatResult result) {
        if (result.type() != CombatResult.Type.HIT || result.attacker() == null
                || result.defender() != result.attacker().opponent()) return false;
        Fighter attacker = fighter(result.attacker());
        Fighter victim = fighter(result.defender());
        // Pendant sa seconde de protection après une mort, le réapparu ne peut pas être touché.
        if (attacker.isDead() || victim.isDead() || victim.isProtected()
                || lastKillAttack[result.attacker().ordinal()] == attacker.getAttackSequence()) return false;
        if (!match.registerKill(result.attacker(), result.defender())) return false;
        victim.die();
        lastKillAttack[result.attacker().ordinal()] = attacker.getAttackSequence();
        return true;
    }

    /**
     * Mort par chute : le combattant entré dans une zone mortelle réapparaît dans la même image,
     * au bord de l'écran du prioritaire. Si les deux tombent ensemble, la mort de J2, traitée en dernier,
     * décide de la priorité.
     *
     * @return joueurs tombés à cette image, déjà replacés : les règles de progression ne doivent pas les déplacer
     */
    Set<PlayerId> handleFalls() {
        Set<PlayerId> fallen = EnumSet.noneOf(PlayerId.class);
        if (match.isOver()) return fallen;
        for (PlayerId player : PlayerId.values()) {
            Fighter fighter = fighter(player);
            if (!fighter.isDead() && fighter.isInDeathZone()) fallen.add(player);
        }
        for (PlayerId player : fallen) match.kill(player);
        if (fallen.isEmpty()) return fallen;

        PlayerId priority = match.getPriority();
        Fighter leader = fighter(priority);
        // Prioritaire mort à l'épée : le tombé reste dans le trou et sera retraité à l'image suivante.
        if (leader.isDead()) return fallen;
        match.followPriority(leader.getX());
        int screen = match.getCurrentScreen();
        if (fallen.contains(priority.opponent())) {
            reviveAtEdge(priority.opponent(), priority, screen);
        }
        if (fallen.contains(priority)) {
            // Double chute : le prioritaire revient au bord d'où il vient, face à l'adversaire.
            reviveAtEdge(priority, priority.opponent(), screen);
        }
        return fallen;
    }

    /**
     * Avance le délai d'une mort à l'épée, puis replace au plus une fois le joueur attendu.
     * À appeler après les règles de progression du sous-pas, qui fixent l'écran courant.
     *
     * @param delta secondes non suspendues du sous-pas commun aux deux combattants
     */
    void update(float delta) {
        if (match.isOver()) return;
        match.update(delta);
        if (!match.isRespawnReady() || match.getPriority() == null) return;
        PlayerId player = match.getRespawningPlayer();
        Fighter returning = fighter(player);
        Fighter leader = fighter(match.getPriority());
        // Le réapparu revient sur l'écran où se trouve le prioritaire vivant.
        if (!leader.isDead()) match.followPriority(leader.getX());
        spawnFinder.find(returning, leader, match.getPriority().getGoalDirection(),
                        Match.screenLeftX(match.getCurrentScreen()))
                .ifPresent(spawn -> {
                    revive(returning, spawn.x(), spawn.y(), spawn.x() < leader.getX());
                    match.completeRespawn(player);
                });
        // Si aucun support sûr n'existe, conserver le mort et l'attente à zéro.
        // Le placement sera réessayé après le déplacement du vivant, sans inventer de terrain.
    }

    /**
     * Indique qu'un joueur mort à l'épée attend encore sa réapparition.
     *
     * @return {@code true} si une expiration de délai doit être observée entre deux sous-pas de combat
     */
    boolean isWaitingForRespawn() {
        return match.getRespawningPlayer() != null;
    }

    /**
     * Replace un tombé au bord de l'écran, côté trône de {@code ahead}, face à lui.
     *
     * @param player joueur tombé à replacer
     * @param ahead joueur dont le trône fixe le bord de réapparition
     * @param screen index de l'écran courant, déjà aligné sur le prioritaire
     */
    private void reviveAtEdge(PlayerId player, PlayerId ahead, int screen) {
        Fighter fighter = fighter(player);
        revive(fighter, RespawnPolicy.respawnX(screen, ahead, fighter), respawnPolicy.getGroundY(),
                RespawnPolicy.respawnFacingRight(ahead));
    }

    /**
     * Toute réapparition après une mort, quelle qu'en soit la cause, donne la même protection.
     *
     * @param fighter combattant mort à faire revenir
     * @param x position horizontale de réapparition, en coordonnées monde
     * @param y position verticale des pieds, en coordonnées monde
     * @param facingRight {@code true} pour regarder vers la droite à la réapparition
     */
    private static void revive(Fighter fighter, float x, float y, boolean facingRight) {
        fighter.respawn(x, y, facingRight);
        fighter.protect();
    }

    /**
     * Associe un joueur à son combattant.
     *
     * @param player joueur recherché
     * @return l'unique instance de modèle de ce joueur
     */
    private Fighter fighter(PlayerId player) {
        return player.select(first, second);
    }
}
