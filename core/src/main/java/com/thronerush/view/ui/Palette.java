package com.thronerush.view.ui;

import com.badlogic.gdx.graphics.Color;
import com.thronerush.model.PlayerId;

/** Couleurs de l'interface. Ces instances sont partagées : ne jamais les modifier. */
public final class Palette {
    /** Couleur du joueur 1 (or). */
    public static final Color PLAYER_1 = Color.valueOf("f2b33d");
    /** Couleur du joueur 2 (bleu ciel). */
    public static final Color PLAYER_2 = Color.valueOf("4fb4e8");

    /** Texte courant (crème). */
    public static final Color TEXT = Color.valueOf("f4e9d8");
    /** Texte secondaire : indications, entrées inactives. */
    public static final Color TEXT_DIM = Color.valueOf("a8968a");
    /** Entrée de menu sélectionnée. */
    public static final Color HIGHLIGHT = Color.valueOf("ffd76a");
    /** Titres d'écran. */
    public static final Color TITLE = Color.valueOf("f2b33d");
    /** Point fort d'une classe, map facile. */
    public static final Color POSITIVE = Color.valueOf("7bd88f");
    /** Point faible d'une classe, map difficile. */
    public static final Color NEGATIVE = Color.valueOf("e8604c");

    /** Voile sombre posé sur le jeu en pause et sur le fond des menus. */
    public static final Color OVERLAY = new Color(0.05f, 0.02f, 0.03f, 0.65f);
    /** Case d'écran non occupée dans l'indicateur du HUD. */
    public static final Color SCREEN_EMPTY = new Color(0.1f, 0.07f, 0.08f, 0.8f);
    /** Bordure des cases de l'indicateur d'écrans du HUD. */
    public static final Color SCREEN_BORDER = Color.valueOf("f4e9d8");

    /** Classe de constantes : aucune instance. */
    private Palette() {
    }

    /**
     * Couleur d'un joueur, pour son nom, sa priorité et ses effets.
     *
     * @param player joueur concerné
     * @return {@link #PLAYER_1} ou {@link #PLAYER_2}
     */
    public static Color of(PlayerId player) {
        return player.select(PLAYER_1, PLAYER_2);
    }
}
