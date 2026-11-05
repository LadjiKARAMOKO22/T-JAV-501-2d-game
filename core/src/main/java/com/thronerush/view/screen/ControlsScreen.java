package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.model.PlayerId;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Rappel des touches. Les touches affichées sont celles d'un clavier AZERTY ;
 * à garder synchronisé avec les {@code KeyController} créés dans {@link GameScreen}.
 */
public class ControlsScreen extends MenuScreen {
    private static final String[][] PLAYER_1 = {
        {"Q / D", "COURIR"},
        {"S", "S'ACCROUPIR"},
        {"J", "ROULADE"},
    };
    private static final String[][] GENERAL = {
        {"ECHAP", "PAUSE"},
        {"FLECHES / Z S", "NAVIGUER"},
        {"ENTREE / CLIC", "VALIDER"},
    };
    private static final float KEY_COLUMN_RIGHT = CENTER_X - 12f;
    private static final float ACTION_COLUMN_LEFT = CENTER_X + 12f;
    private static final float LINE_HEIGHT = 16f;

    public ControlsScreen(ThroneRushGame game) {
        super(game, "CONTROLES");
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 52f, 32f)
                .add("RETOUR", game::showMainMenu);
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        float y = HEIGHT - 92f;
        y = drawSection(batch, "JOUEUR 1", Palette.of(PlayerId.P1), PLAYER_1, y);
        drawSection(batch, "PARTIE ET MENUS", Palette.TEXT, GENERAL, y - 16f);
    }

    /** @return la hauteur où commencer la section suivante */
    private float drawSection(SpriteBatch batch, String heading, Color color,
                              String[][] rows, float y) {
        UiText.drawCentered(batch, fonts.small(), heading, color, CENTER_X, y);
        y -= LINE_HEIGHT + 6f;
        for (String[] row : rows) {
            UiText.drawRight(batch, fonts.small(), row[0], Palette.HIGHLIGHT, KEY_COLUMN_RIGHT, y);
            UiText.drawLeft(batch, fonts.small(), row[1], Palette.TEXT, ACTION_COLUMN_LEFT, y);
            y -= LINE_HEIGHT;
        }
        return y;
    }
}
