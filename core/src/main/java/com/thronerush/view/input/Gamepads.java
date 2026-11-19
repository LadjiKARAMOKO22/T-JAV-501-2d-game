package com.thronerush.view.input;

import java.util.EnumSet;
import java.util.function.Supplier;

import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.Controllers;
import com.thronerush.model.PlayerId;

/**
 * Manettes branchées et leur attribution aux joueurs : la première manette pour J1, la deuxième pour J2.
 * L'attribution est stable : si la manette de J1 se débranche, celle de J2 ne passe pas à J1,
 * et la prochaine manette branchée reprend la place libre.
 * Les manettes au-delà du nombre de joueurs sont ignorées en jeu mais pilotent les menus.
 */
public final class Gamepads {
    private final Supplier<? extends Iterable<Controller>> connected;
    private final Controller[] slots = new Controller[PlayerId.values().length];
    private final GamepadState[] states = new GamepadState[slots.length];
    /** État fusionné de toutes les manettes, y compris celles sans joueur, pour les menus. */
    private final GamepadState any = new GamepadState();
    private final EnumSet<PadInput> scratch = EnumSet.noneOf(PadInput.class);
    private final EnumSet<PadInput> merged = EnumSet.noneOf(PadInput.class);

    /** Lit les manettes détectées par gdx-controllers. */
    public Gamepads() {
        this(Controllers::getControllers);
    }

    /** @param connected manettes actuellement visibles (remplaçable dans les tests) */
    Gamepads(Supplier<? extends Iterable<Controller>> connected) {
        this.connected = connected;
        for (int i = 0; i < states.length; i++) states[i] = new GamepadState();
    }

    /** Prend la photo de toutes les manettes. À appeler une seule fois par image, avant tout lecteur. */
    public void update() {
        Iterable<Controller> pads = connected.get();
        releaseDisconnected(pads);
        assignNew(pads);
        merged.clear();
        for (int i = 0; i < slots.length; i++) {
            scratch.clear();
            if (slots[i] != null) GamepadState.read(slots[i], scratch);
            states[i].update(scratch);
            merged.addAll(scratch);
        }
        for (Controller pad : pads) {
            if (pad.isConnected() && slotOf(pad) < 0) {
                GamepadState.read(pad, scratch);
                merged.addAll(scratch);
            }
        }
        any.update(merged);
        if (!merged.equals(debugLast)) { // DEBUG-PAD (temporaire)
            com.badlogic.gdx.Gdx.app.log("PAD", "slots=" + java.util.Arrays.toString(slots) + " held=" + merged);
            debugLast.clear();
            debugLast.addAll(merged);
        }
    }

    private final EnumSet<PadInput> debugLast = EnumSet.noneOf(PadInput.class); // DEBUG-PAD

    /** @return la manette du joueur ; toujours relâchée si aucune ne lui est attribuée */
    public GamepadState of(PlayerId player) {
        return states[player.ordinal()];
    }

    /** @return toutes les manettes à la fois, pour la navigation dans les menus */
    public GamepadState any() {
        return any;
    }

    private void releaseDisconnected(Iterable<Controller> pads) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null && (!slots[i].isConnected() || !contains(pads, slots[i]))) {
                slots[i] = null;
            }
        }
    }

    private void assignNew(Iterable<Controller> pads) {
        for (Controller pad : pads) {
            if (!pad.isConnected() || slotOf(pad) >= 0) continue;
            for (int i = 0; i < slots.length; i++) {
                if (slots[i] == null) {
                    slots[i] = pad;
                    break;
                }
            }
        }
    }

    private int slotOf(Controller pad) {
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] == pad) return i;
        }
        return -1;
    }

    private static boolean contains(Iterable<Controller> pads, Controller wanted) {
        for (Controller pad : pads) {
            if (pad == wanted) return true;
        }
        return false;
    }
}
