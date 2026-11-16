package com.thronerush.model;

import java.util.List;
import java.util.Map;

/**
 * Chevalier : un combattant défini uniquement par ses caractéristiques. Java pur, sans LibGDX.
 * Toute la physique et le cycle de vie viennent d'{@link AbstractFighter}.
 */
public class Knight extends AbstractFighter {
    /**
     * Caractéristiques du chevalier. Les dimensions du corps suivent les valeurs initiales (20x36 et 20x22).
     * Les rectangles de lame approximent le balayage visible dans colour1, limités à l'avant de l'axe x
     * du sprite : ce sont des AABB englobantes, une par image active, Y montant depuis le bas de la cellule 120x80.
     * HIGH : images 2 et 3, arc large puis lame basse. MID : images 1 et 2, le bout atteint x+44 puis x+45.
     * LOW : images 1 et 2, la deuxième ramène l'essentiel du balayage derrière l'axe.
     */
    public static final FighterStats STATS = new FighterStats(120f, 360f, 200f, 0.6f, 1f / 12f, 0f,
            new Box(-10f, 0f, 20f, 36f), new Box(-10f, 0f, 20f, 22f),
            Map.of(
                    AttackHeight.HIGH, List.of(new Box(0f, 2f, 43f, 38f), new Box(0f, 5f, 27f, 11f)),
                    AttackHeight.MID, List.of(new Box(0f, 0f, 44f, 42f), new Box(1f, 0f, 44f, 35f)),
                    AttackHeight.LOW, List.of(new Box(0f, 2f, 39f, 22f), new Box(0f, 5f, 12f, 5f))));

    /** Chevalier sur un sol plat infini à la hauteur {@code groundY}, tourné vers la droite. */
    public Knight(float x, float y, float groundY) {
        this(x, y, groundY, true);
    }

    /** Chevalier sur un sol plat infini à la hauteur {@code groundY} (voir {@link Arena#flatGround}). */
    public Knight(float x, float y, float groundY, boolean facingRight) {
        this(x, y, facingRight, Arena.flatGround(groundY));
    }

    /**
     * @param x axe horizontal du personnage, lu depuis son point d'apparition
     * @param y bas de la cellule du sprite, dans le repère du jeu
     * @param facingRight true pour regarder à droite, false pour apparaître face à J1
     * @param arena décor de la partie
     */
    public Knight(float x, float y, boolean facingRight, Arena arena) {
        super(x, y, facingRight, arena, STATS);
    }
}
