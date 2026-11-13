package com.thronerush.model;

import java.util.List;
import java.util.Map;

/**
 * Lancier : il frappe de plus loin que le chevalier, mais plus lentement. Java pur, sans LibGDX.
 * Comme {@link Knight}, il n'est défini que par ses caractéristiques : toute la physique et le cycle
 * de vie viennent d'{@link AbstractFighter}.
 */
public class Spearman extends AbstractFighter {
    /**
     * Caractéristiques du lancier (cellules 120x80, même découpage que le chevalier).
     *
     * <ul>
     *   <li>Corps : identique au chevalier (20x36 debout, 20x22 baissé) ; la hampe de la lance tenue
     *       à la verticale n'est pas vulnérable.</li>
     *   <li>Tempo : 1/8 s par image au lieu de 1/12 s, soit des coups 50 % plus longs
     *       (HIGH 0,75 s au lieu de 0,50 s, MID et LOW 0,50 s au lieu de 0,33 s).</li>
     *   <li>Recharge : 0,45 s après chaque coup avant d'en relancer un ; le chevalier n'en a pas.</li>
     *   <li>Lames : mêmes bandes verticales que le chevalier, pour que HIGH, MID et LOW frappent à la même hauteur.
     *       Chaque coup porte environ 10 px plus loin que celui du chevalier (HIGH 53 px, MID 55 px, LOW 48 px,
     *       contre 43, 44 et 39 px). Ce sont des valeurs de jeu, pas des mesures : pour HIGH et MID, la lance
     *       dessinée ne dépasse pas l'épée (43 et 45 px), la lame va donc au-delà du dessin ; pour LOW,
     *       la pointe dessinée atteint 58 px, la lame s'arrête donc avant.</li>
     * </ul>
     */
    public static final FighterStats STATS = new FighterStats(120f, 360f, 200f, 0.6f, 1f / 8f, 0.45f,
            new Box(-10f, 0f, 20f, 36f), new Box(-10f, 0f, 20f, 22f),
            Map.of(
                    AttackHeight.HIGH, List.of(new Box(0f, 2f, 53f, 38f), new Box(0f, 5f, 37f, 11f)),
                    AttackHeight.MID, List.of(new Box(0f, 0f, 55f, 42f), new Box(1f, 0f, 55f, 35f)),
                    AttackHeight.LOW, List.of(new Box(0f, 2f, 48f, 22f), new Box(0f, 5f, 49f, 5f))));

    /**
     * @param x axe horizontal du personnage, lu depuis son point d'apparition
     * @param y bas de la cellule du sprite, dans le repère du jeu
     * @param facingRight true pour regarder à droite, false pour apparaître face à J1
     * @param arena décor de la partie
     */
    public Spearman(float x, float y, boolean facingRight, Arena arena) {
        super(x, y, facingRight, arena, STATS);
    }
}
