package com.thronerush.rules;

import com.thronerush.config.GameConfig;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;

/**
 * Où réapparaît le joueur sans priorité, après une chute ou quand le prioritaire change d'écran.
 * Ne décide pas quand : c'est le rôle de {@link DeathRules} et de {@link Referee}. Java pur, sans LibGDX.
 *
 * <p>Il réapparaît toujours au bord de l'écran courant situé du côté du trône du prioritaire,
 * tourné vers lui. Le prioritaire doit donc le battre à nouveau pour passer, au lieu de
 * simplement courir jusqu'au bout de l'arène.
 */
final class RespawnPolicy {
    /** Hauteur des pieds à la réapparition, celle des points de spawn de la map. */
    private final float groundY;

    /**
     * Fixe la hauteur de réapparition.
     *
     * @param groundY hauteur des pieds à la réapparition (celle des points de spawn de la map)
     */
    RespawnPolicy(float groundY) {
        this.groundY = groundY;
    }

    /** {@return hauteur des pieds à la réapparition} */
    float getGroundY() {
        return groundY;
    }

    /**
     * Abscisse de réapparition : bord de l'écran du côté où avance le prioritaire.
     * Comme dans {@link SafeSpawnFinder}, la marge {@link GameConfig#RESPAWN_EDGE_MARGIN} sépare le bord
     * du corps (et non son centre) du bord de l'écran : sur le dernier écran, il reste devant le trône.
     *
     * @param screenIndex écran courant du match
     * @param priority joueur qui a la priorité
     * @param returning personnage replacé : la largeur de son corps debout dépend de ses stats
     * @return axe horizontal de réapparition, dans la map
     */
    static float respawnX(int screenIndex, PlayerId priority, Fighter returning) {
        float halfWidth = GameConfig.SCREEN_WIDTH / 2f - GameConfig.RESPAWN_EDGE_MARGIN
                - returning.getStats().standingBox().width() / 2f;
        return Match.screenCenterX(screenIndex) + priority.getGoalDirection() * halfWidth;
    }

    /**
     * Le réapparu regarde le prioritaire, donc à l'opposé du sens où celui-ci avance.
     *
     * @param priority joueur qui a la priorité
     * @return {@code true} si le réapparu doit regarder vers la droite
     */
    static boolean respawnFacingRight(PlayerId priority) {
        return priority.getGoalDirection() < 0;
    }

    /**
     * Replace l'adversaire du prioritaire devant lui, sur l'écran donné.
     *
     * @param opponent combattant du joueur qui n'a pas la priorité
     * @param priority joueur qui a la priorité
     * @param screenIndex écran courant du match
     */
    void respawnAhead(Fighter opponent, PlayerId priority, int screenIndex) {
        if (opponent == null || priority == null) {
            throw new IllegalArgumentException("combattant ou priorité null");
        }
        opponent.respawn(respawnX(screenIndex, priority, opponent), groundY, respawnFacingRight(priority));
    }
}
