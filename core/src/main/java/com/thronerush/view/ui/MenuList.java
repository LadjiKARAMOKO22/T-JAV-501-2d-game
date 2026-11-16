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

    private final List<Entry> entries = new ArrayList<>();
    private final BitmapFont font;
    private final Vector2 mouse = new Vector2();
    private final float[] size = new float[2];

    private final float centerX;
    private final float topY;
    private final float spacing;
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

    /** Ajoute une entrée sous la précédente. L'action est exécutée quand le joueur la valide. */
    public MenuList add(String label, Runnable action) {
        return add(label, centerX, topY - entries.size() * spacing, action);
    }

    /**
     * Ajoute une entrée à une position libre (grille, colonnes...).
     * L'ordre d'ajout reste l'ordre de navigation au clavier.
     */
    public MenuList add(String label, float entryCenterX, float entryTop, Runnable action) {
        Entry entry = new Entry(entryCenterX, entryTop, action);
        entries.add(entry);
        setLabel(entries.size() - 1, label);
        return this;
    }

    /** Change le texte d'une entrée et recalcule sa zone cliquable. */
    public void setLabel(int index, String label) {
        Entry entry = entries.get(index);
        entry.label = label;
        UiText.measure(font, label, size);
        entry.hitBox.set(
                entry.centerX - size[0] / 2f - HIT_PADDING_X,
                entry.top - size[1] - HIT_PADDING_Y,
                size[0] + 2f * HIT_PADDING_X,
                size[1] + 2f * HIT_PADDING_Y);
    }

    /** Lit le clavier et la souris. À appeler une fois par image, avant {@link #draw}. */
    public void update(Viewport viewport) {
        if (entries.isEmpty()) {
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) {
            selected = (selected - 1 + entries.size()) % entries.size();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) {
            selected = (selected + 1) % entries.size();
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
            entries.get(selected).action.run();
        } else if (hovered >= 0 && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            selected = hovered;
            entries.get(hovered).action.run();
        }
    }

    /** Dessine les entrées ; celle sélectionnée est encadrée de chevrons. Entre begin() et end(). */
    public void draw(SpriteBatch batch, float time) {
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            if (i == selected) {
                // Léger clignotement des chevrons pour attirer l'œil.
                String text = (time % 0.8f < 0.55f) ? "> " + entry.label + " <" : "  " + entry.label + "  ";
                UiText.drawCentered(batch, font, text, Palette.HIGHLIGHT, entry.centerX, entry.top);
            } else {
                UiText.drawCentered(batch, font, entry.label, Palette.TEXT_DIM, entry.centerX, entry.top);
            }
        }
    }

    public int getSelected() {
        return selected;
    }

    public void setSelected(int index) {
        if (index < 0 || index >= entries.size()) {
            throw new IndexOutOfBoundsException("entrée inexistante : " + index);
        }
        selected = index;
    }

    /** @return l'index de l'entrée sous la souris, ou -1 */
    private int hoveredEntry(Viewport viewport) {
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        viewport.unproject(mouse);
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).hitBox.contains(mouse)) {
                return i;
            }
        }
        return -1;
    }

    /** Une entrée : position fixe, texte modifiable, zone cliquable recalculée avec le texte. */
    private static final class Entry {
        private final float centerX;
        private final float top;
        private final Runnable action;
        private final Rectangle hitBox = new Rectangle();
        private String label;

        private Entry(float centerX, float top, Runnable action) {
            this.centerX = centerX;
            this.top = top;
            this.action = action;
        }
    }
}
