package com.thronerush.view.screen;

import java.util.List;
import java.util.function.Consumer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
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
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;
import com.thronerush.model.Knight;
import com.thronerush.model.PlayerId;
import com.thronerush.model.Spearman;
import com.thronerush.rules.CombatResolver;
import com.thronerush.rules.CombatResult;
import com.thronerush.rules.MatchGameplay;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.audio.CombatSounds;
import com.thronerush.view.audio.FootstepSounds;
import com.thronerush.view.input.KeyController;
import com.thronerush.view.loader.ArenaLoader;
import com.thronerush.view.render.ArenaAmbience;
import com.thronerush.view.render.DecorEffects;
import com.thronerush.view.render.FighterRenderer;
import com.thronerush.view.render.SpriteSheetRenderer;

/** Écran de jeu : affiche l'arène chargée depuis Tiled. */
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
    /** Teinte, dégradé et particules propres à la map choisie. */
    private ArenaAmbience ambience;
    /** HUD, pause et victoire (voir MatchOverlay). */
    private MatchOverlay overlay;
    /** Halos des torches, rayons, brume, portails de victoire, éclairs. */
    private DecorEffects decor;
    /** Couleur temporaire réutilisée pour teinter les chevaliers pendant la cinématique. */
    private final Color tint = new Color();
    /** Diagnostic visuel uniquement : désactivé au départ et sans influence sur la simulation. */
    private boolean debugBoxes;
    /** Arbitre neuf à chaque partie ; aucune mémoire d'impact ne traverse un redémarrage. */
    private CombatResolver combatResolver;
    private float arenaWidth;
    private MatchGameplay gameplay;
    /** Bruits de pas des deux combattants. */
    private FootstepSounds footsteps;
    /** Bruits d'épée : coups dans le vide, touches et parades. */
    private CombatSounds combatSounds;

    public GameScreen(ThroneRushGame game, com.thronerush.config.Arena choice) {
        if (choice == null) {
            throw new IllegalArgumentException("map obligatoire");
        }
        this.game = game;
        this.choice = choice;
    }

    @Override
    public void show() {
        map = new TmxMapLoader().load(choice.getFile());
        arenaWidth = map.getProperties().get("width", Integer.class)
                * map.getProperties().get("tilewidth", Integer.class);
        combatResolver = new CombatResolver();
        mapRenderer = new OrthogonalTiledMapRenderer(map);
        ambience = new ArenaAmbience(choice, VIEW_WIDTH, VIEW_HEIGHT);
        mapRenderer.getBatch().setColor(ambience.tint());
        arena = ArenaLoader.load(map);
        camera = new OrthographicCamera();
        viewport = new FitViewport(VIEW_WIDTH, VIEW_HEIGHT, camera);
        camera.position.set(START_X, VIEW_HEIGHT / 2f, 0f);

        batch = new SpriteBatch();
        // Personnages fixes en attendant l'écran de choix : J1 chevalier, J2 lancier.
        FighterView view1 = createFighter(PlayerId.P1, "spawn_p1", true, Knight::new, "knight", "colour1");
        knight1 = view1.fighter();
        knight1Controller = new KeyController(game.getKeyBindings(), PlayerId.P1);
        FighterView view2 = createFighter(PlayerId.P2, "spawn_p2", false, Spearman::new, "spearman", "colour2");
        knight2 = view2.fighter();
        fighterViews = List.of(view1, view2);
        knight2Controller = new KeyController(game.getKeyBindings(), PlayerId.P2);
        overlay = new MatchOverlay(game, map);
        gameplay = new MatchGameplay(overlay.getMatch(), knight1, knight2,
                arena.getSolids(), arena.getDeathZones(), arenaWidth);
        decor = new DecorEffects(map, choice, overlay.getGoals());
        footsteps = new FootstepSounds(game.getAudioSettings());
        combatSounds = new CombatSounds(game.getAudioSettings());
        game.getMusic().playMatch();
    }

    /**
     * Seul endroit où un personnage concret est nommé : le modèle et sa vue naissent ensemble.
     * Le point Tiled fournit la position : aucune abscisse de départ n'est dupliquée ici.
     * @param player joueur qui contrôle ce combattant (sert à la teinte de victoire)
     * @param spawnName nom du point d'apparition dans le calque « zones »
     * @param facingRight orientation de départ
     * @param factory constructeur du personnage, par exemple {@code Knight::new}
     * @param character dossier des sprites du personnage dans assets/characters
     * @param colour dossier de couleur des sprites
     * @return le combattant associé à son joueur et à son renderer
     */
    private FighterView createFighter(PlayerId player, String spawnName, boolean facingRight,
                                      FighterFactory factory, String character, String colour) {
        MapObject spawn = map.getLayers().get("zones").getObjects().get(spawnName);
        MapProperties props = spawn.getProperties();
        Fighter fighter = factory.create(props.get("x", Float.class), props.get("y", Float.class), facingRight, arena);
        return new FighterView(player, fighter, new SpriteSheetRenderer(character, colour, fighter.getStats()));
    }

    /** Joue les pas et les débuts d'attaque de chaque combattant, à gauche ou à droite selon sa position. */
    private void playFighterSounds(float delta) {
        for (FighterView view : fighterViews) {
            float pan = panOf(view.fighter().getX());
            footsteps.update(view.fighter(), delta, pan);
            combatSounds.update(view.fighter(), pan);
        }
    }

    /** @return position stéréo d'une abscisse du monde : -1 au bord gauche de l'écran, 1 au bord droit */
    private float panOf(float worldX) {
        return (worldX - camera.position.x) / (VIEW_WIDTH / 2f);
    }

    /** Fabrique d'un personnage concret : la signature commune aux constructeurs de Knight et Spearman. */
    @FunctionalInterface
    private interface FighterFactory {
        Fighter create(float x, float y, boolean facingRight, Arena arena);
    }

    /** Un combattant, le joueur qui le contrôle et le renderer qui sait le dessiner. */
    private record FighterView(PlayerId player, Fighter fighter, FighterRenderer renderer) { }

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
            advanceCombat(step, knight1, knight2, combatResolver, arenaWidth, gameplay,
                    result -> {
                        Gdx.app.log("Combat", result.toString());
                        // L'échange a lieu entre les deux combattants : le son part de leur milieu.
                        combatSounds.onCombat(result, panOf((knight1.getX() + knight2.getX()) / 2f));
                    });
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
        if (debugBoxes) drawDebugBoxes();
        overlay.draw();
    }

    /**
     * Coordonne la simulation, séparément du rendu pour permettre un test sans fenêtre.
     * @param delta temps non suspendu à simuler, fini et positif ou nul
     * @param first chevalier J1
     * @param second chevalier J2
     * @param resolver arbitre de la partie
     * @param width largeur physique de la carte en pixels
     * @param events reçoit chaque coup/parade une seule fois (pas les absences de contact)
     */
    static void advanceCombat(float delta, Fighter first, Fighter second, CombatResolver resolver,
                              float width, Consumer<CombatResult> events) {
        advanceCombat(delta, first, second, resolver, width, null, events);
    }

    /**
     * Variante de la coordination qui applique aussi les conséquences du match.
     * @param delta secondes de jeu non suspendues
     * @param first chevalier J1
     * @param second chevalier J2
     * @param resolver arbitre commun
     * @param width largeur de la carte pour le recul existant
     * @param gameplay règles de match, ou null pour tester le combat isolément
     * @param events destinataire des événements de coup et parade
     */
    static void advanceCombat(float delta, Fighter first, Fighter second, CombatResolver resolver,
                              float width, MatchGameplay gameplay, Consumer<CombatResult> events) {
        if (!Float.isFinite(delta) || delta < 0f) throw new IllegalArgumentException("delta invalide");
        float remaining = delta;
        while (remaining > 0f) {
            // 1/120 s est dix fois plus court qu'une image d'attaque : même un grand delta
            // traverse les fenêtres actives. Aucune seconde horloge de hitbox n'est introduite.
            // Hors combat, on conserve le pas de physique historique pour les déplacements.
            boolean exchange = first.isAttacking() || second.isAttacking()
                    || first.isParryBlocked() || second.isParryBlocked();
            // Pendant l'attente, observer l'expiration au bon sous-pas. En dehors des échanges
            // et des réapparitions, garder le delta physique historique des déplacements.
            boolean waiting = gameplay != null && gameplay.isWaitingForRespawn();
            float step = exchange || waiting ? Math.min(remaining, 1f / 120f) : remaining;
            first.update(step);
            second.update(step);
            if (gameplay != null) gameplay.update(step);
            CombatResult result = resolver.resolve(first, second);
            if (result.type() == CombatResult.Type.PARRY) {
                // On éloigne les corps selon leur position, pas selon leur numéro ni leur regard.
                // En cas de centres confondus, chacun recule selon son propre regard :
                // même deux états identiques ne sont pas départagés par leur numéro de joueur.
                float direction = first.getX() < second.getX() ? -1f
                        : first.getX() > second.getX() ? 1f : first.isFacingRight() ? -1f : 1f;
                float secondDirection = first.getX() == second.getX()
                        ? (second.isFacingRight() ? -1f : 1f) : -direction;
                // Le corps mesure 20 pixels : garder son centre entre 10 et largeur-10
                // évite de le repousser hors carte. Aucun solveur d'obstacles n'existe encore.
                first.applyParry(direction * CombatResolver.PARRY_DISTANCE,
                        CombatResolver.PARRY_DURATION, 10f, width - 10f);
                second.applyParry(secondDirection * CombatResolver.PARRY_DISTANCE,
                        CombatResolver.PARRY_DURATION, 10f, width - 10f);
            }
            if (result.type() == CombatResult.Type.HIT || result.type() == CombatResult.Type.PARRY) {
                if (gameplay != null) {
                    gameplay.handleCombat(result);
                    gameplay.constrainProgression();
                }
                events.accept(result);
            }
            remaining -= step;
        }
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
    private void drawKnightBoxes(ShapeRenderer shapes, Fighter knight) {
        if (knight.isDead()) return; // Le cadavre n'est plus une zone de combat.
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
        gameplay = null;
        combatResolver = null;
        decor = null;
    }
}
