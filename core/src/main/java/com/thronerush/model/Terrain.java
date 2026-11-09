package com.thronerush.model;

import java.util.List;

/**
 * Géométrie de l'arène vue par la physique : blocs solides (sol, fond des fosses, marches, plateformes, murs).
 * Les fosses ne tuent pas : leur fond est un bloc solide comme un autre.
 * Coordonnées de jeu, origine en bas à gauche. Java pur, sans LibGDX.
 */
public final class Terrain {
    private final List<Box> solids;

    /** @param solids rectangles infranchissables (calque « collisions » de la map) */
    public Terrain(List<Box> solids) {
        if (solids == null) {
            throw new IllegalArgumentException("liste de solides obligatoire");
        }
        this.solids = List.copyOf(solids);
    }

    /** @return le premier bloc solide qui chevauche la boîte, ou null si elle est libre */
    public Box findSolid(Box body) {
        for (Box solid : solids) {
            if (solid.overlaps(body)) {
                return solid;
            }
        }
        return null;
    }

    public List<Box> getSolids() {
        return solids;
    }
}
