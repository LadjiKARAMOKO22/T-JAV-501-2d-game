package com.thronerush.view.input;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Preferences;
import com.thronerush.model.PlayerId;

class KeyBindingsStoreTest {
    @Test void savedBindingsAreRestored() {
        Map<String, Object> disk = new HashMap<>();
        KeyBindings edited = KeyBindings.defaults();
        edited.bind(PlayerId.P1, Action.JUMP, Keys.F); // échange avec l'attaque de J1
        edited.bind(PlayerId.P2, Action.ROLL, Keys.K);
        new KeyBindingsStore(preferences(disk)).save(edited);

        KeyBindings loaded = new KeyBindingsStore(preferences(disk)).load();
        for (PlayerId player : PlayerId.values()) {
            for (Action action : Action.values()) {
                assertEquals(edited.keyOf(player, action), loaded.keyOf(player, action), player + "." + action);
            }
        }
    }

    @Test void missingOrInvalidEntriesKeepDefaults() {
        Map<String, Object> disk = new HashMap<>();
        disk.put("P1.JUMP", Keys.ESCAPE);
        KeyBindings loaded = new KeyBindingsStore(preferences(disk)).load();
        assertEquals(Keys.W, loaded.keyOf(PlayerId.P1, Action.JUMP));
        assertEquals(Keys.L, loaded.keyOf(PlayerId.P2, Action.ROLL));
    }

    /** Préférences en mémoire : seules les méthodes utilisées par le store sont simulées. */
    private static Preferences preferences(Map<String, Object> disk) {
        return (Preferences) Proxy.newProxyInstance(Preferences.class.getClassLoader(),
                new Class<?>[]{Preferences.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "contains" -> disk.containsKey((String) args[0]);
                    case "getInteger" -> disk.get((String) args[0]);
                    case "putInteger" -> {
                        disk.put((String) args[0], args[1]);
                        yield proxy;
                    }
                    case "flush" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
