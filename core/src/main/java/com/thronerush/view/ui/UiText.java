package com.thronerush.view.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;

/** Petites aides pour écrire du texte aligné. À appeler entre {@code batch.begin()} et {@code batch.end()}. */
public final class UiText {
    /** Réutilisé à chaque appel pour éviter les allocations (rendu sur un seul thread). */
    private static final GlyphLayout LAYOUT = new GlyphLayout();

    /** Classe utilitaire : aucune instance. */
    private UiText() {
    }

    /**
     * Écrit un texte centré horizontalement.
     *
     * @param batch pinceau de sprites, déjà ouvert
     * @param font police à utiliser
     * @param text texte à écrire
     * @param color couleur du texte
     * @param centerX abscisse du centre du texte
     * @param y haut du texte
     * @return la largeur du texte écrit
     */
    public static float drawCentered(SpriteBatch batch, BitmapFont font, String text, Color color,
                                     float centerX, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(centerX - LAYOUT.width / 2f), Math.round(y));
        return LAYOUT.width;
    }

    /**
     * Écrit un texte dont le bord gauche est en {@code x}.
     *
     * @param batch pinceau de sprites, déjà ouvert
     * @param font police à utiliser
     * @param text texte à écrire
     * @param color couleur du texte
     * @param x bord gauche du texte
     * @param y haut du texte
     */
    public static void drawLeft(SpriteBatch batch, BitmapFont font, String text, Color color, float x, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(x), Math.round(y));
    }

    /**
     * Écrit un texte dont le bord droit est en {@code x}.
     *
     * @param batch pinceau de sprites, déjà ouvert
     * @param font police à utiliser
     * @param text texte à écrire
     * @param color couleur du texte
     * @param x bord droit du texte
     * @param y haut du texte
     */
    public static void drawRight(SpriteBatch batch, BitmapFont font, String text, Color color, float x, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(x - LAYOUT.width), Math.round(y));
    }

    /**
     * Mesure un texte sans l'écrire.
     *
     * @param font police à utiliser
     * @param text texte à mesurer
     * @param out tableau d'au moins deux cases, réutilisé pour éviter une allocation
     * @return {@code out}, avec la largeur dans {@code out[0]} et la hauteur dans {@code out[1]}
     */
    public static float[] measure(BitmapFont font, String text, float[] out) {
        LAYOUT.setText(font, text);
        out[0] = LAYOUT.width;
        out[1] = LAYOUT.height;
        return out;
    }
}
