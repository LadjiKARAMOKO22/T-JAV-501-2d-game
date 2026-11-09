package com.thronerush.view.screen;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.model.Box;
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
import com.thronerush.config.GameConfig;
import com.thronerush.input.command.Command;
import com.thronerush.model.Arena;
import com.thronerush.model.Knight;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.input.KeyController;
import com.thronerush.view.loader.ArenaLoader;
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
    /** Décor physique lu dans le calque « collisions », partagé par les deux chevaliers. */
    private Arena arena;
    private OrthogonalTiledMapRenderer mapRenderer;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private SpriteBatch batch;
    private KnightRenderer knight1Renderer;   // la vue (dessin)
    private Knight knight1;
    private Controller knight1Controller;
    /** Instances indépendantes, mais classes et règles strictement communes aux deux joueurs. */
    private Knight knight2;
    private Controller knight2Controller;
    private KnightRenderer knight2Renderer;

    private final ThroneRushGame game;
    /** HUD, pause et victoire (voir MatchOverlay). */
    private MatchOverlay overlay;
    /** Diagnostic visuel uniquement : désactivé au départ et sans influence sur la simulation. */
    private boolean debugBoxes;

    public GameScreen(ThroneRushGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        map = new TmxMapLoader().load("maps/castle.tmx");
        mapRenderer = new OrthogonalTiledMapRenderer(map);
        arena = ArenaLoader.load(map);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        camera.position.set(START_X, VIEW_HEIGHT / 2f, 0f);

        batch = new SpriteBatch();
        knight1Renderer = new KnightRenderer("colour1");
        MapObject spawn = map.getLayers().get("zones").getObjects().get("spawn_p1");
        MapProperties props = spawn.getProperties();
        knight1 = new Knight(props.get("x", Float.class), props.get("y", Float.class), true, arena);
        // Les codes LibGDX suivent la position QWERTY : Keys.A est la touche Q d'un clavier AZERTY.
        knight1Controller = new KeyController(Input.Keys.A, Input.Keys.D, Input.Keys.S, Input.Keys.J, Input.Keys.W);
        // Le second point Tiled fournit la position : aucune abscisse de départ n'est dupliquée ici.
        MapObject spawn2 = map.getLayers().get("zones").getObjects().get("spawn_p2");
        MapProperties props2 = spawn2.getProperties();
        knight2 = new Knight(props2.get("x", Float.class), props2.get("y", Float.class), false, arena);
        knight2Renderer = new KnightRenderer("colour2");
        // Les flèches et Espace/P/L sont propres à J2 ; J1 conserve toutes ses touches actuelles.
        knight2Controller = new KeyController(Input.Keys.LEFT, Input.Keys.RIGHT, Input.Keys.DOWN,
                Input.Keys.L, Input.Keys.UP, Input.Keys.SPACE, Input.Keys.P);
        overlay = new MatchOverlay(game, map);
    }

    @Override
    public void render(float delta) {
        // F1 reste disponible en pause ; un maintien ne bascule pas le mode à chaque image.
        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) debugBoxes = !debugBoxes;
        overlay.handleInput();
        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        camera.position.x = overlay.getCameraX();   // suit l'écran du joueur prioritaire
        camera.update();
        mapRenderer.setView(camera);
        if (!overlay.isPaused()) {
            readInput();
            // Les deux simulations utilisent le même delta, sous la même condition de pause.
            // Plafonné pour qu'une image trop longue ne fasse pas traverser un solide.
            float step = Math.min(delta, GameConfig.MAX_FRAME_DELTA);
            knight1.update(step);
            knight2.update(step);
            overlay.update(delta, knight1, knight2);
        }

        mapRenderer.render(BACK_LAYERS);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        knight1Renderer.draw(batch, overlay.isPaused() ? 0f : delta, knight1);
        // Le renderer de J2 possède son propre stateTime : aucune animation n'est partagée avec J1.
        knight2Renderer.draw(batch, overlay.isPaused() ? 0f : delta, knight2);
        batch.end();

        mapRenderer.render(FRONT_LAYERS);
        // Après les décors avant pour rester visible, avant que le HUD applique sa propre caméra.
        if (debugBoxes) drawDebugBoxes();
        overlay.draw();
    }

    /**
     * Dessine les zones avec exactement la projection monde utilisée par les sprites.
     * Les SpriteBatch de la carte et du chevalier sont déjà fermés : aucun begin/end imbriqué.
     * Le ShapeRenderer appartient au jeu : cet écran ne doit ni en créer un autre ni le libérer.
     */
    private void drawDebugBoxes() {
        ShapeRenderer shapes = game.getShapes();
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        // Décor physique : vert pour les solides, jaune pour les plateformes, magenta pour les zones mortelles.
        shapes.setColor(Color.GREEN);
        for (Box solid : arena.getSolids()) drawBoxOutline(shapes, solid);
        shapes.setColor(Color.YELLOW);
        for (Box platform : arena.getPlatforms()) drawBoxOutline(shapes, platform);
        shapes.setColor(Color.MAGENTA);
        for (Box zone : arena.getDeathZones()) drawBoxOutline(shapes, zone);
        // Même méthode et même caméra pour les zones des deux personnages.
        drawKnightBoxes(shapes, knight1);
        drawKnightBoxes(shapes, knight2);
        shapes.end();
    }

    /**
     * Dessine uniquement les zones de l'instance reçue, sans résoudre de collision entre joueurs.
     * @param shapes renderer déjà ouvert ; son cycle begin/end appartient à drawDebugBoxes
     * @param knight personnage dont les méthodes communes fournissent la géométrie actuelle
     */
    private void drawKnightBoxes(ShapeRenderer shapes, Knight knight) {
        shapes.setColor(Color.BLUE);
        drawBoxOutline(shapes, knight.getHurtbox());
        Box attack = knight.getAttackHitbox();
        if (attack != null) {
            shapes.setColor(Color.RED);
            drawBoxOutline(shapes, attack);
        }
    }

    /**
     * Trace un contour intérieur de 1 pixel monde (2 pixels à la taille initiale de fenêtre).
     * Quatre bandes pleines évitent les limites de largeur de ligne de certains pilotes OpenGL.
     * @param shapes renderer déjà ouvert en mode Filled
     * @param box rectangle en coordonnées monde, jamais en coordonnées du HUD
     */
    private void drawBoxOutline(ShapeRenderer shapes, Box box) {
        float thickness = Math.min(1f, Math.min(box.width(), box.height()) / 2f);
        shapes.rect(box.x(), box.y(), box.width(), thickness);
        shapes.rect(box.x(), box.y() + box.height() - thickness, box.width(), thickness);
        shapes.rect(box.x(), box.y(), thickness, box.height());
        shapes.rect(box.x() + box.width() - thickness, box.y(), thickness, box.height());
    }

    /** Applique au chevalier les commandes produites par son contrôleur. */
    private void readInput() {
        // Les deux listes sont traitées indépendamment : aucune condition liée à l'état de l'autre.
        applyCommands(knight1Controller, knight1);
        applyCommands(knight2Controller, knight2);
    }

    /** Applique les intentions d'un contrôleur uniquement au chevalier qui lui est associé. */
    private void applyCommands(Controller controller, Knight knight) {
        for (Command command : controller.poll()) {
            command.execute(knight);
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
        // Chaque renderer possède ses textures : il faut libérer les deux à la sortie de la partie.
        if (knight2Renderer != null) knight2Renderer.dispose();
        if (batch != null) batch.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
        if (map != null) map.dispose();
        mapRenderer = null;
        map = null;
        arena = null;
        knight1 = null;
        knight1Renderer = null;
        knight1Controller = null;
        knight2 = null;
        knight2Controller = null;
        knight2Renderer = null;
        batch = null;
        overlay = null;
    }
}
