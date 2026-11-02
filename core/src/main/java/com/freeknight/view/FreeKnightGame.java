package com.freeknight.view;

import com.badlogic.gdx.Game;
import com.freeknight.view.screen.GameScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class FreeKnightGame extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }
}