package com.thronerush.view.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;

/** Fond animé des menus : les calques bg_0 à bg_5 défilent en parallaxe. */
public class MenuBackground implements Disposable {
    /** Nombre de calques, de bg_0 (le ciel, immobile) à bg_5 (le plus proche). */
    private static final int LAYER_COUNT = 6;
    /** Vitesse de défilement du calque le plus proche, en unités par seconde. */
    private static final float FRONT_SPEED = 18f;

    /** Textures des calques, du plus lointain au plus proche. */
    private final Texture[] layers = new Texture[LAYER_COUNT];

    /** Charge les six calques, filtrés sans lissage pour garder des pixels nets. */
    public MenuBackground() {
        for (int i = 0; i < LAYER_COUNT; i++) {
            layers[i] = new Texture("backgrounds/bg_" + i + ".png");
            layers[i].setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }
    }

    /**
     * Remplit la zone (0, 0, width, height) en répétant chaque calque horizontalement.
     * À appeler entre {@code batch.begin()} et {@code batch.end()}.
     *
     * @param batch pinceau de sprites, déjà ouvert
     * @param time secondes écoulées depuis l'ouverture du menu, pour le défilement
     * @param width largeur de la zone à remplir
     * @param height hauteur de la zone à remplir
     */
    public void draw(SpriteBatch batch, float time, float width, float height) {
        for (int i = 0; i < LAYER_COUNT; i++) {
            Texture layer = layers[i];
            // On garde les proportions : le calque prend toute la hauteur.
            float layerWidth = layer.getWidth() * height / layer.getHeight();
            float speed = FRONT_SPEED * i / (LAYER_COUNT - 1);   // bg_0 (le ciel) reste immobile
            float offset = (time * speed) % layerWidth;
            for (float x = -offset; x < width; x += layerWidth) {
                batch.draw(layer, x, 0f, layerWidth, height);
            }
        }
    }

    @Override
    public void dispose() {
        for (Texture layer : layers) {
            layer.dispose();
        }
    }
}
