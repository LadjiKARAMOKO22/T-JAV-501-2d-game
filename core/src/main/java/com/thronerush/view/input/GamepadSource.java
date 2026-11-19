package com.thronerush.view.input;

import com.thronerush.model.PlayerId;

/** Lit la manette attribuée à un joueur, selon la disposition fixe de {@link Action#padInput()}. */
public final class GamepadSource implements ActionSource {
    private final Gamepads gamepads;
    private final PlayerId player;

    /**
     * @param gamepads manettes partagées, mises à jour par le jeu à chaque image
     * @param player   joueur dont on lit la manette
     */
    public GamepadSource(Gamepads gamepads, PlayerId player) {
        this.gamepads = gamepads;
        this.player = player;
    }

    @Override
    public boolean isHeld(Action action) {
        return gamepads.of(player).isHeld(action.padInput());
    }

    @Override
    public boolean isPressed(Action action) {
        return gamepads.of(player).isPressed(action.padInput());
    }
}
