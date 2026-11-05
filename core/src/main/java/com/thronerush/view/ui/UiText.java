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

    private UiText() {
    }

    /**
     * Écrit un texte centré horizontalement.
     *
     * @param y haut du texte
     * @return la largeur du texte écrit
     */
    public static float drawCentered(SpriteBatch batch, BitmapFont font, String text, Color color,
                                     float centerX, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(centerX - LAYOUT.width / 2f), Math.round(y));
        return LAYOUT.width;
    }

    /** Écrit un texte dont le bord gauche est en {@code x}. */
    public static void drawLeft(SpriteBatch batch, BitmapFont font, String text, Color color, float x, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(x), Math.round(y));
    }

    /** Écrit un texte dont le bord droit est en {@code x}. */
    public static void drawRight(SpriteBatch batch, BitmapFont font, String text, Color color, float x, float y) {
        LAYOUT.setText(font, text, color, 0f, Align.left, false);
        font.draw(batch, LAYOUT, Math.round(x - LAYOUT.width), Math.round(y));
    }

    /** @return largeur et hauteur d'un texte, dans {@code out[0]} et {@code out[1]} */
    public static float[] measure(BitmapFont font, String text, float[] out) {
        LAYOUT.setText(font, text);
        out[0] = LAYOUT.width;
        out[1] = LAYOUT.height;
        return out;
    }
}
