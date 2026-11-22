package com.thronerush.model;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Décor d'une partie : ce qui bloque les combattants, ce qui les tue et où se trouve le trône de chacun.
 * Java pur, sans LibGDX. Ne sait pas d'où viennent les rectangles (Tiled ou test) : c'est le rôle d'ArenaLoader.
 * L'arène ne décide de rien : la règle de victoire qui utilise les zones « victoire » est dans {@code rules}.
 */
public class Arena {
    /** Demi-largeur et profondeur du sol plat de {@link #flatGround}, assez grandes pour tout delta de test. */
    private static final float FLAT_GROUND_EXTENT = 100_000f;

    /** Rectangles qui bloquent de tous les côtés (sol, murs, plafonds, marches). */
    private final List<Box> solids;
    /** Rectangles traversables par le dessous, sur lesquels on peut seulement se poser. */
    private final List<Box> platforms;
    /** Rectangles qui tuent le combattant qui y entre (fond des trous). */
    private final List<Box> deathZones;
    /** Zone « victoire » de chaque joueur : il gagne la manche en y entrant avec la priorité. */
    private final Map<PlayerId, Box> goals;

    /**
     * Arène sans zone mortelle ni trône.
     *
     * @param solids rectangles qui bloquent de tous les côtés (sol, murs, plafonds, marches)
     * @param platforms rectangles traversables par le dessous, sur lesquels on peut seulement se poser
     * @throws IllegalArgumentException si une liste vaut {@code null}
     */
    public Arena(List<Box> solids, List<Box> platforms) {
        this(solids, platforms, List.of());
    }

    /**
     * Arène sans trône : aucun joueur ne peut y gagner en atteignant une zone « victoire ».
     *
     * @param solids rectangles qui bloquent de tous les côtés (sol, murs, plafonds, marches)
     * @param platforms rectangles traversables par le dessous, sur lesquels on peut seulement se poser
     * @param deathZones rectangles qui tuent le combattant qui y entre (fond des trous)
     * @throws IllegalArgumentException si une liste vaut {@code null}
     */
    public Arena(List<Box> solids, List<Box> platforms, List<Box> deathZones) {
        this(solids, platforms, deathZones, Map.of());
    }

    /**
     * Arène complète. Les listes et la carte sont copiées : les modifier ensuite ne change pas le décor.
     *
     * @param solids rectangles qui bloquent de tous les côtés (sol, murs, plafonds, marches)
     * @param platforms rectangles traversables par le dessous, sur lesquels on peut seulement se poser
     * @param deathZones rectangles qui tuent le combattant qui y entre (fond des trous)
     * @param goals zone « victoire » de chaque joueur ; un joueur absent ne peut pas gagner sur cette arène
     * @throws IllegalArgumentException si une liste ou {@code goals} vaut {@code null}
     */
    public Arena(List<Box> solids, List<Box> platforms, List<Box> deathZones, Map<PlayerId, Box> goals) {
        if (solids == null || platforms == null || deathZones == null || goals == null) {
            throw new IllegalArgumentException("les solides, plateformes, zones mortelles et trônes sont obligatoires");
        }
        // Copies non modifiables : le décor ne change pas pendant un match.
        this.solids = List.copyOf(solids);
        this.platforms = List.copyOf(platforms);
        this.deathZones = List.copyOf(deathZones);
        Map<PlayerId, Box> copy = new EnumMap<>(PlayerId.class);
        copy.putAll(goals);
        this.goals = Collections.unmodifiableMap(copy);
    }

    /**
     * Sol plat et infini dont le dessus est à {@code groundY}, sans mur ni plateforme.
     * Reproduit l'ancienne physique à sol fixe, pour les tests et les constructeurs historiques.
     *
     * @param groundY hauteur du dessus du sol, en coordonnées monde
     * @return arène réduite à ce sol
     */
    public static Arena flatGround(float groundY) {
        Box ground = new Box(-FLAT_GROUND_EXTENT, groundY - FLAT_GROUND_EXTENT,
                2f * FLAT_GROUND_EXTENT, FLAT_GROUND_EXTENT);
        return new Arena(List.of(ground), List.of());
    }

    /**
     * Indique si un corps doit mourir à cause du décor.
     *
     * @param body corps physique d'un combattant
     * @return {@code true} s'il touche une zone mortelle, ou s'il est passé entièrement sous le bas de la map
     *         (filet de sécurité si une chute traverse la zone en une image)
     */
    public boolean isDeadly(Box body) {
        if (body.top() < 0f) return true;
        for (Box zone : deathZones) {
            if (zone.overlaps(body)) return true;
        }
        return false;
    }

    /** {@return rectangles qui bloquent de tous les côtés, en lecture seule} */
    public List<Box> getSolids() {
        return solids;
    }

    /** {@return plateformes traversables par le dessous, en lecture seule} */
    public List<Box> getPlatforms() {
        return platforms;
    }

    /** {@return zones mortelles (fond des trous), en lecture seule} */
    public List<Box> getDeathZones() {
        return deathZones;
    }

    /** {@return zone « victoire » de chaque joueur, en lecture seule, dans l'ordre J1 puis J2} */
    public Map<PlayerId, Box> getGoals() {
        return goals;
    }
}
