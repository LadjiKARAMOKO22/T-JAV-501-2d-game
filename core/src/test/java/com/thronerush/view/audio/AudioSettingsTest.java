package com.thronerush.view.audio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AudioSettingsTest {
    @Test void defaultsAreAudibleAndNotMuted() {
        AudioSettings settings = new AudioSettings();
        assertFalse(settings.isMuted());
        assertEquals(AudioSettings.DEFAULT_MUSIC_LEVEL, settings.getMusicLevel());
        assertEquals(AudioSettings.DEFAULT_EFFECTS_LEVEL, settings.getEffectsLevel());
        assertTrue(settings.musicVolume() > 0f);
        assertTrue(settings.effectsVolume() > 0f);
    }

    @Test void levelsAreClampedBetweenZeroAndMax() {
        AudioSettings settings = new AudioSettings();
        settings.setMusicLevel(-3);
        settings.setEffectsLevel(AudioSettings.MAX_LEVEL + 5);
        assertEquals(0, settings.getMusicLevel());
        assertEquals(AudioSettings.MAX_LEVEL, settings.getEffectsLevel());
        assertEquals(0f, settings.musicVolume());
        assertEquals(1f, settings.effectsVolume());
    }

    @Test void volumeIsLevelOverMax() {
        AudioSettings settings = new AudioSettings();
        settings.setMusicLevel(5);
        assertEquals(0.5f, settings.musicVolume(), 1e-6f);
    }

    @Test void muteSilencesEverythingButKeepsLevels() {
        AudioSettings settings = new AudioSettings();
        settings.setMusicLevel(4);
        settings.setMuted(true);
        assertEquals(0f, settings.musicVolume());
        assertEquals(0f, settings.effectsVolume());
        assertEquals(4, settings.getMusicLevel());
        settings.setMuted(false);
        assertEquals(0.4f, settings.musicVolume(), 1e-6f);
    }

    @Test void resetRestoresDefaults() {
        AudioSettings settings = new AudioSettings();
        settings.setMusicLevel(0);
        settings.setEffectsLevel(0);
        settings.setMuted(true);
        settings.resetToDefaults();
        assertFalse(settings.isMuted());
        assertEquals(AudioSettings.DEFAULT_MUSIC_LEVEL, settings.getMusicLevel());
        assertEquals(AudioSettings.DEFAULT_EFFECTS_LEVEL, settings.getEffectsLevel());
    }
}
