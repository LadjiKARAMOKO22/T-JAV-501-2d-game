package com.freeknight.view.screen;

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
import com.freeknight.view.render.KnightRenderer;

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
    private KnightRenderer knight1;
    private float knight1X;
    private float knight1Y;

    @Override
    public void show() {
        map = new TmxMapLoader().load("maps/castle.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        camera.position.set(START_X, VIEW_HEIGHT / 2f, 0f);

        batch = new SpriteBatch();
        knight1 = new KnightRenderer("colour1");
        // Le chargeur inverse déjà l'axe Y : (x, y) est en coordonnées LibGDX, origine en bas.
        MapObject spawn = map.getLayers().get("zones").getObjects().get("spawn_p1");
        MapProperties props = spawn.getProperties();
        knight1X = props.get("x", Float.class);
        knight1Y = props.get("y", Float.class);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        camera.update();
        mapRenderer.setView(camera);
        mapRenderer.render(BACK_LAYERS);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        knight1.render(batch, delta, knight1X, knight1Y);
        batch.end();

        mapRenderer.render(FRONT_LAYERS);
    }

    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height);
    }

    @Override
    public void pause() {
        // Invoked when your application is paused.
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
        if (knight1 != null) knight1.dispose();
        if (batch != null) batch.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
        if (map != null) map.dispose();
        mapRenderer = null;
        map = null;
        knight1 = null;
        batch = null;
    }
}
