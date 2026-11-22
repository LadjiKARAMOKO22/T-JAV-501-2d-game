package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.maps.MapProperties;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.thronerush.config.MapChoice;
import com.thronerush.rules.MatchSetup;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.render.ArenaAmbience;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiFrame;
import com.thronerush.view.ui.UiText;

/**
 * Étape 3 de l'avant-match : aperçu animé de la vraie map (avec son ambiance) dans un cadre,
 * flèches pour passer d'une map à l'autre, puis Jouer ou Retour.
 * <ul>
 *   <li>Gauche/Droite, ou Q/D sur AZERTY, ou clic sur les flèches : changer de map</li>
 *   <li>Entrée, Espace, ou clic sur l'aperçu : lancer le match</li>
 *   <li>Échap : retour au choix des classes</li>
 * </ul>
 */
public class MapSelectScreen extends MenuScreen {
    /** Maps proposées, dans l'ordre de défilement. */
    private static final MapChoice[] MAPS = MapChoice.values();

    /** Fenêtre d'aperçu, en unités de l'interface. La map y est affichée à l'échelle 1, pixels nets. */
    private static final float PREVIEW_W = 348f;
    /** Hauteur de la fenêtre d'aperçu. */
    private static final float PREVIEW_H = 200f;
    /** Bord gauche de la fenêtre d'aperçu, centrée à l'écran. */
    private static final float PREVIEW_X = CENTER_X - PREVIEW_W / 2f;
    /** Bas de la fenêtre d'aperçu. */
    private static final float PREVIEW_Y = 132f;
    /** Vitesse du va-et-vient de l'aperçu le long de la map (radians par seconde). */
    private static final float PAN_SPEED = 0.10f;
    /** Durée du fondu au noir quand on change de map, en secondes. */
    private static final float SWITCH_FADE = 0.35f;

    /** Libellé de chaque difficulté, de 1 à 3. */
    private static final String[] DIFFICULTY = {"FACILE", "MOYEN", "DIFFICILE"};
    /** Couleur de chaque difficulté, de 1 à 3. */
    private static final Color[] DIFFICULTY_COLOR = {Palette.POSITIVE, Color.valueOf("f2c14e"), Palette.NEGATIVE};

    /** Maps chargées, une par choix. */
    private final TiledMap[] maps = new TiledMap[MAPS.length];
    /** Largeur de chaque map, en pixels. */
    private final float[] mapWidths = new float[MAPS.length];
    /** Ambiance de chaque map. */
    private final ArenaAmbience[] ambiences = new ArenaAmbience[MAPS.length];
    /** Caméra de l'aperçu, à l'échelle 1. */
    private final OrthographicCamera previewCamera = new OrthographicCamera(PREVIEW_W, PREVIEW_H);
    /** Zone cliquable de la flèche gauche. */
    private final Rectangle leftArrow = new Rectangle(PREVIEW_X - 52f, PREVIEW_Y + PREVIEW_H / 2f - 24f, 40f, 48f);
    /** Zone cliquable de la flèche droite. */
    private final Rectangle rightArrow = new Rectangle(PREVIEW_X + PREVIEW_W + 12f, PREVIEW_Y + PREVIEW_H / 2f - 24f, 40f, 48f);
    /** Zone cliquable de l'aperçu, qui lance le match. */
    private final Rectangle previewBox = new Rectangle(PREVIEW_X, PREVIEW_Y, PREVIEW_W, PREVIEW_H);
    /** Position de la souris dans le repère des menus, réutilisée à chaque clic. */
    private final Vector2 mouse = new Vector2();

    /** Réglages du prochain match, partagés avec le jeu. */
    private final MatchSetup setup;
    /** Rendu des tuiles de la map affichée. */
    private OrthogonalTiledMapRenderer mapRenderer;
    /** Index de la map affichée. */
    private int current;
    /** Secondes depuis le dernier changement de map, pour le va-et-vient de l'aperçu. */
    private float panTime;
    /** Secondes depuis le dernier changement de map, pour le fondu au noir. */
    private float sinceSwitch = SWITCH_FADE;
    /** Petit élan des flèches : -1 à gauche, +1 à droite, revient à 0. */
    private float nudge;

    /**
     * Prépare l'écran du choix de map, sur la dernière map jouée.
     *
     * @param game jeu, qui fournit les réglages du match et les changements d'écran
     */
    public MapSelectScreen(ThroneRushGame game) {
        super(game, "CHOIX DE LA MAP");
        this.setup = game.getSetup();
        // On repart sur la dernière map jouée, pratique pour enchaîner les parties.
        current = setup.getMap().ordinal();
    }

    /** Charge toutes les maps et leurs ambiances, puis affiche l'écran. */
    @Override
    public void show() {
        TmxMapLoader loader = new TmxMapLoader();
        for (int i = 0; i < MAPS.length; i++) {
            maps[i] = loader.load(MAPS[i].getFile());
            MapProperties p = maps[i].getProperties();
            mapWidths[i] = p.get("width", Integer.class) * p.get("tilewidth", Integer.class);
            ambiences[i] = new ArenaAmbience(MAPS[i], PREVIEW_W, PREVIEW_H);
        }
        mapRenderer = new OrthogonalTiledMapRenderer(maps[current]);
        super.show();
    }

    @Override
    protected MenuList createMenu() {
        return new MenuList(fonts.medium(), CENTER_X, 48f, 18f)
                .add("JOUER", this::play)
                .add("RETOUR", game::chooseFighters);
    }

    /** Échap ramène au choix des classes. */
    @Override
    protected void onBack() {
        game.chooseFighters();
    }

    @Override
    protected BitmapFont titleFont() {
        return fonts.medium();
    }

    @Override
    protected float titleTop() {
        return HEIGHT - 8f;
    }

    /** Enregistre la map affichée et lance le match. */
    private void play() {
        setup.setMap(MAPS[current]);
        game.startMatch();
    }

    /**
     * Affiche une autre map, avec un fondu au noir et un élan des flèches.
     *
     * @param index index voulu ; il est ramené dans la liste en bouclant
     */
    private void select(int index) {
        int next = (index + MAPS.length) % MAPS.length;
        nudge = index > current ? 1f : -1f;
        current = next;
        mapRenderer.setMap(maps[current]);
        panTime = 0f;
        sinceSwitch = 0f;
    }

    /**
     * Lit les flèches et les clics, puis dessine l'écran.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) {
            select(current - 1);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) {
            select(current + 1);
        } else if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            mouse.set(Gdx.input.getX(), Gdx.input.getY());
            viewport.unproject(mouse);
            if (leftArrow.contains(mouse)) select(current - 1);
            else if (rightArrow.contains(mouse)) select(current + 1);
            else if (previewBox.contains(mouse)) play();
        }
        super.render(delta);
    }

    @Override
    protected void drawUnderlay(float delta) {
        panTime += delta;
        sinceSwitch += delta;
        nudge = MathUtils.lerp(nudge, 0f, Math.min(1f, delta * 8f));
        ArenaAmbience ambience = ambiences[current];
        ambience.update(delta);
        ShapeRenderer shapes = game.getShapes();

        drawFrame(shapes, ambience.accent());
        drawPreview(shapes, ambience);
        viewport.apply();   // retour au repère des menus pour le texte
        drawDots(shapes, ambience.accent());
    }

    /**
     * Cadre de l'aperçu, liseré à la couleur de la map.
     *
     * @param shapes pinceau de formes, fermé
     * @param accent couleur d'accent de la map
     */
    private void drawFrame(ShapeRenderer shapes, Color accent) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        UiFrame.draw(shapes, PREVIEW_X, PREVIEW_Y, PREVIEW_W, PREVIEW_H, accent);
        shapes.end();
    }

    /**
     * La vraie map, dans une fenêtre OpenGL calée sur le cadre, qui défile lentement d'un bout à l'autre.
     *
     * @param shapes pinceau de formes, fermé
     * @param ambience ambiance de la map affichée
     */
    private void drawPreview(ShapeRenderer shapes, ArenaAmbience ambience) {
        float scaleX = viewport.getScreenWidth() / WIDTH;
        float scaleY = viewport.getScreenHeight() / HEIGHT;
        HdpiUtils.glViewport(
                Math.round(viewport.getScreenX() + PREVIEW_X * scaleX),
                Math.round(viewport.getScreenY() + PREVIEW_Y * scaleY),
                Math.round(PREVIEW_W * scaleX),
                Math.round(PREVIEW_H * scaleY));

        // Départ au centre (écran 0, là où l'on apparaît), puis va-et-vient sur toute la largeur.
        float half = mapWidths[current] / 2f;
        float range = half - PREVIEW_W / 2f;
        previewCamera.position.set(Math.round(half + range * MathUtils.sin(panTime * PAN_SPEED)), PREVIEW_H / 2f, 0f);
        previewCamera.update();

        mapRenderer.getBatch().setColor(ambience.tint());
        mapRenderer.setView(previewCamera);
        mapRenderer.render();
        ambience.drawGrade(shapes, previewCamera);
        ambience.drawParticles(shapes, previewCamera);

        if (sinceSwitch < SWITCH_FADE) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            shapes.setProjectionMatrix(previewCamera.combined);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0f, 0f, 0f, 1f - sinceSwitch / SWITCH_FADE);
            shapes.rect(previewCamera.position.x - PREVIEW_W / 2f, 0f, PREVIEW_W, PREVIEW_H);
            shapes.end();
        }
    }

    /**
     * Un point par map sous l'aperçu ; celui de la map affichée est plus grand et coloré.
     *
     * @param shapes pinceau de formes, fermé
     * @param accent couleur d'accent de la map affichée
     */
    private void drawDots(ShapeRenderer shapes, Color accent) {
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        float gap = 14f;
        float startX = CENTER_X - gap * (MAPS.length - 1) / 2f;
        for (int i = 0; i < MAPS.length; i++) {
            float s = i == current ? 6f : 4f;
            shapes.setColor(i == current ? accent : Palette.TEXT_DIM);
            shapes.rect(Math.round(startX + i * gap - s / 2f), Math.round(PREVIEW_Y - 10f - s / 2f), s, s);
        }
        shapes.end();
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        MapChoice choice = MAPS[current];
        ArenaAmbience ambience = ambiences[current];
        Color accent = ambience.accent();

        // Flèches qui « respirent », avec un petit élan dans le sens du changement.
        float breathe = MathUtils.sin(time * 4f) * 2f;
        float arrowTop = PREVIEW_Y + PREVIEW_H / 2f + 12f;
        UiText.drawCentered(batch, fonts.large(), "<", accent,
                leftArrow.x + leftArrow.width / 2f - breathe - Math.max(0f, -nudge) * 8f, arrowTop);
        UiText.drawCentered(batch, fonts.large(), ">", accent,
                rightArrow.x + rightArrow.width / 2f + breathe + Math.max(0f, nudge) * 8f, arrowTop);

        UiText.drawCentered(batch, fonts.large(), choice.getTitle(), accent, CENTER_X, PREVIEW_Y - 26f);
        int d = MathUtils.clamp(choice.getDifficulty(), 1, DIFFICULTY.length) - 1;
        UiText.drawCentered(batch, fonts.small(), DIFFICULTY[d] + "  -  " + choice.getDescription(),
                DIFFICULTY_COLOR[d], CENTER_X, PREVIEW_Y - 56f);
        UiText.drawCentered(batch, fonts.small(), ambience.mood(), Palette.TEXT_DIM, CENTER_X, PREVIEW_Y - 68f);

        UiText.drawCentered(batch, fonts.small(), "< > : CHANGER DE MAP     ENTREE : JOUER     ECHAP : RETOUR",
                Palette.TEXT_DIM, CENTER_X, 9f);
    }

    /** Libère les maps et leur rendu. */
    @Override
    public void dispose() {
        if (mapRenderer != null) mapRenderer.dispose();
        for (int i = 0; i < maps.length; i++) {
            if (maps[i] != null) maps[i].dispose();
            maps[i] = null;
        }
        mapRenderer = null;
    }
}
