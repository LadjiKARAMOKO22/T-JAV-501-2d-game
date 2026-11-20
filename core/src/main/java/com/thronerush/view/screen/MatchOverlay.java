package com.thronerush.view.screen;

import java.util.EnumMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronerush.model.Fighter;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.Match;
import com.thronerush.rules.Referee;
import com.thronerush.rules.RespawnPolicy;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.ui.Hud;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Tout ce qui se superpose à la partie, regroupé hors de {@link GameScreen} :
 * état de la manche ({@link Match}), HUD, menu de pause (Échap), puis manche suivante ou écran de victoire.
 *
 * <p>Utilisation dans {@code GameScreen} :
 * <pre>
 * show()   : overlay = new MatchOverlay(game, map, series);
 * render() : overlay.handleInput();
 *            if (!overlay.isPaused()) { ...mise à jour des chevaliers...; overlay.update(delta, knight1, knight2); }
 *            camera.position.x = overlay.getCameraX();
 *            ...dessin du monde...
 *            overlay.draw();
 * resize() : overlay.resize(width, height);
 * pause()  : overlay.pause();
 * </pre>
 */
public class MatchOverlay {
    private final ThroneRushGame game;
    private final Match match;
    /** Score de la série, mis à jour quand cette manche se termine. */
    private final RoundSeries series;
    /** Zones « victoire » de la map, indexées par le joueur qui gagne en y entrant. */
    private final Map<PlayerId, Rectangle> goals = new EnumMap<>(PlayerId.class);
    /** Chutes, caméra et réapparitions (voir {@link Referee}). */
    private final Referee referee;
    private final FitViewport hudViewport;
    private final Hud hud;
    private final MenuList pauseMenu;
    private boolean paused;
    /** Temps passé dans le menu de pause, pour le clignotement de la sélection. */
    private float pauseTime;
    private boolean nextScreenRequested;
    /** Cinématique jouée dans l'arène entre le trône atteint et la manche suivante ou l'écran de victoire. */
    private VictoryCinematic cinematic;

    /**
     * @param map la map de la partie, pour lire les zones « victoire » du calque « zones »
     * @param series score de la série en cours
     */
    public MatchOverlay(ThroneRushGame game, TiledMap map, RoundSeries series) {
        this.game = game;
        this.series = series;
        // Le premier kill attribuera la priorité ; la caméra commence donc au duel central.
        this.match = new Match();
        loadGoals(map);
        // Les pieds réapparaissent à la hauteur du point de spawn de J1, posé sur le sol.
        MapObject spawn = map.getLayers().get("zones").getObjects().get("spawn_p1");
        this.referee = new Referee(match, new RespawnPolicy(spawn.getProperties().get("y", Float.class)));
        hudViewport = new FitViewport(ThroneRushGame.UI_WIDTH, ThroneRushGame.UI_HEIGHT, new OrthographicCamera());
        hud = new Hud(game.getFonts(), ThroneRushGame.UI_WIDTH, ThroneRushGame.UI_HEIGHT);
        pauseMenu = new MenuList(game.getFonts().medium(), ThroneRushGame.UI_WIDTH / 2f, 200f, 32f)
                .add("REPRENDRE", this::resume)
                .add("RECOMMENCER", game::startMatch)
                .add("RETOUR AU MENU", game::showMainMenu);
    }

    /** Lit les rectangles « victoire » ; leur propriété « joueur » vaut 1 ou 2. */
    private void loadGoals(TiledMap map) {
        for (MapObject object : map.getLayers().get("zones").getObjects()) {
            if (!"victoire".equals(object.getName()) || !(object instanceof RectangleMapObject)) {
                continue;
            }
            Integer number = object.getProperties().get("joueur", Integer.class);
            for (PlayerId player : PlayerId.values()) {
                if (number != null && number == player.getNumber()) {
                    goals.put(player, ((RectangleMapObject) object).getRectangle());
                }
            }
        }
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

    /** @return true si le jeu doit rester figé (pause ou match terminé) */
    public boolean isPaused() {
        return paused || match.isOver();
    }

    /**
     * Vérifie l'objectif après la simulation ; les minuteurs sont avancés par MatchGameplay.
     *
     * @param knight1 chevalier du joueur 1
     * @param knight2 chevalier du joueur 2 (null reste accepté pour les appels antérieurs)
     */
    public void update(float delta, Fighter knight1, Fighter knight2) {
        if (isPaused()) {
            return;
        }
        // MatchGameplay avance déjà les minuteurs à chaque sous-pas : ne pas les compter deux fois.
        // Chutes, caméra et replacement au changement d'écran : règles en Java pur, testées sans fenêtre.
        referee.update(knight1, knight2);
        PlayerId priority = match.getPriority();
        if (priority == null) return;
        Fighter priorityKnight = priority.select(knight1, knight2);
        if (priorityKnight != null && hasReachedGoal(priority, priorityKnight) && match.reachGoal(priority)) {
            endRound(priority);
        }
    }

    /** Compte la manche au gagnant et lance sa cinématique. */
    private void endRound(PlayerId winner) {
        int round = series.getCurrentRound();
        series.recordWin(winner);
        String subtitle = series.isOver()
                ? "JOUEUR " + winner.getNumber() + " PREND LE TRONE"
                : "MANCHE " + round + " POUR JOUEUR " + winner.getNumber();
        cinematic = new VictoryCinematic(winner, subtitle);
        game.getMusic().playVictory();
    }

    /** Un joueur atteint son trône dès qu'il entre dans sa zone « victoire », ou la dépasse. */
    private boolean hasReachedGoal(PlayerId player, Fighter knight) {
        Rectangle goal = goals.get(player);
        if (goal == null) {
            return false;
        }
        return player.getGoalDirection() > 0
                ? knight.getX() >= goal.x
                : knight.getX() <= goal.x + goal.width;
    }

    /** @return abscisse du centre de l'écran où se trouve le joueur prioritaire */
    public float getCameraX() {
        return Match.screenCenterX(match.getCurrentScreen());
    }

    public Match getMatch() {
        return match;
    }

    /** @return zones « victoire » lues dans la map, par joueur (lecture seule) */
    public Map<PlayerId, Rectangle> getGoals() {
        return java.util.Collections.unmodifiableMap(goals);
    }

    /** @return la cinématique de victoire en cours, ou null tant que la manche n'est pas terminée */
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
        hud.draw(batch, shapes, match, series);
        if (paused) {
            drawPauseMenu(batch, shapes);
        }
    }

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
        if (!match.isOver()) {
            paused = true;
            pauseTime = 0f;
            pauseMenu.setSelected(0);
        }
    }

    public void resume() {
        paused = false;
    }

    public void resize(int width, int height) {
        hudViewport.update(width, height, true);
    }
}
