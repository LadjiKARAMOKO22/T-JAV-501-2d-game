package com.thronerush.view.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/** Cadre des menus : ombre portée, liseré coloré, puis fond sombre. Même style pour l'aperçu des maps et des classes. */
public final class UiFrame {
    /** Ombre portée, décalée vers le bas. */
    private static final Color SHADOW = new Color(0f, 0f, 0f, 0.55f);
    /** Fond sombre de la zone de contenu. */
    private static final Color BACKGROUND = new Color(0.03f, 0.02f, 0.04f, 1f);

    /** Classe utilitaire : aucune instance. */
    private UiFrame() {
    }

    /**
     * Dessine un cadre autour de la zone (x, y, width, height), qui reste libre pour le contenu.
     * Le ShapeRenderer doit être ouvert en mode Filled, avec le blending actif pour l'ombre.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param x bord gauche de la zone de contenu
     * @param y bord bas de la zone de contenu
     * @param width largeur de la zone de contenu
     * @param height hauteur de la zone de contenu
     * @param accent couleur du liseré
     */
    public static void draw(ShapeRenderer shapes, float x, float y, float width, float height, Color accent) {
        shapes.setColor(SHADOW);
        shapes.rect(x - 2f, y - 8f, width + 10f, height + 6f);
        shapes.setColor(accent);
        shapes.rect(x - 3f, y - 3f, width + 6f, height + 6f);
        shapes.setColor(BACKGROUND);
        shapes.rect(x - 1f, y - 1f, width + 2f, height + 2f);
    }
}
