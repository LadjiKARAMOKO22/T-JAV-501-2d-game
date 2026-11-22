package com.thronerush.view.render;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Disposable;
import com.thronerush.model.Fighter;

/**
 * Dessine un combattant à partir de son état, en lecture seule. Une implémentation par personnage :
 * l'écran associe chaque combattant à son renderer à la création, donc aucun instanceof au dessin.
 * Chaque instance possède ses textures et son horloge d'animation, et doit être libérée.
 */
public interface FighterRenderer extends Disposable {
    /**
     * Dessine le combattant pour cette image et fait avancer son animation.
     *
     * @param batch batch déjà ouvert, projeté dans le repère du monde
     * @param delta temps d'animation de cette image, 0 en pause
     * @param fighter combattant à dessiner, pieds posés sur sa position
     */
    void draw(SpriteBatch batch, float delta, Fighter fighter);
}
