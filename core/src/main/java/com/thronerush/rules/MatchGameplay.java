package com.thronerush.rules;

import java.util.Comparator;
import java.util.List;
import com.thronerush.config.GameConfig;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Relie les décisions de combat aux chevaliers et au match, sans clavier ni rendu LibGDX.
 * Match conserve priorité, séries et compte à rebours ; ce composant applique les conséquences
 * physiques et vérifie les placements avec les rectangles de terrain fournis par l'écran.
 * La même logique sert aux deux joueurs grâce à PlayerId et à sa direction d'objectif.
 */
public final class MatchGameplay {
    private final Match match;
    private final Fighter first, second;
    private final List<Box> solids, hazards;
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
        // Le tri permet de vérifier la continuité du support sous toute la largeur du corps.
        this.solids = solids.stream().sorted(Comparator.comparingDouble(Box::x)).toList();
        this.hazards = List.copyOf(hazards);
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
        Spawn spawn = findSpawn(returning, leader, match.getPriority().getGoalDirection());
        if (spawn != null) {
            returning.respawn(spawn.x(), spawn.y(), spawn.x() < leader.getX());
            returning.protect(); // une seconde sans attaquer ni être touché, avec clignotement
            match.completeRespawn(player);
        }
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
    private Fighter knight(PlayerId player) { return player == PlayerId.P1 ? first : second; }

    /** @return bord gauche de l'écran courant dans le repère de la carte. */
    private float screenLeft() {
        return Match.screenCenterX(match.getCurrentScreen()) - GameConfig.SCREEN_WIDTH / 2f;
    }

    /**
     * Vise le bord de l'écran situé du côté où avance le prioritaire, comme le replacement au
     * changement d'écran ({@link RespawnPolicy#respawnX}) : le prioritaire doit à nouveau le battre.
     * Si un trou ou un obstacle occupe ce bord, prend la position sûre la plus proche devant le vivant,
     * sinon la plus proche derrière.
     * La marge de 32 pixels concerne le corps entier, pas seulement son centre.
     * @param returning personnage mort dont on réutilise la géométrie debout
     * @param leader adversaire vivant
     * @param direction sens d'objectif du prioritaire (+1 ou -1)
     * @return position sûre (x et hauteur des pieds), ou null si aucune place n'est praticable dans cet écran
     */
    private Spawn findSpawn(Fighter returning, Fighter leader, int direction) {
        Box old = returning.getHurtbox();
        float offset = old.x() - returning.getX();
        float minimum = screenLeft() + GameConfig.RESPAWN_EDGE_MARGIN - offset;
        float maximum = screenLeft() + GameConfig.SCREEN_WIDTH - GameConfig.RESPAWN_EDGE_MARGIN
                - offset - old.width();
        // Bord de l'écran côté trône du prioritaire, corps à RESPAWN_EDGE_MARGIN du bord.
        float desired = direction > 0 ? maximum : minimum;
        // Tester le point exact évite d'arrondir systématiquement les positions fractionnaires.
        if ((desired - leader.getX()) * direction > 0f) {
            Float floor = floorAt(desired + offset, old, leader);
            if (floor != null) return new Spawn(desired, floor);
        }
        for (boolean requireAhead : new boolean[]{true, false}) {
            Spawn best = null;
            float distance = Float.POSITIVE_INFINITY;
            // Un balayage déterministe d'au plus 640 points suffit ; il n'a lieu qu'à l'expiration.
            for (float x = minimum; x <= maximum; x += 1f) {
                if (requireAhead && (x - leader.getX()) * direction <= 0f) continue;
                float candidateDistance = Math.abs(x - desired);
                if (candidateDistance >= distance) continue;
                Float floor = floorAt(x + offset, old, leader);
                if (floor != null) {
                    best = new Spawn(x, floor);
                    distance = candidateDistance;
                }
            }
            if (best != null) return best;
        }
        return null;
    }

    /**
     * Cherche à cette abscisse la surface la plus basse où le corps tient : sol, marche d'escalier…
     * On essaie le dessus de chaque solide situé sous le corps, du plus bas au plus haut. Au pied
     * d'un escalier, le corps posé sur le sol chevaucherait les marches : on monte jusqu'à la
     * première surface libre. Sous un bloc suspendu, le sol libre est trouvé avant le dessus du bloc.
     * @param left bord gauche du corps proposé
     * @param shape corps debout du réapparu (largeur et hauteur)
     * @param leader adversaire vivant à ne pas superposer
     * @return hauteur des pieds, ou null si aucune surface sûre n'existe à cette abscisse
     */
    private Float floorAt(float left, Box shape, Fighter leader) {
        Box column = new Box(left, 0f, shape.width(), 1f);
        List<Float> tops = solids.stream()
                .filter(solid -> solid.overlapsHorizontally(column))
                .map(solid -> solid.y() + solid.height())
                .distinct().sorted().toList();
        for (float top : tops) {
            if (isSafe(new Box(left, top, shape.width(), shape.height()), leader)) return top;
        }
        return null;
    }

    /** Point de réapparition : centre horizontal et hauteur des pieds. */
    private record Spawn(float x, float y) { }

    /**
     * Vérifie obstacles, zones mortelles, chevauchement avec l'adversaire et support continu.
     * Le support doit couvrir toute la largeur du corps à la hauteur de ses pieds (sol ou marche).
     * @param body corps debout proposé à la réapparition
     * @param leader adversaire vivant à ne pas superposer
     * @return true seulement si toute la largeur repose sur des surfaces Tiled compatibles
     */
    private boolean isSafe(Box body, Fighter leader) {
        if (body.overlaps(leader.getHurtbox())) return false;
        for (Box hazard : hazards) if (body.overlaps(hazard)) return false;
        for (Box solid : solids) if (body.overlaps(solid)) return false;
        float supportedUntil = body.x();
        for (Box solid : solids) {
            if (Math.abs(solid.y() + solid.height() - body.y()) > 0.001f) continue;
            if (solid.x() > supportedUntil) break; // Trou sous une partie du corps.
            if (solid.x() + solid.width() > supportedUntil) supportedUntil = solid.x() + solid.width();
            if (supportedUntil >= body.x() + body.width()) return true;
        }
        return false;
    }
}
