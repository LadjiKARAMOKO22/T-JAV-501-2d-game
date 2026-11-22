package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.render.Celebration;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/** Fin de match : annonce le gagnant et le score, propose de rejouer, de changer les réglages ou de quitter. */
public class VictoryScreen extends MenuScreen {
    /** Vainqueur de la série. */
    private final PlayerId winner;
    /** Score final, par exemple « J1  2 - 1  J2 » ; vide pour un match en une manche. */
    private final String score;

    /**
     * Prépare l'écran de fin de match.
     *
     * @param game jeu, qui fournit les ressources partagées et les changements d'écran
     * @param series série terminée
     * @throws IllegalArgumentException si la série est absente ou pas terminée
     */
    public VictoryScreen(ThroneRushGame game, RoundSeries series) {
        super(game, "VICTOIRE !");
        if (series == null || !series.isOver()) {
            throw new IllegalArgumentException("série terminée attendue");
        }
        this.winner = series.getChampion();
        this.score = series.getRounds() == 1 ? ""
                : "J1  " + series.getWins(PlayerId.P1) + " - " + series.getWins(PlayerId.P2) + "  J2";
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
                .add("CHANGER LES REGLAGES", game::chooseRounds)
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
        UiText.drawCentered(batch, fonts.medium(), score, Palette.TEXT, CENTER_X, HEIGHT - 162f);
    }
}
