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
import com.thronerush.config.MapChoice;
import com.thronerush.input.Controller;
import com.thronerush.input.command.Command;
import com.thronerush.model.Arena;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.PlayerId;
import com.thronerush.rules.CombatResult;
import com.thronerush.rules.MatchSetup;
import com.thronerush.rules.Round;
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
    /** Largeur de la vue du monde : un écran de l'arène, en pixels de map. */
    private static final float VIEW_WIDTH = 640f;
    /** Hauteur de la vue du monde, en pixels de map. */
    private static final float VIEW_HEIGHT = 368f;
    /** Centre horizontal de l'écran 0 (x de 1920 à 2560 dans la map). */
    private static final float START_X = 2240f;

    /** Calques dessinés derrière les combattants : decor_fond, decor_objets, sol. */
    private static final int[] BACK_LAYERS = {0, 1, 2};
    /** Calque dessiné devant les combattants : decor_avant. */
    private static final int[] FRONT_LAYERS = {3};

    /** Map Tiled chargée depuis le .tmx choisi. */
    private TiledMap map;
    /** Décor lu dans les calques « collisions » et « zones », partagé par les deux combattants. */
    private Arena arena;
    /** Rendu des calques de tuiles. */
    private OrthogonalTiledMapRenderer mapRenderer;
    /** Caméra du monde, centrée sur l'écran du prioritaire. */
    private OrthographicCamera camera;
    /** Viewport du monde, à proportions fixes. */
    private FitViewport viewport;
    /** Pinceau de sprites des combattants, propre à cet écran. */
    private SpriteBatch batch;
    /** Combattant de J1. */
    private Fighter fighter1;
    /** Contrôleur clavier de J1. */
    private Controller controller1;
    /** Instances indépendantes, mais classes et règles strictement communes aux deux joueurs. */
    private Fighter fighter2;
    /** Contrôleur clavier de J2. */
    private Controller controller2;
    /** Chaque combattant et son renderer, associés à la création : J1 puis J2, dans l'ordre de dessin. */
    private List<FighterView> fighterViews;

    /** Jeu, qui fournit les ressources partagées et les changements d'écran. */
    private final ThroneRushGame game;
    /** Map choisie dans l'écran de choix de map (fichier .tmx et ambiance). */
    private final MapChoice choice;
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
    /** Couleur temporaire réutilisée pour teinter les combattants pendant la cinématique. */
    private final Color tint = new Color();
    /** Zones de collision et de coup, affichées avec F1. */
    private DebugBoxRenderer debugBoxes;
    /** Simulation de la manche : combattants, échanges et règles du match. */
    private Round round;
    /** Bruits de pas des deux combattants. */
    private FootstepSounds footsteps;
    /** Bruits d'épée : coups dans le vide, touches et parades. */
    private CombatSounds combatSounds;

    /**
     * Prépare une manche ; les ressources ne sont chargées qu'à {@link #show()}.
     *
     * @param game jeu, qui fournit les ressources partagées et les changements d'écran
     * @param setup manches, classes et map choisies avant le match
     * @param series score de la série en cours, mis à jour à la fin de la manche
     * @throws IllegalArgumentException si {@code setup} ou {@code series} vaut {@code null}
     */
    public GameScreen(ThroneRushGame game, MatchSetup setup, RoundSeries series) {
        if (setup == null || series == null) {
            throw new IllegalArgumentException("réglages et série obligatoires");
        }
        this.game = game;
        this.setup = setup;
        this.series = series;
        this.choice = setup.getMap();
    }

    /** Charge la map, crée les combattants, la manche, les effets et les sons, puis lance la musique de combat. */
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
        fighter1 = view1.fighter();
        controller1 = new KeyController(game.getKeyBindings(), PlayerId.P1);
        FighterView view2 = createFighter(PlayerId.P2, "spawn_p2", false);
        fighter2 = view2.fighter();
        fighterViews = List.of(view1, view2);
        controller2 = new KeyController(game.getKeyBindings(), PlayerId.P2);
        // Après une chute, les pieds réapparaissent à la hauteur du point de spawn de J1, posé sur le sol.
        float respawnY = spawn("spawn_p1").get("y", Float.class);
        round = new Round(fighter1, fighter2, arena, arenaWidth, respawnY, series, this::onCombat);
        overlay = new MatchOverlay(game, round, series);
        debugBoxes = new DebugBoxRenderer(arena, List.of(fighter1, fighter2));
        decor = new DecorEffects(map, choice, arena.getGoals());
        footsteps = new FootstepSounds(game.getAudioSettings());
        combatSounds = new CombatSounds(game.getAudioSettings());
        game.getMusic().playMatch();
    }

    /**
     * Le modèle et sa vue naissent ensemble, avec la classe choisie par le joueur.
     * Le point Tiled fournit la position : aucune abscisse de départ n'est dupliquée ici.
     *
     * @param player joueur qui contrôle ce combattant (classe, couleur et teinte de victoire)
     * @param spawnName nom du point d'apparition dans le calque « zones »
     * @param facingRight orientation de départ
     * @return le combattant associé à son joueur et à son renderer
     */
    private FighterView createFighter(PlayerId player, String spawnName, boolean facingRight) {
        MapProperties props = spawn(spawnName);
        FighterClass type = setup.getFighter(player);
        Fighter fighter = type.create(props.get("x", Float.class), props.get("y", Float.class), facingRight, arena);
        return new FighterView(player, fighter, new SpriteSheetRenderer(type, player, fighter.getStats()));
    }

    /**
     * Cherche un point d'apparition dans le calque « zones ».
     *
     * @param name nom du point, par exemple « spawn_p1 »
     * @return propriétés (x, y) de ce point
     */
    private MapProperties spawn(String name) {
        MapObject spawn = map.getLayers().get(ArenaLoader.ZONES_LAYER).getObjects().get(name);
        return spawn.getProperties();
    }

    /**
     * Joue les pas et les débuts d'attaque de chaque combattant, à gauche ou à droite selon sa position.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    private void playFighterSounds(float delta) {
        for (FighterView view : fighterViews) {
            float pan = panOf(view.fighter().getX());
            footsteps.update(view.fighter(), delta, pan);
            combatSounds.update(view.fighter(), pan);
        }
    }

    /**
     * Reçoit chaque coup et chaque parade de la boucle de combat.
     *
     * @param result coup ou parade résolu
     */
    private void onCombat(CombatResult result) {
        Gdx.app.log("Combat", result.toString());
        // L'échange a lieu entre les deux combattants : le son part de leur milieu.
        combatSounds.onCombat(result, panOf((fighter1.getX() + fighter2.getX()) / 2f));
    }

    /**
     * Position stéréo d'une abscisse du monde.
     *
     * @param worldX abscisse dans la map
     * @return -1 au bord gauche de l'écran, 1 au bord droit
     */
    private float panOf(float worldX) {
        return (worldX - camera.position.x) / (VIEW_WIDTH / 2f);
    }

    /**
     * Un combattant, le joueur qui le contrôle et le renderer qui sait le dessiner.
     *
     * @param player joueur qui contrôle le combattant
     * @param fighter modèle du combattant
     * @param renderer vue du combattant, propriétaire de ses textures
     */
    private record FighterView(PlayerId player, Fighter fighter, FighterRenderer renderer) { }

    /**
     * Dessine une image : entrées, simulation hors pause, cinématique éventuelle, monde puis interface.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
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
            round.advance(Math.min(delta, GameConfig.MAX_FRAME_DELTA));
            overlay.update();
            // Le kill et la transition d'écran peuvent changer la caméra pendant cette mise à jour.
            camera.position.x = overlay.getCameraX();
            camera.update();
            mapRenderer.setView(camera);
            ambience.update(delta);
            playFighterSounds(delta);
        }

        // Match gagné : le temps se fige, la cinématique prend la caméra.
        VictoryCinematic victory = overlay.getCinematic();
        Fighter winner = null;
        if (victory != null) {
            winner = victory.getWinner().select(fighter1, fighter2);
            victory.update(delta);
            victory.applyCamera(camera, winner);
            mapRenderer.setView(camera);
            // Le décor continue de vivre pendant la fête.
            ambience.update(delta);
            decor.update(delta);
        } else if (!overlay.isPaused()) {
            decor.update(delta);
        }

        mapRenderer.render(BACK_LAYERS);
        // Couleur de la map sur le décor, sous les combattants qui gardent leurs vraies couleurs.
        ambience.drawGrade(game.getShapes(), camera);
        decor.drawBehind(game.getShapes(), camera);
        if (victory != null) victory.drawBehindWinner(game.getShapes(), camera, winner);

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
        if (victory != null) victory.drawCrown(game.getShapes(), camera, winner);
        decor.drawFront(game.getShapes(), camera);
        // Après les décors avant pour rester visible, avant que le HUD applique sa propre caméra.
        debugBoxes.draw(game.getShapes(), camera);
        overlay.draw();
    }

    /** Applique à chaque combattant les commandes produites par son contrôleur. */
    private void readInput() {
        // Les deux listes sont traitées indépendamment : aucune condition liée à l'état de l'autre.
        applyCommands(controller1, fighter1);
        applyCommands(controller2, fighter2);
    }

    /**
     * Applique les intentions d'un contrôleur uniquement au combattant qui lui est associé.
     *
     * @param controller contrôleur d'un joueur
     * @param fighter combattant de ce joueur
     */
    private void applyCommands(Controller controller, Fighter fighter) {
        for (Command command : controller.poll()) {
            command.execute(fighter);
        }
    }

    /**
     * Adapte les viewports à la nouvelle taille de fenêtre ; ignoré quand la fenêtre est réduite.
     *
     * @param width largeur de la fenêtre, en pixels
     * @param height hauteur de la fenêtre, en pixels
     */
    @Override
    public void resize(int width, int height) {
        // If the window is minimized on a desktop (LWJGL3) platform, width and height are 0, which causes problems.
        // In that case, we don't resize anything, and wait for the window to be a normal size before updating.
        if(width <= 0 || height <= 0) return;

        viewport.update(width, height);
        overlay.resize(width, height);
    }

    /** Ouvre le menu de pause quand l'application passe en arrière-plan. */
    @Override
    public void pause() {
        // Invoked when your application is paused.
        if (overlay != null) overlay.pause();
    }

    /** Ne fait rien : la partie reste en pause jusqu'au choix du joueur. */
    @Override
    public void resume() {
        // Invoked when your application is resumed after pause.
    }

    /** Libère les ressources de la manche quand on quitte l'écran. */
    @Override
    public void hide() {
        dispose();
    }

    /** Libère les textures, sons et la map de la manche ; sans effet si elles sont déjà libérées. */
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
        fighter1 = null;
        controller1 = null;
        fighter2 = null;
        controller2 = null;
        fighterViews = null;
        batch = null;
        overlay = null;
        round = null;
        debugBoxes = null;
        decor = null;
    }
}
