package com.thronerush.view.input;

import java.util.EnumSet;
import java.util.Set;

import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;

/**
 * Photo d'une manette prise une fois par image, avec la photo précédente.
 * LibGDX n'offre pas d'équivalent à {@code isKeyJustPressed} pour les manettes :
 * « vient d'être pressé » se déduit donc en comparant les deux photos.
 */
public final class GamepadState {
    /** Sous ce seuil, le stick est considéré au centre : au repos il ne renvoie jamais exactement 0. */
    static final float STICK_DEADZONE = 0.5f;

    private final EnumSet<PadInput> held = EnumSet.noneOf(PadInput.class);
    private final EnumSet<PadInput> previous = EnumSet.noneOf(PadInput.class);

    /**
     * Remplace la photo courante. À appeler exactement une fois par image : un second appel
     * dans la même image effacerait les fronts que les lecteurs n'ont pas encore vus.
     * @param now entrées maintenues à cette image (vide si aucune manette)
     */
    void update(Set<PadInput> now) {
        previous.clear();
        previous.addAll(held);
        held.clear();
        held.addAll(now);
    }

    public boolean isHeld(PadInput input) {
        return held.contains(input);
    }

    public boolean isPressed(PadInput input) {
        return held.contains(input) && !previous.contains(input);
    }

    /**
     * Lit l'état d'une manette physique à travers son mapping, pour ne jamais coder un numéro de bouton en dur.
     * L'axe Y du stick est négatif vers le haut sur les manettes reconnues par LibGDX.
     * @param pad manette à lire
     * @param out reçoit les entrées maintenues ; vidé au préalable
     */
    static void read(Controller pad, Set<PadInput> out) {
        out.clear();
        ControllerMapping mapping = pad.getMapping();
        float x = axis(pad, mapping.axisLeftX);
        float y = axis(pad, mapping.axisLeftY);
        if (button(pad, mapping.buttonDpadLeft) || x <= -STICK_DEADZONE) out.add(PadInput.LEFT);
        if (button(pad, mapping.buttonDpadRight) || x >= STICK_DEADZONE) out.add(PadInput.RIGHT);
        if (button(pad, mapping.buttonDpadUp) || y <= -STICK_DEADZONE) out.add(PadInput.UP);
        if (button(pad, mapping.buttonDpadDown) || y >= STICK_DEADZONE) out.add(PadInput.DOWN);
        if (button(pad, mapping.buttonA)) out.add(PadInput.A);
        if (button(pad, mapping.buttonB)) out.add(PadInput.B);
        if (button(pad, mapping.buttonX)) out.add(PadInput.X);
        if (button(pad, mapping.buttonY)) out.add(PadInput.Y);
        if (button(pad, mapping.buttonL1)) out.add(PadInput.L1);
        if (button(pad, mapping.buttonR1)) out.add(PadInput.R1);
        if (button(pad, mapping.buttonStart)) out.add(PadInput.START);
        if (button(pad, mapping.buttonBack)) out.add(PadInput.BACK);
    }

    /** Un bouton absent du mapping vaut {@link ControllerMapping#UNDEFINED} : il n'est jamais pressé. */
    private static boolean button(Controller pad, int code) {
        return code != ControllerMapping.UNDEFINED && pad.getButton(code);
    }

    private static float axis(Controller pad, int code) {
        return code == ControllerMapping.UNDEFINED ? 0f : pad.getAxis(code);
    }
}
