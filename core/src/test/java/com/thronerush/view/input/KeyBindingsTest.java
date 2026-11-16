package com.thronerush.view.input;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input.Keys;
import com.thronerush.model.PlayerId;

class KeyBindingsTest {
    @Test void defaultsMatchOriginalLayoutWithoutDuplicates() {
        KeyBindings bindings = KeyBindings.defaults();
        assertEquals(Keys.W, bindings.keyOf(PlayerId.P1, Action.JUMP));
        assertEquals(Keys.SPACE, bindings.keyOf(PlayerId.P2, Action.ATTACK_MID));
        assertTrue(allKeysUnique(bindings));
    }

    @Test void bindingAFreeKeyOnlyChangesThatAction() {
        KeyBindings bindings = KeyBindings.defaults();
        bindings.bind(PlayerId.P1, Action.JUMP, Keys.G);
        assertEquals(Keys.G, bindings.keyOf(PlayerId.P1, Action.JUMP));
        assertEquals(Keys.A, bindings.keyOf(PlayerId.P1, Action.LEFT));
    }

    @Test void bindingATakenKeySwapsWithinThePlayer() {
        KeyBindings bindings = KeyBindings.defaults();
        bindings.bind(PlayerId.P1, Action.JUMP, Keys.F);
        assertEquals(Keys.F, bindings.keyOf(PlayerId.P1, Action.JUMP));
        assertEquals(Keys.W, bindings.keyOf(PlayerId.P1, Action.ATTACK_MID));
        assertTrue(allKeysUnique(bindings));
    }

    @Test void bindingAKeyOfTheOtherPlayerSwapsAcrossPlayers() {
        KeyBindings bindings = KeyBindings.defaults();
        bindings.bind(PlayerId.P1, Action.JUMP, Keys.UP);
        assertEquals(Keys.UP, bindings.keyOf(PlayerId.P1, Action.JUMP));
        assertEquals(Keys.W, bindings.keyOf(PlayerId.P2, Action.JUMP));
        assertTrue(allKeysUnique(bindings));
    }

    @Test void reservedAndInvalidKeysAreRejected() {
        KeyBindings bindings = KeyBindings.defaults();
        for (int key : new int[]{Keys.ESCAPE, Keys.F1, Keys.UNKNOWN, Keys.ANY_KEY, Keys.MAX_KEYCODE + 1}) {
            assertFalse(KeyBindings.isBindable(key));
            assertThrows(IllegalArgumentException.class, () -> bindings.bind(PlayerId.P1, Action.JUMP, key));
        }
        assertEquals(Keys.W, bindings.keyOf(PlayerId.P1, Action.JUMP));
    }

    @Test void resetRestoresDefaults() {
        KeyBindings bindings = KeyBindings.defaults();
        bindings.bind(PlayerId.P2, Action.ROLL, Keys.K);
        bindings.resetToDefaults();
        assertEquals(Keys.L, bindings.keyOf(PlayerId.P2, Action.ROLL));
    }

    private static boolean allKeysUnique(KeyBindings bindings) {
        Set<Integer> seen = new HashSet<>();
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                if (!seen.add(bindings.keyOf(player, action))) {
                    return false;
                }
            }
        }
        return true;
    }
}
