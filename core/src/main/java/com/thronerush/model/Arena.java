package com.thronerush.model;

import java.util.List;

/**
 * Décor physique d'une partie : ce qui bloque les chevaliers et ce qui les tue. Java pur, sans LibGDX.
 * Ne sait pas d'où viennent les rectangles (Tiled ou test) : c'est le rôle d'ArenaLoader.
 */
public class Arena {
    /** Demi-largeur et profondeur du sol plat de {@link #flatGround}, assez grandes pour tout delta de test. */
    private static final float FLAT_GROUND_EXTENT = 100_000f;

    private final List<Box> solids;
    private final List<Box> platforms;
    private final List<Box> deathZones;

    /** Arène sans zone mortelle. */
    public Arena(List<Box> solids, List<Box> platforms) {
        this(solids, platforms, List.of());
    }

    /**
     * @param solids rectangles qui bloquent de tous les côtés (sol, murs, plafonds, marches)
     * @param platforms rectangles traversables par le dessous, sur lesquels on peut seulement se poser
     * @param deathZones rectangles qui tuent le chevalier qui y entre (fond des trous)
     */
    public Arena(List<Box> solids, List<Box> platforms, List<Box> deathZones) {
        if (solids == null || platforms == null || deathZones == null) {
            throw new IllegalArgumentException("les listes de solides, plateformes et zones mortelles sont obligatoires");
        }
        // Copies non modifiables : le décor ne change pas pendant un match.
        this.solids = List.copyOf(solids);
        this.platforms = List.copyOf(platforms);
        this.deathZones = List.copyOf(deathZones);
    }

    /**
     * Sol plat et infini dont le dessus est à {@code groundY}, sans mur ni plateforme.
     * Reproduit l'ancienne physique à sol fixe, pour les tests et les constructeurs historiques.
     */
    public static Arena flatGround(float groundY) {
        Box ground = new Box(-FLAT_GROUND_EXTENT, groundY - FLAT_GROUND_EXTENT,
                2f * FLAT_GROUND_EXTENT, FLAT_GROUND_EXTENT);
        return new Arena(List.of(ground), List.of());
    }

    /**
     * @param body corps physique d'un chevalier
     * @return true s'il touche une zone mortelle, ou s'il est passé entièrement sous le bas de la map
     *         (filet de sécurité si une chute traverse la zone en une image)
     */
    public boolean isDeadly(Box body) {
        if (body.top() < 0f) return true;
        for (Box zone : deathZones) {
            if (zone.overlaps(body)) return true;
        }
        return false;
    }

    public List<Box> getSolids() {
        return solids;
    }

    public List<Box> getPlatforms() {
        return platforms;
    }

    public List<Box> getDeathZones() {
        return deathZones;
    }
}
