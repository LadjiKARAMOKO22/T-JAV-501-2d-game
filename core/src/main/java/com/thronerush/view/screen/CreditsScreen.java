package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/** Crédits des ressources utilisées par le jeu. */
public class CreditsScreen extends MenuScreen {
    /** {rôle, auteur} */
    private static final String[][] CREDITS = {
        {"CHEVALIER", "AAMATNIEKS"},
        {"CHATEAU", "SZADI ART"},
        {"CARTE", "TILED"},
        {"POLICE", "PRESS START 2P - CODEMAN38 (OFL)"},
        {"MOTEUR", "LIBGDX"},
    };
    private static final float LINE_HEIGHT = 34f;

    public CreditsScreen(ThroneRushGame game) {
        super(game, "CREDITS");
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 52f, 32f)
                .add("RETOUR", game::showMainMenu);
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        float y = HEIGHT - 96f;
        for (String[] credit : CREDITS) {
            UiText.drawCentered(batch, fonts.small(), credit[0], Palette.TEXT_DIM, CENTER_X, y);
            UiText.drawCentered(batch, fonts.small(), credit[1], Palette.TEXT, CENTER_X, y - 12f);
            y -= LINE_HEIGHT;
        }
    }
}
