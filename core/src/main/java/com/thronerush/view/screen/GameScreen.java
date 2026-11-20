package com.thronerush.view.screen;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronerush.config.GameConfig;
import com.thronerush.input.Controller;
import com.thronerush.input.command.Command;
import com.thronerush.model.Arena;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.CombatLoop;
import com.thronerush.rules.CombatResolver;
import com.thronerush.rules.CombatResult;
import com.thronerush.rules.MatchGameplay;
import com.thronerush.rules.MatchSetup;
import com.thronerush.rules.RoundSeries;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.audio.CombatSounds;
import com.thronerush.view.audio.FootstepSounds;
import com.thronerush.view.input.KeyController;
import com.thronerush.view.loader.ArenaLoader;
import com.thronerush.view.render.ArenaAmbience;
import com.thronerush.view.render.DebugBoxRenderer;
import com.thronerush.view.render.DecorEffects;
import com.thronerush.view.render.FighterRenderer;
import com.thronerush.view.render.SpriteSheetRenderer;

/** Écran de jeu : une manche, dans l'arène et avec les classes choisies avant le match. */
public class GameScreen implements Screen {
    private static final float VIEW_WIDTH = 640f;
    private static final float VIEW_HEIGHT = 368f;
    /** Centre horizontal de l'écran 0 (x de 1920 à 2560 dans la map). */
    private static final float START_X = 2240f;

    /** Calques dessinés derrière les chevaliers : decor_fond, decor_objets, sol. */
    private static final int[] BACK_LAYERS = {0, 1, 2};
    /** Calque dessiné devant les chevaliers : decor_avant. */
    private static final int[] FRONT_LAYERS = {3};

    private TiledMap map;
    /** Décor physique lu dans le calque « collisions », partagé par les deux chevaliers. */
    private Arena arena;
    private OrthogonalTiledMapRenderer mapRenderer;
    private OrthographicCamera camera;
    private FitViewport viewport;
    private SpriteBatch batch;
    private Fighter knight1;
    private Controller knight1Controller;
    /** Instances indépendantes, mais classes et règles strictement communes aux deux joueurs. */
    private Fighter knight2;
    private Controller knight2Controller;
    /** Chaque combattant et son renderer, associés à la création : J1 puis J2, dans l'ordre de dessin. */
    private List<FighterView> fighterViews;

    private final ThroneRushGame game;
    /** Map choisie dans l'écran de choix de map (fichier .tmx et ambiance). */
    private final com.thronerush.config.Arena choice;
    /** Classes choisies par les joueurs avant le match. */
    private final MatchSetup setup;
    /** Score de la série, partagé par toutes les manches du match. */
    private final RoundSeries series;
    /** Teinte, dégradé et particules propres à la map choisie. */
    private ArenaAmbience ambience;
    /** HUD, pause et victoire (voir MatchOverlay). */
    private MatchOverlay overlay;
    /** Halos des torches, rayons, brume, portails de victoire, éclairs. */
    private DecorEffects decor;
    /** Couleur temporaire réutilisée pour teinter les chevaliers pendant la cinématique. */
    private final Color tint = new Color();
    /** Zones de collision et de coup, affichées avec F1. */
    private DebugBoxRenderer debugBoxes;
    /** Simulation de la manche : combattants, échanges et règles du match. */
    private CombatLoop combatLoop;
    /** Bruits de pas des deux combattants. */
    private FootstepSounds footsteps;
    /** Bruits d'épée : coups dans le vide, touches et parades. */
    private CombatSounds combatSounds;

    /**
     * @param setup manches, classes et map choisies avant le match
     * @param series score de la série en cours, mis à jour à la fin de la manche
     */
    public GameScreen(ThroneRushGame game, MatchSetup setup, RoundSeries series) {
        if (setup == null || series == null) {
            throw new IllegalArgumentException("réglages et série obligatoires");
        }
        this.game = game;
        this.setup = setup;
        this.series = series;
        this.choice = setup.getArena();
    }

    @Override
    public void show() {
        map = new TmxMapLoader().load(choice.getFile());
        float arenaWidth = map.getProperties().get("width", Integer.class)
                * map.getProperties().get("tilewidth", Integer.class);
        mapRenderer = new OrthogonalTiledMapRenderer(map);
        ambience = new ArenaAmbience(choice, VIEW_WIDTH, VIEW_HEIGHT);
        mapRenderer.getBatch().setColor(ambience.tint());
        arena = ArenaLoader.load(map);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        camera.position.set(START_X, VIEW_HEIGHT / 2f, 0f);

        batch = new SpriteBatch();
        FighterView view1 = createFighter(PlayerId.P1, "spawn_p1", true);
        knight1 = view1.fighter();
        knight1Controller = new KeyController(game.getKeyBindings(), PlayerId.P1);
        FighterView view2 = createFighter(PlayerId.P2, "spawn_p2", false);
        knight2 = view2.fighter();
        fighterViews = List.of(view1, view2);
        knight2Controller = new KeyController(game.getKeyBindings(), PlayerId.P2);
        overlay = new MatchOverlay(game, map, series);
        MatchGameplay gameplay = new MatchGameplay(overlay.getMatch(), knight1, knight2,
                arena.getSolids(), arena.getDeathZones(), arenaWidth);
        // Arbitre neuf à chaque manche : aucune mémoire d'impact ne traverse un redémarrage.
        combatLoop = new CombatLoop(knight1, knight2, new CombatResolver(), arenaWidth, gameplay, this::onCombat);
        debugBoxes = new DebugBoxRenderer(arena, List.of(knight1, knight2));
        decor = new DecorEffects(map, choice, overlay.getGoals());
        footsteps = new FootstepSounds(game.getAudioSettings());
        combatSounds = new CombatSounds(game.getAudioSettings());
        game.getMusic().playMatch();
    }

    /**
     * Le modèle et sa vue naissent ensemble, avec la classe choisie par le joueur.
     * Le point Tiled fournit la position : aucune abscisse de départ n'est dupliquée ici.
     * @param player joueur qui contrôle ce combattant (classe, couleur et teinte de victoire)
     * @param spawnName nom du point d'apparition dans le calque « zones »
     * @param facingRight orientation de départ
     * @return le combattant associé à son joueur et à son renderer
     */
    private FighterView createFighter(PlayerId player, String spawnName, boolean facingRight) {
        MapObject spawn = map.getLayers().get("zones").getObjects().get(spawnName);
        MapProperties props = spawn.getProperties();
        FighterClass type = setup.getFighter(player);
        Fighter fighter = type.create(props.get("x", Float.class), props.get("y", Float.class), facingRight, arena);
        return new FighterView(player, fighter, new SpriteSheetRenderer(type, player, fighter.getStats()));
    }

    /** Joue les pas et les débuts d'attaque de chaque combattant, à gauche ou à droite selon sa position. */
    private void playFighterSounds(float delta) {
        for (FighterView view : fighterViews) {
            float pan = panOf(view.fighter().getX());
            footsteps.update(view.fighter(), delta, pan);
            combatSounds.update(view.fighter(), pan);
        }
    }

    /** Reçoit chaque coup et chaque parade de la boucle de combat. */
    private void onCombat(CombatResult result) {
        Gdx.app.log("Combat", result.toString());
        // L'échange a lieu entre les deux combattants : le son part de leur milieu.
        combatSounds.onCombat(result, panOf((knight1.getX() + knight2.getX()) / 2f));
    }

    /** @return position stéréo d'une abscisse du monde : -1 au bord gauche de l'écran, 1 au bord droit */
    private float panOf(float worldX) {
        return (worldX - camera.position.x) / (VIEW_WIDTH / 2f);
    }

    /** Un combattant, le joueur qui le contrôle et le renderer qui sait le dessiner. */
    private record FighterView(PlayerId player, Fighter fighter, FighterRenderer renderer) { }

    @Override
    public void render(float delta) {
        // F1 reste disponible en pause ; un maintien ne bascule pas le mode à chaque image.
        if (Gdx.input.isKeyJustPressed(Input.Keys.F1)) debugBoxes.toggle();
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
            combatLoop.advance(Math.min(delta, GameConfig.MAX_FRAME_DELTA));
            overlay.update(delta, knight1, knight2);
            // Le kill et la transition d'écran peuvent changer la caméra pendant cette mise à jour.
            camera.position.x = overlay.getCameraX();
            camera.update();
            mapRenderer.setView(camera);
            ambience.update(delta);
            playFighterSounds(delta);
        }

        // Match gagné : le temps se fige, la cinématique prend la caméra.
        VictoryCinematic victory = overlay.getCinematic();
        Fighter winnerKnight = null;
        if (victory != null) {
            winnerKnight = victory.getWinner().select(knight1, knight2);
            victory.update(delta);
            victory.applyCamera(camera, winnerKnight);
            mapRenderer.setView(camera);
            // Le décor continue de vivre pendant la fête.
            ambience.update(delta);
            decor.update(delta);
        } else if (!overlay.isPaused()) {
            decor.update(delta);
        }

        mapRenderer.render(BACK_LAYERS);
        // Couleur de la map sur le décor, sous les chevaliers qui gardent leurs vraies couleurs.
        ambience.drawGrade(game.getShapes(), camera);
        decor.drawBehind(game.getShapes(), camera);
        if (victory != null) victory.drawBehindWinner(game.getShapes(), camera, winnerKnight);

        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        // Chaque renderer possède son propre stateTime : aucune animation n'est partagée entre joueurs.
        for (FighterView view : fighterViews) {
            // Pendant la cinématique, chaque joueur reçoit sa teinte (vainqueur éclairé, vaincu assombri).
            if (victory != null) batch.setColor(victory.tintFor(view.player(), tint));
            view.renderer().draw(batch, overlay.isPaused() ? 0f : delta, view.fighter());
        }
        batch.setColor(Color.WHITE);
        batch.end();

        mapRenderer.render(FRONT_LAYERS);
        ambience.drawParticles(game.getShapes(), camera);
        if (victory != null) victory.drawCrown(game.getShapes(), camera, winnerKnight);
        decor.drawFront(game.getShapes(), camera);
        // Après les décors avant pour rester visible, avant que le HUD applique sa propre caméra.
        debugBoxes.draw(game.getShapes(), camera);
        overlay.draw();
    }

    /** Applique au chevalier les commandes produites par son contrôleur. */
    private void readInput() {
        // Les deux listes sont traitées indépendamment : aucune condition liée à l'état de l'autre.
        applyCommands(knight1Controller, knight1);
        applyCommands(knight2Controller, knight2);
    }

    /** Applique les intentions d'un contrôleur uniquement au chevalier qui lui est associé. */
    private void applyCommands(Controller controller, Fighter knight) {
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
        // Chaque renderer possède ses textures : il faut les libérer tous à la sortie de la partie.
        if (fighterViews != null) {
            for (FighterView view : fighterViews) view.renderer().dispose();
        }
        if (footsteps != null) footsteps.dispose();
        if (combatSounds != null) combatSounds.dispose();
        if (batch != null) batch.dispose();
        if (mapRenderer != null) mapRenderer.dispose();
        if (map != null) map.dispose();
        mapRenderer = null;
        map = null;
        arena = null;
        knight1 = null;
        knight1Controller = null;
        knight2 = null;
        knight2Controller = null;
        fighterViews = null;
        batch = null;
        overlay = null;
        combatLoop = null;
        debugBoxes = null;
        decor = null;
    }
}
