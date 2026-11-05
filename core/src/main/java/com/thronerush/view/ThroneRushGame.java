package com.thronerush.view;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.model.PlayerId;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.screen.ControlsScreen;
import com.thronerush.view.screen.CreditsScreen;
import com.thronerush.view.screen.GameScreen;
import com.thronerush.view.screen.MainMenuScreen;
import com.thronerush.view.screen.VictoryScreen;
import com.thronerush.view.ui.MenuBackground;

/**
 * {@link com.badlogic.gdx.ApplicationListener} partagé par toutes les plateformes.
 * Possède les ressources communes (batch, polices, fond des menus) et gère l'enchaînement des écrans :
 * <pre>
 * Menu principal ─┬─ Jouer ──► Partie ──(Échap)──► Pause ─┬─ Reprendre
 *                 │              │                        ├─ Recommencer ──► Partie
 *                 │              │                        └─ Retour au menu
 *                 │              └─ trône atteint ──► Victoire ─┬─ Rejouer ──► Partie
 *                 │                                              └─ Menu principal
 *                 ├─ Contrôles ──► Retour
 *                 ├─ Crédits ────► Retour
 *                 └─ Quitter
 * </pre>
 */
public class ThroneRushGame extends Game {
    /** Taille du repère des menus et du HUD : la même que la vue du jeu (un écran de l'arène). */
    public static final float UI_WIDTH = 640f;
    public static final float UI_HEIGHT = 368f;

    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private Fonts fonts;
    private MenuBackground menuBackground;
    /** Écran à afficher au début de la prochaine image. */
    private Screen pendingScreen;

    @Override
    public void create() {
        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        fonts = new Fonts();
        menuBackground = new MenuBackground();
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render() {
        // Le changement d'écran est différé : l'écran courant libère ses ressources dans hide(),
        // ce qui ne doit pas arriver au milieu de son propre render().
        if (pendingScreen != null) {
            Screen next = pendingScreen;
            pendingScreen = null;
            setScreen(next);
        }
        super.render();
    }

    /** Demande l'affichage d'un écran au début de la prochaine image. */
    public void changeScreen(Screen screen) {
        pendingScreen = screen;
    }

    public void showMainMenu() {
        changeScreen(new MainMenuScreen(this));
    }

    /** Lance un nouveau match (aussi utilisé par « Recommencer » et « Rejouer »). */
    public void startMatch() {
        changeScreen(new GameScreen(this));
    }

    public void showControls() {
        changeScreen(new ControlsScreen(this));
    }

    public void showCredits() {
        changeScreen(new CreditsScreen(this));
    }

    public void showVictory(PlayerId winner) {
        changeScreen(new VictoryScreen(this, winner));
    }

    public void quit() {
        Gdx.app.exit();
    }

    public SpriteBatch getBatch() {
        return batch;
    }

    public ShapeRenderer getShapes() {
        return shapes;
    }

    public Fonts getFonts() {
        return fonts;
    }

    public MenuBackground getMenuBackground() {
        return menuBackground;
    }

    @Override
    public void dispose() {
        super.dispose(); // appelle hide() sur l'écran courant, qui libère ses propres ressources
        if (pendingScreen != null) {
            pendingScreen.dispose();
            pendingScreen = null;
        }
        menuBackground.dispose();
        fonts.dispose();
        shapes.dispose();
        batch.dispose();
    }
}
