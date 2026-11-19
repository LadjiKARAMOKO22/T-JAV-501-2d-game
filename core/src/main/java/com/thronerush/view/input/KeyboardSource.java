package com.thronerush.view.input;

import com.badlogic.gdx.Gdx;
import com.thronerush.model.PlayerId;

/** Lit le clavier selon les touches choisies par le joueur. */
public final class KeyboardSource implements ActionSource {
    private final KeyBindings bindings;
    private final PlayerId player;

    /**
     * @param bindings table partagée : une touche changée dans le menu s'applique sans recréer la source
     * @param player   joueur dont on lit les touches
     */
    public KeyboardSource(KeyBindings bindings, PlayerId player) {
        this.bindings = bindings;
        this.player = player;
    }

    @Override
    public boolean isHeld(Action action) {
        return Gdx.input.isKeyPressed(bindings.keyOf(player, action));
    }

    @Override
    public boolean isPressed(Action action) {
        return Gdx.input.isKeyJustPressed(bindings.keyOf(player, action));
    }
}
