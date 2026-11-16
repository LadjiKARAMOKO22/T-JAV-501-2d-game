package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.model.PlayerId;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.render.Celebration;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/** Fin de match : annonce le gagnant, propose de rejouer ou de revenir au menu. */
public class VictoryScreen extends MenuScreen {
    private final PlayerId winner;

    public VictoryScreen(ThroneRushGame game, PlayerId winner) {
        super(game, "VICTOIRE !");
        if (winner == null) {
            throw new IllegalArgumentException("winner ne peut pas être null");
        }
        this.winner = winner;
    }

    /** Les feux d'artifice continuent derrière le menu de fin de match. */
    private Celebration celebration;

    @Override
    public void show() {
        super.show();
        celebration = new Celebration(WIDTH, HEIGHT, Palette.of(winner)).fireworks(true).confetti(true).interval(0.6f);
    }

    @Override
    protected void drawUnderlay(float delta) {
        celebration.update(delta);
        game.getShapes().setProjectionMatrix(viewport.getCamera().combined);
        celebration.draw(game.getShapes());
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 150f, 32f)
                .add("REJOUER", game::startMatch)
                .add("MENU PRINCIPAL", game::showMainMenu);
    }

    @Override
    protected BitmapFont titleFont() {
        return fonts.title();
    }

    @Override
    protected float titleTop() {
        return HEIGHT - 72f;
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        UiText.drawCentered(batch, fonts.medium(), "JOUEUR " + winner.getNumber() + " PREND LE TRONE",
                Palette.of(winner), CENTER_X, HEIGHT - 136f);
    }
}
