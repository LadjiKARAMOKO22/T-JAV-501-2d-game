package com.thronerush.view.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * Liste verticale d'entrées de menu, pilotable au clavier et à la souris.
 * <ul>
 *   <li>Flèches haut/bas, ou Z/S sur AZERTY : changer d'entrée</li>
 *   <li>Entrée ou Espace : valider</li>
 *   <li>Survol et clic gauche : choisir et valider</li>
 * </ul>
 */
public class MenuList {
    private static final float HIT_PADDING_X = 12f;
    private static final float HIT_PADDING_Y = 6f;

    private final List<String> labels = new ArrayList<>();
    private final List<Runnable> actions = new ArrayList<>();
    private final List<Rectangle> hitBoxes = new ArrayList<>();
    private final BitmapFont font;
    private final Vector2 mouse = new Vector2();
    private final float[] size = new float[2];

    private float centerX;
    private float topY;
    private float spacing;
    private int selected;
    private boolean mouseTracked;
    private int lastMouseX;
    private int lastMouseY;

    /**
     * @param font    police des entrées
     * @param centerX centre horizontal de la liste, en unités du viewport
     * @param topY    haut de la première entrée
     * @param spacing écart vertical entre deux entrées
     */
    public MenuList(BitmapFont font, float centerX, float topY, float spacing) {
        this.font = font;
        this.centerX = centerX;
        this.topY = topY;
        this.spacing = spacing;
    }

    /** Ajoute une entrée. L'action est exécutée quand le joueur la valide. */
    public MenuList add(String label, Runnable action) {
        labels.add(label);
        actions.add(action);
        hitBoxes.add(new Rectangle());
        layoutHitBox(labels.size() - 1);
        return this;
    }

    /** Lit le clavier et la souris. À appeler une fois par image, avant {@link #draw}. */
    public void update(Viewport viewport) {
        if (labels.isEmpty()) {
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selected = (selected - 1 + labels.size()) % labels.size();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selected = (selected + 1) % labels.size();
        }

        int hovered = hoveredEntry(viewport);
        // Au premier appel, la souris est peut-être déjà posée sur une entrée : ce n'est pas un mouvement.
        boolean mouseMoved = mouseTracked
                && (Gdx.input.getX() != lastMouseX || Gdx.input.getY() != lastMouseY);
        mouseTracked = true;
        lastMouseX = Gdx.input.getX();
        lastMouseY = Gdx.input.getY();
        // On ne suit la souris que si elle bouge, sinon elle écraserait la sélection faite au clavier.
        if (hovered >= 0 && mouseMoved) {
            selected = hovered;
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.NUMPAD_ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            actions.get(selected).run();
        } else if (hovered >= 0 && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            selected = hovered;
            actions.get(hovered).run();
        }
    }

    /** Dessine les entrées ; celle sélectionnée est encadrée de chevrons. Entre begin() et end(). */
    public void draw(SpriteBatch batch, float time) {
        for (int i = 0; i < labels.size(); i++) {
            float y = entryTop(i);
            if (i == selected) {
                // Léger clignotement des chevrons pour attirer l'œil.
                String text = (time % 0.8f < 0.55f) ? "> " + labels.get(i) + " <" : "  " + labels.get(i) + "  ";
                UiText.drawCentered(batch, font, text, Palette.HIGHLIGHT, centerX, y);
            } else {
                UiText.drawCentered(batch, font, labels.get(i), Palette.TEXT_DIM, centerX, y);
            }
        }
    }

    public int getSelected() {
        return selected;
    }

    public void setSelected(int index) {
        if (index < 0 || index >= labels.size()) {
            throw new IndexOutOfBoundsException("entrée inexistante : " + index);
        }
        selected = index;
    }

    private float entryTop(int index) {
        return topY - index * spacing;
    }

    private void layoutHitBox(int index) {
        UiText.measure(font, labels.get(index), size);
        float top = entryTop(index);
        hitBoxes.get(index).set(
                centerX - size[0] / 2f - HIT_PADDING_X,
                top - size[1] - HIT_PADDING_Y,
                size[0] + 2f * HIT_PADDING_X,
                size[1] + 2f * HIT_PADDING_Y);
    }

    /** @return l'index de l'entrée sous la souris, ou -1 */
    private int hoveredEntry(Viewport viewport) {
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        for (int i = 0; i < hitBoxes.size(); i++) {
            if (hitBoxes.get(i).contains(mouse)) {
                return i;
            }
        }
        return -1;
    }
}
