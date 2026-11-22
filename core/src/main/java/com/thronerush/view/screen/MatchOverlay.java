package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.Match;
import com.thronerush.rules.Round;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.Hud;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Tout ce qui se superpose à la partie, regroupé hors de {@link GameScreen} :
 * HUD, menu de pause (Échap), cinématique de victoire, puis manche suivante ou écran de victoire.
 * N'applique aucune règle : il lit la {@link Round} (qui a déjà compté la manche gagnée) et réagit à sa fin.
 *
 * <p>Utilisation dans {@code GameScreen} :
 * <pre>
 * show()   : overlay = new MatchOverlay(game, round, series);
 * render() : overlay.handleInput();
 *            if (!overlay.isPaused()) { round.advance(delta); overlay.update(); }
 *            camera.position.x = overlay.getCameraX();
 *            ...dessin du monde...
 *            overlay.draw();
 * resize() : overlay.resize(width, height);
 * pause()  : overlay.pause();
 * </pre>
 */
public class MatchOverlay {
    /** Jeu, qui fournit les ressources partagées et les changements d'écran. */
    private final ThroneRushGame game;
    /** Manche en cours : seule source des décisions de jeu. */
    private final Round round;
    /** Score de la série, déjà mis à jour par la manche quand elle se termine. */
    private final RoundSeries series;
    /** Viewport fixe du HUD et du menu de pause. */
    private final FitViewport hudViewport;
    /** HUD du match. */
    private final Hud hud;
    /** Menu de pause : reprendre, recommencer, retour au menu. */
    private final MenuList pauseMenu;
    /** {@code true} quand le menu de pause est ouvert. */
    private boolean paused;
    /** Temps passé dans le menu de pause, pour le clignotement de la sélection. */
    private float pauseTime;
    /** {@code true} dès que l'écran suivant a été demandé, pour ne le demander qu'une fois. */
    private boolean nextScreenRequested;
    /** Cinématique jouée dans l'arène entre le trône atteint et la manche suivante ou l'écran de victoire. */
    private VictoryCinematic cinematic;

    /**
     * Prépare le HUD et le menu de pause d'une manche.
     *
     * @param game jeu, qui fournit les polices, la musique et les changements d'écran
     * @param round manche à afficher
     * @param series score de la série en cours
     */
    public MatchOverlay(ThroneRushGame game, Round round, RoundSeries series) {
        this.game = game;
        this.round = round;
        this.series = series;
        hudViewport = new FitViewport(ThroneRushGame.UI_WIDTH, ThroneRushGame.UI_HEIGHT, new OrthographicCamera());
        hud = new Hud(game.getFonts(), ThroneRushGame.UI_WIDTH, ThroneRushGame.UI_HEIGHT);
        pauseMenu = new MenuList(game.getFonts().medium(), ThroneRushGame.UI_WIDTH / 2f, 200f, 32f)
                .add("REPRENDRE", this::resume)
                .add("RECOMMENCER", game::startMatch)
                .add("RETOUR AU MENU", game::showMainMenu);
    }

    /** Échap ouvre ou ferme la pause ; en pause, pilote le menu. À appeler au début de render(). */
    public void handleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (paused) {
                resume();
            } else {
                pause();
            }
        } else if (paused) {
            pauseMenu.update(hudViewport);
        }
    }

    /** {@return true si le jeu doit rester figé (pause ou manche terminée)} */
    public boolean isPaused() {
        return paused || round.isOver();
    }

    /** À appeler après la simulation de l'image : lance la cinématique dès que la manche est gagnée. */
    public void update() {
        if (cinematic == null && round.isOver()) {
            startCinematic(round.getMatch().getWinner());
        }
    }

    /**
     * Annonce le gagnant de la manche, ou de la série si c'était la manche décisive.
     *
     * @param winner gagnant de la manche
     */
    private void startCinematic(PlayerId winner) {
        String subtitle = series.isOver()
                ? "JOUEUR " + winner.getNumber() + " PREND LE TRONE"
                : "MANCHE " + round.getNumber() + " POUR JOUEUR " + winner.getNumber();
        cinematic = new VictoryCinematic(winner, subtitle);
        game.getMusic().playVictory();
    }

    /** {@return abscisse du centre de l'écran où se trouve le joueur prioritaire} */
    public float getCameraX() {
        return Match.screenCenterX(round.getMatch().getCurrentScreen());
    }

    /** {@return la cinématique de victoire en cours, ou null tant que la manche n'est pas terminée} */
    public VictoryCinematic getCinematic() {
        return cinematic;
    }

    /** Dessine le HUD, puis le menu de pause s'il est ouvert. À appeler après le dessin du monde. */
    public void draw() {
        if (paused) {
            pauseTime += Gdx.graphics.getDeltaTime();
        }
        SpriteBatch batch = game.getBatch();
        ShapeRenderer shapes = game.getShapes();
        hudViewport.apply();
        batch.setProjectionMatrix(hudViewport.getCamera().combined);
        shapes.setProjectionMatrix(hudViewport.getCamera().combined);
        if (cinematic != null) {
            // Le HUD s'efface : place à la cinématique, puis à la manche suivante ou à l'écran de victoire.
            cinematic.drawUi(batch, shapes, game.getFonts());
            if (cinematic.isFinished() && !nextScreenRequested) {
                nextScreenRequested = true;
                if (series.isOver()) game.showVictory(series);
                else game.playNextRound();
            }
            return;
        }
        hud.draw(batch, shapes, round.getMatch(), series);
        if (paused) {
            drawPauseMenu(batch, shapes);
        }
    }

    /**
     * Voile sombre, titre « PAUSE » et menu.
     *
     * @param batch pinceau de sprites, fermé
     * @param shapes pinceau de formes, fermé
     */
    private void drawPauseMenu(SpriteBatch batch, ShapeRenderer shapes) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(Palette.OVERLAY);
        shapes.rect(0f, 0f, ThroneRushGame.UI_WIDTH, ThroneRushGame.UI_HEIGHT);
        shapes.end();

        batch.begin();
        float centerX = ThroneRushGame.UI_WIDTH / 2f;
        UiText.drawCentered(batch, game.getFonts().large(), "PAUSE", Palette.TITLE, centerX, 268f);
        pauseMenu.draw(batch, pauseTime);
        UiText.drawCentered(batch, game.getFonts().small(), "ECHAP : REPRENDRE", Palette.TEXT_DIM, centerX, 40f);
        batch.end();
    }

    /** Ouvre le menu de pause (aussi appelé quand la fenêtre est réduite). */
    public void pause() {
        if (!round.isOver()) {
            paused = true;
            pauseTime = 0f;
            pauseMenu.setSelected(0);
        }
    }

    /** Ferme le menu de pause ; la partie reprend à l'image suivante. */
    public void resume() {
        paused = false;
    }

    /**
     * Adapte le viewport du HUD à la nouvelle taille de fenêtre.
     *
     * @param width largeur de la fenêtre, en pixels
     * @param height hauteur de la fenêtre, en pixels
     */
    public void resize(int width, int height) {
        hudViewport.update(width, height, true);
    }
}
