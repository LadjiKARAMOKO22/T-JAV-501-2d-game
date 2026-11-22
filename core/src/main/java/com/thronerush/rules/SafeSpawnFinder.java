package com.thronerush.rules;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import com.thronerush.config.GameConfig;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;

/**
 * Cherche dans l'écran courant une place sûre où faire réapparaître un combattant tué :
 * corps entièrement posé sur le sol ou une marche, hors obstacle, hors zone mortelle et hors de l'adversaire.
 * Ne déplace personne : il propose une position, {@link DeathRules} décide de l'appliquer. Java pur, sans LibGDX.
 */
final class SafeSpawnFinder {
    /** Tolérance pour comparer le dessus d'un solide à la hauteur des pieds. */
    private static final float SUPPORT_TOLERANCE = 0.001f;

    /** Triés par x pour vérifier la continuité du support sous toute la largeur du corps. */
    private final List<Box> solids;
    /** Zones de mort : une place sûre ne doit pas en toucher. */
    private final List<Box> hazards;

    /**
     * Prépare la recherche de places sûres sur le terrain d'une manche.
     *
     * @param solids obstacles et surfaces Tiled en coordonnées monde
     * @param hazards zones de mort Tiled en coordonnées monde
     */
    SafeSpawnFinder(List<Box> solids, List<Box> hazards) {
        this.solids = solids.stream().sorted(Comparator.comparingDouble(Box::x)).toList();
        this.hazards = List.copyOf(hazards);
    }

    /**
     * Point de réapparition : centre horizontal et hauteur des pieds.
     *
     * @param x axe horizontal du combattant, en coordonnées monde
     * @param y hauteur des pieds, en coordonnées monde
     */
    record Spawn(float x, float y) { }

    /**
     * Vise le bord de l'écran situé du côté où avance le prioritaire, comme le replacement au
     * changement d'écran ({@link RespawnPolicy#respawnX}) : le prioritaire doit à nouveau le battre.
     * Si un trou ou un obstacle occupe ce bord, prend la position sûre la plus proche devant le vivant,
     * sinon la plus proche derrière.
     * La marge de {@link GameConfig#RESPAWN_EDGE_MARGIN} pixels concerne le corps entier, pas seulement son centre.
     *
     * @param returning personnage mort dont on réutilise la géométrie debout
     * @param leader adversaire vivant
     * @param direction sens d'objectif du prioritaire (+1 ou -1)
     * @param screenLeft bord gauche de l'écran courant, dans le repère de la carte
     * @return position sûre, ou vide si aucune place n'est praticable dans cet écran
     */
    Optional<Spawn> find(Fighter returning, Fighter leader, int direction, float screenLeft) {
        Box old = returning.getHurtbox();
        float offset = old.x() - returning.getX();
        float minimum = screenLeft + GameConfig.RESPAWN_EDGE_MARGIN - offset;
        float maximum = screenLeft + GameConfig.SCREEN_WIDTH - GameConfig.RESPAWN_EDGE_MARGIN
                - offset - old.width();
        // Bord de l'écran côté trône du prioritaire, corps à RESPAWN_EDGE_MARGIN du bord.
        float desired = direction > 0 ? maximum : minimum;
        // Tester le point exact évite d'arrondir systématiquement les positions fractionnaires.
        if ((desired - leader.getX()) * direction > 0f) {
            Float floor = floorAt(desired + offset, old, leader);
            if (floor != null) return Optional.of(new Spawn(desired, floor));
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
            if (best != null) return Optional.of(best);
        }
        return Optional.empty();
    }

    /**
     * Cherche à cette abscisse la surface la plus basse où le corps tient : sol, marche d'escalier…
     * On essaie le dessus de chaque solide situé sous le corps, du plus bas au plus haut. Au pied
     * d'un escalier, le corps posé sur le sol chevaucherait les marches : on monte jusqu'à la
     * première surface libre. Sous un bloc suspendu, le sol libre est trouvé avant le dessus du bloc.
     *
     * @param left bord gauche du corps proposé
     * @param shape corps debout du réapparu (largeur et hauteur)
     * @param leader adversaire vivant à ne pas superposer
     * @return hauteur des pieds, ou {@code null} si aucune surface sûre n'existe à cette abscisse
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

    /**
     * Vérifie obstacles, zones mortelles, chevauchement avec l'adversaire et support continu.
     * Le support doit couvrir toute la largeur du corps à la hauteur de ses pieds (sol ou marche).
     *
     * @param body corps debout proposé à la réapparition
     * @param leader adversaire vivant à ne pas superposer
     * @return {@code true} seulement si toute la largeur repose sur des surfaces Tiled compatibles
     */
    private boolean isSafe(Box body, Fighter leader) {
        if (body.overlaps(leader.getHurtbox())) return false;
        for (Box hazard : hazards) if (body.overlaps(hazard)) return false;
        for (Box solid : solids) if (body.overlaps(solid)) return false;
        float supportedUntil = body.x();
        for (Box solid : solids) {
            if (Math.abs(solid.y() + solid.height() - body.y()) > SUPPORT_TOLERANCE) continue;
            if (solid.x() > supportedUntil) break; // Trou sous une partie du corps.
            if (solid.x() + solid.width() > supportedUntil) supportedUntil = solid.x() + solid.width();
            if (supportedUntil >= body.x() + body.width()) return true;
        }
        return false;
    }
}
