package com.thronerush.view.audio;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Preferences;

class AudioSettingsStoreTest {
    @Test void savedSettingsAreRestored() {
        Map<String, Object> disk = new HashMap<>();
        AudioSettings edited = new AudioSettings();
        edited.setMusicLevel(3);
        edited.setEffectsLevel(9);
        edited.setMuted(true);
        new AudioSettingsStore(preferences(disk)).save(edited);

        AudioSettings loaded = new AudioSettingsStore(preferences(disk)).load();
        assertEquals(3, loaded.getMusicLevel());
        assertEquals(9, loaded.getEffectsLevel());
        assertTrue(loaded.isMuted());
    }

    @Test void missingEntriesKeepDefaults() {
        AudioSettings loaded = new AudioSettingsStore(preferences(new HashMap<>())).load();
        assertEquals(AudioSettings.DEFAULT_MUSIC_LEVEL, loaded.getMusicLevel());
        assertEquals(AudioSettings.DEFAULT_EFFECTS_LEVEL, loaded.getEffectsLevel());
        assertFalse(loaded.isMuted());
    }

    @Test void outOfRangeValuesAreClamped() {
        Map<String, Object> disk = new HashMap<>();
        disk.put("music", 42);
        disk.put("effects", -1);
        AudioSettings loaded = new AudioSettingsStore(preferences(disk)).load();
        assertEquals(AudioSettings.MAX_LEVEL, loaded.getMusicLevel());
        assertEquals(0, loaded.getEffectsLevel());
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
