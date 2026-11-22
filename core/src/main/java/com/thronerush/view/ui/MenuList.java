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
    /** Marge horizontale de la zone cliquable autour du texte. */
    private static final float HIT_PADDING_X = 12f;
    /** Marge verticale de la zone cliquable autour du texte. */
    private static final float HIT_PADDING_Y = 6f;

    /** Entrées, dans l'ordre de navigation au clavier. */
    private final List<Entry> entries = new ArrayList<>();
    /** Police des entrées. */
    private final BitmapFont font;
    /** Position de la souris dans le repère du viewport, réutilisée à chaque image. */
    private final Vector2 mouse = new Vector2();
    /** Largeur et hauteur d'un texte mesuré, réutilisées à chaque mesure. */
    private final float[] size = new float[2];

    /** Centre horizontal des entrées ajoutées sans position. */
    private final float centerX;
    /** Haut de la première entrée. */
    private final float topY;
    /** Écart vertical entre deux entrées. */
    private final float spacing;
    /** Index de l'entrée sélectionnée. */
    private int selected;
    /** {@code false} avant la première lecture de la souris : sa position de départ n'est pas un mouvement. */
    private boolean mouseTracked;
    /** Abscisse de la souris à l'image précédente, en pixels d'écran. */
    private int lastMouseX;
    /** Ordonnée de la souris à l'image précédente, en pixels d'écran. */
    private int lastMouseY;

    /**
     * Crée une liste vide.
     *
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

    /**
     * Ajoute une entrée sous la précédente. L'action est exécutée quand le joueur la valide.
     *
     * @param label texte de l'entrée
     * @param action action lancée à la validation
     * @return cette liste, pour enchaîner les ajouts
     */
    public MenuList add(String label, Runnable action) {
        return add(label, centerX, topY - entries.size() * spacing, action);
    }

    /**
     * Ajoute une entrée à une position libre (grille, colonnes...).
     * L'ordre d'ajout reste l'ordre de navigation au clavier.
     *
     * @param label texte de l'entrée
     * @param entryCenterX centre horizontal de l'entrée
     * @param entryTop haut du texte de l'entrée
     * @param action action lancée à la validation
     * @return cette liste, pour enchaîner les ajouts
     */
    public MenuList add(String label, float entryCenterX, float entryTop, Runnable action) {
        Entry entry = new Entry(entryCenterX, entryTop, action);
        entries.add(entry);
        setLabel(entries.size() - 1, label);
        return this;
    }

    /**
     * Change le texte d'une entrée et recalcule sa zone cliquable.
     *
     * @param index index de l'entrée, dans l'ordre d'ajout
     * @param label nouveau texte
     */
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

    /**
     * Lit le clavier et la souris, change la sélection et lance l'action validée.
     * À appeler une fois par image, avant {@link #draw}.
     *
     * @param viewport viewport du menu, pour convertir la position de la souris
     */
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

    /**
     * Dessine les entrées ; celle sélectionnée est encadrée de chevrons. Entre begin() et end().
     *
     * @param batch pinceau de sprites, ouvert
     * @param time secondes écoulées, pour le clignotement des chevrons
     */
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

    /** {@return index de l'entrée sélectionnée} */
    public int getSelected() {
        return selected;
    }

    /**
     * Sélectionne une entrée, par exemple pour revenir sur celle choisie avant.
     *
     * @param index index de l'entrée, dans l'ordre d'ajout
     * @throws IndexOutOfBoundsException si l'entrée n'existe pas
     */
    public void setSelected(int index) {
        if (index < 0 || index >= entries.size()) {
            throw new IndexOutOfBoundsException("entrée inexistante : " + index);
        }
        selected = index;
    }

    /**
     * Cherche l'entrée survolée par la souris.
     *
     * @param viewport viewport du menu, pour convertir la position de la souris
     * @return l'index de l'entrée sous la souris, ou -1
     */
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
        /** Centre horizontal du texte. */
        private final float centerX;
        /** Haut du texte. */
        private final float top;
        /** Action lancée à la validation. */
        private final Runnable action;
        /** Zone cliquable, recalculée à chaque changement de texte. */
        private final Rectangle hitBox = new Rectangle();
        /** Texte affiché. */
        private String label;

        /**
         * Crée une entrée sans texte ; {@link MenuList#setLabel} le donne ensuite.
         *
         * @param centerX centre horizontal du texte
         * @param top haut du texte
         * @param action action lancée à la validation
         */
        private Entry(float centerX, float top, Runnable action) {
            this.centerX = centerX;
            this.top = top;
            this.action = action;
        }
    }
}
