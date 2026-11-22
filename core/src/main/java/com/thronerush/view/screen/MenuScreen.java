package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.loader.Fonts;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Base des écrans de menu : fond parallaxe assombri, titre et liste d'entrées.
 * Les sous-classes construisent leur {@link MenuList} et peuvent dessiner du contenu en plus.
 */
public abstract class MenuScreen extends ScreenAdapter {
    /** Largeur du repère des menus. */
    protected static final float WIDTH = ThroneRushGame.UI_WIDTH;
    /** Hauteur du repère des menus. */
    protected static final float HEIGHT = ThroneRushGame.UI_HEIGHT;
    /** Centre horizontal du repère des menus. */
    protected static final float CENTER_X = WIDTH / 2f;

    /** Jeu, qui fournit les ressources partagées et les changements d'écran. */
    protected final ThroneRushGame game;
    /** Polices du jeu. */
    protected final Fonts fonts;
    /** Viewport fixe du menu, de {@link #WIDTH} x {@link #HEIGHT}. */
    protected final FitViewport viewport;
    /** Titre affiché en haut de l'écran. */
    private final String title;
    /** Entrées du menu, recréées à chaque affichage. */
    private MenuList menu;
    /** Secondes depuis l'affichage de l'écran, pour le fond et les clignotements. */
    private float time;

    /**
     * Prépare un écran de menu.
     *
     * @param game jeu, qui fournit les ressources partagées et les changements d'écran
     * @param title titre affiché en haut de l'écran
     */
    protected MenuScreen(ThroneRushGame game, String title) {
        this.game = game;
        this.fonts = game.getFonts();
        this.title = title;
        this.viewport = new FitViewport(WIDTH, HEIGHT, new OrthographicCamera());
    }

    /**
     * Construit les entrées du menu ; appelé à chaque affichage de l'écran.
     *
     * @return la liste d'entrées de cet écran
     */
    protected abstract MenuList createMenu();

    /**
     * Laisse l'écran lire le clavier avant le menu (saisie d'une touche, par exemple).
     *
     * @return {@code true} si l'entrée de cette image est consommée : ni Échap ni le menu ne la voient
     */
    protected boolean interceptInput() {
        return false;
    }

    /** Action de la touche Échap ; par défaut, retour au menu principal. */
    protected void onBack() {
        game.showMainMenu();
    }

    /**
     * Dessin libre posé sur le voile sombre, sous le texte (aperçu, cadres...).
     * Appelé hors de tout begin()/end() ; le viewport des menus doit être actif à la sortie.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    protected void drawUnderlay(float delta) {
    }

    /**
     * Contenu propre à l'écran, dessiné entre le titre et le menu. Entre begin() et end().
     *
     * @param batch pinceau de sprites, ouvert
     * @param time secondes depuis l'affichage de l'écran
     */
    protected void drawContent(SpriteBatch batch, float time) {
    }

    /** {@return hauteur du haut du titre ; les sous-classes peuvent la descendre ou la monter} */
    protected float titleTop() {
        return HEIGHT - 40f;
    }

    /** Recrée le menu et lance le thème des menus, s'il ne joue pas déjà. */
    @Override
    public void show() {
        menu = createMenu();
        time = 0f;
        // Tous les menus partagent le même thème ; il continue d'un menu à l'autre sans repartir.
        game.getMusic().playMenu();
    }

    /**
     * Lit les entrées, puis dessine le fond, le voile, le contenu de l'écran et le menu.
     *
     * @param delta secondes écoulées depuis l'image précédente
     */
    @Override
    public void render(float delta) {
        time += delta;
        if (!interceptInput()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                onBack();
            } else {
                menu.update(viewport);
            }
        }

        ScreenUtils.clear(0f, 0f, 0f, 1f);
        viewport.apply();
        SpriteBatch batch = game.getBatch();
        ShapeRenderer shapes = game.getShapes();

        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        game.getMenuBackground().draw(batch, time, WIDTH, HEIGHT);
        batch.end();

        // Voile sombre pour que le texte reste lisible sur le décor.
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapes.setProjectionMatrix(viewport.getCamera().combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(Palette.OVERLAY);
        shapes.rect(0f, 0f, WIDTH, HEIGHT);
        shapes.end();

        drawUnderlay(delta);

        batch.begin();
        UiText.drawCentered(batch, titleFont(), title, Palette.TITLE, CENTER_X, titleTop());
        drawContent(batch, time);
        menu.draw(batch, time);
        batch.end();
    }

    /** {@return police du titre : grande par défaut} */
    protected BitmapFont titleFont() {
        return fonts.large();
    }

    /**
     * Adapte le viewport à la nouvelle taille de fenêtre ; ignoré quand la fenêtre est réduite.
     *
     * @param width largeur de la fenêtre, en pixels
     * @param height hauteur de la fenêtre, en pixels
     */
    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        viewport.update(width, height, true);
    }

    /** Libère les ressources propres à l'écran quand on le quitte. */
    @Override
    public void hide() {
        dispose();
    }
}
