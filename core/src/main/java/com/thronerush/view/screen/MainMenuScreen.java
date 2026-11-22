package com.thronerush.view.screen;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/** Menu principal : Jouer, Contrôles, Crédits, Quitter. */
public class MainMenuScreen extends MenuScreen {

    /**
     * Prépare le menu principal.
     *
     * @param game jeu, qui fournit les ressources partagées et les changements d'écran
     */
    public MainMenuScreen(ThroneRushGame game) {
        super(game, "THRONE RUSH");
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 196f, 32f)
                .add("JOUER", game::chooseRounds)
                .add("PARAMETRES", game::showSettings)
                .add("CONTROLES", game::showControls)
                .add("CREDITS", game::showCredits)
                .add("QUITTER", game::quit);
    }

    @Override
    protected BitmapFont titleFont() {
        return fonts.title();
    }

    @Override
    protected float titleTop() {
        return HEIGHT - 64f;
    }

    /** Sur le menu principal, Échap ne fait rien : on quitte par l'entrée « Quitter ». */
    @Override
    protected void onBack() {
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        UiText.drawCentered(batch, fonts.small(), "DUEL POUR LE TRONE", Palette.TEXT, CENTER_X, HEIGHT - 112f);
        UiText.drawCentered(batch, fonts.small(), "FLECHES / Z S : CHOISIR     ENTREE : VALIDER",
                Palette.TEXT_DIM, CENTER_X, 24f);
    }
}
