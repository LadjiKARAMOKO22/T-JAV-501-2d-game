package com.thronerush.view;

import com.badlogic.gdx.Game;
import com.thronerush.view.screen.GameScreen;

/** {@link com.badlogic.gdx.ApplicationListener} implementation shared by all platforms. */
public class ThroneRushGame extends Game {
    @Override
    public void create() {
        setScreen(new GameScreen());
    }
}