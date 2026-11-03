package com.thronerush.view.input;

import com.badlogic.gdx.Gdx;
import com.thronerush.config.GameConfig;
import com.thronerush.model.Knight;

/** Lit le clavier à chaque image et pilote un chevalier. */
public class KeyController {
    private final Knight knight;
    private final int leftKey;
    private final int rightKey;

    /**
     * @param knight   chevalier à piloter
     * @param leftKey  touche pour aller à gauche (constante de {@link com.badlogic.gdx.Input.Keys})
     * @param rightKey touche pour aller à droite
     */
    public KeyController(Knight knight, int leftKey, int rightKey) {
        this.knight = knight;
        this.leftKey = leftKey;
        this.rightKey = rightKey;
    }

    /** À appeler à chaque image, avant {@link Knight#update(float)}. */
    public void update() {
        int direction = 0;
        if (Gdx.input.isKeyPressed(leftKey)) direction -= 1;
        if (Gdx.input.isKeyPressed(rightKey)) direction += 1;
        knight.setVelocityX(direction * GameConfig.RUN_SPEED);
    }
}
