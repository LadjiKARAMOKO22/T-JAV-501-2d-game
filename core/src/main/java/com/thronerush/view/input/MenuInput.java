package com.thronerush.view.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;

/**
 * Commandes de navigation communes à tous les menus, au clavier et à n'importe quelle manette.
 * Chaque méthode répond « vient d'être pressé » : maintenir une direction ne fait pas défiler le menu.
 */
public final class MenuInput {
    private final Gamepads gamepads;

    public MenuInput(Gamepads gamepads) {
        this.gamepads = gamepads;
    }

    public boolean up() {
        return key(Keys.UP) || key(Keys.W) || pad(PadInput.UP);
    }

    public boolean down() {
        return key(Keys.DOWN) || key(Keys.S) || pad(PadInput.DOWN);
    }

    public boolean left() {
        return key(Keys.LEFT) || key(Keys.A) || pad(PadInput.LEFT);
    }

    public boolean right() {
        return key(Keys.RIGHT) || key(Keys.D) || pad(PadInput.RIGHT);
    }

    /** Entrée, Espace, ou A sur la manette. */
    public boolean confirm() {
        return key(Keys.ENTER) || key(Keys.NUMPAD_ENTER) || key(Keys.SPACE) || pad(PadInput.A);
    }

    /** Échap, ou B sur la manette. */
    public boolean back() {
        return key(Keys.ESCAPE) || pad(PadInput.B);
    }

    /** Ouvre ou ferme la pause en partie : Échap, ou Start sur la manette. */
    public boolean pause() {
        return key(Keys.ESCAPE) || pad(PadInput.START);
    }

    private static boolean key(int key) {
        return Gdx.input.isKeyJustPressed(key);
    }

    private boolean pad(PadInput input) {
        return gamepads.any().isPressed(input);
    }
}
