package com.thronerush.view.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronerush.input.Controller;
import com.thronerush.input.command.Command;
import com.thronerush.model.Knight;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.input.KeyController;
import com.thronerush.view.render.KnightRenderer;

/** Écran de jeu : affiche l'arène chargée depuis Tiled. */
public class GameScreen implements Screen {
    private static final float VIEW_WIDTH = 640f;
    private static final float VIEW_HEIGHT = 368f;
    /** Centre horizontal de l'écran 0 (x de 1920 à 2560 dans la map). */
    private static final float START_X = 2240f;

    /** Calques dessinés derrière les chevaliers : decor_fond, sol. */
    private static final int[] BACK_LAYERS = {0, 1};
    /** Calque dessiné devant les chevaliers : decor_avant. */
    private static final int[] FRONT_LAYERS = {2};

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private SpriteBatch batch;
    private KnightRenderer knight1Renderer;   // la vue (dessin)
    private Knight knight1;
    private Controller knight1Controller;

    private final ThroneRushGame game;
    /** HUD, pause et victoire (voir MatchOverlay). */
    private MatchOverlay overlay;

    public GameScreen(ThroneRushGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        map = new TmxMapLoader().load("maps/castle.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        camera.position.set(START_X, VIEW_HEIGHT / 2f, 0f);

        batch = new SpriteBatch();
        knight1Renderer = new KnightRenderer("colour1");
        MapObject spawn = map.getLayers().get("zones").getObjects().get("spawn_p1");
        MapProperties props = spawn.getProperties();
        knight1 = new Knight(props.get("x", Float.class), props.get("y", Float.class), 48);
        // Les codes LibGDX suivent la position QWERTY : Keys.A est la touche Q d'un clavier AZERTY.
        knight1Controller = new KeyController(Input.Keys.A, Input.Keys.D, Input.Keys.S, Input.Keys.J, Input.Keys.W);
        overlay = new MatchOverlay(game, map);
    }

    @Override
    public void render(float delta) {
        overlay.handleInput();
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        camera.position.x = overlay.getCameraX();   // suit l'écran du joueur prioritaire
        camera.update();
        mapRenderer.setView(camera);
        if (!overlay.isPaused()) {
            readInput();
            knight1.update(delta);
            overlay.update(delta, knight1, null);
        }

        mapRenderer.render(BACK_LAYERS);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        knight1Renderer.draw(batch, overlay.isPaused() ? 0f : delta, knight1);
        batch.end();

        mapRenderer.render(FRONT_LAYERS);
        overlay.draw();
    }

    /** Applique au chevalier les commandes produites par son contrôleur. */
    private void readInput() {
        for (Command command : knight1Controller.poll()) {
            command.execute(knight1);
        }
    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height);
        overlay.resize(width, height);
    }

    @Override
    public void pause() {
        // Invoked when your application is paused.
        if (overlay != null) overlay.pause();
    }

    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        if (knight1Renderer != null) knight1Renderer.dispose();
        if (batch != null) batch.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
        if (map != null) map.dispose();
        mapRenderer = null;
        map = null;
        knight1 = null;
        knight1Renderer = null;
        knight1Controller = null;
        batch = null;
        overlay = null;
    }
}
