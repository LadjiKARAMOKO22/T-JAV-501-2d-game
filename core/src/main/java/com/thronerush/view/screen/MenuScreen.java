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
    protected static final float WIDTH = ThroneRushGame.UI_WIDTH;
    protected static final float HEIGHT = ThroneRushGame.UI_HEIGHT;
    protected static final float CENTER_X = WIDTH / 2f;

    protected final ThroneRushGame game;
    protected final Fonts fonts;
    protected final FitViewport viewport;
    private final String title;
    private MenuList menu;
    private float time;

    protected MenuScreen(ThroneRushGame game, String title) {
        this.game = game;
        this.fonts = game.getFonts();
        this.title = title;
        this.viewport = new FitViewport(WIDTH, HEIGHT, new OrthographicCamera());
    }

    /** Construit les entrées du menu ; appelé à chaque affichage de l'écran. */
    protected abstract MenuList createMenu();

    /**
     * Laisse l'écran lire le clavier avant le menu (saisie d'une touche, par exemple).
     * @return true si l'entrée de cette image est consommée : ni Échap ni le menu ne la voient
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
     */
    protected void drawUnderlay(float delta) {
    }

    /** Contenu propre à l'écran, dessiné entre le titre et le menu. Entre begin() et end(). */
    protected void drawContent(SpriteBatch batch, float time) {
    }

    /** Hauteur du haut du titre ; les sous-classes peuvent la descendre ou la monter. */
    protected float titleTop() {
        return HEIGHT - 40f;
    }

    @Override
    public void show() {
        menu = createMenu();
        time = 0f;
        // Tous les menus partagent le même thème ; il continue d'un menu à l'autre sans repartir.
        game.getMusic().playMenu();
    }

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

    /** Police du titre : grande par défaut. */
    protected BitmapFont titleFont() {
        return fonts.large();
    }

    @Override
    public void resize(int width, int height) {
        if (width <= 0 || height <= 0) return;
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        dispose();
    }
}
