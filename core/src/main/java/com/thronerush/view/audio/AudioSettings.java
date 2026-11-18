package com.thronerush.view.audio;

/**
 * Réglages du son choisis par le joueur : volume de la musique, volume des effets, son coupé.
 * Les volumes vont de 0 à {@link #MAX_LEVEL} par crans de 10 %. Java pur : testable sans LibGDX.
 */
public final class AudioSettings {
    public static final int MAX_LEVEL = 10;
    public static final int DEFAULT_MUSIC_LEVEL = 7;
    public static final int DEFAULT_EFFECTS_LEVEL = 8;

    private int musicLevel = DEFAULT_MUSIC_LEVEL;
    private int effectsLevel = DEFAULT_EFFECTS_LEVEL;
    private boolean muted;

    public int getMusicLevel() {
        return musicLevel;
    }

    public int getEffectsLevel() {
        return effectsLevel;
    }

    public boolean isMuted() {
        return muted;
    }

    /** @param level ramené entre 0 et {@link #MAX_LEVEL} */
    public void setMusicLevel(int level) {
        musicLevel = clamp(level);
    }

    /** @param level ramené entre 0 et {@link #MAX_LEVEL} */
    public void setEffectsLevel(int level) {
        effectsLevel = clamp(level);
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /** @return multiplicateur à appliquer aux musiques, de 0 à 1 (0 si le son est coupé) */
    public float musicVolume() {
        return muted ? 0f : musicLevel / (float) MAX_LEVEL;
    }

    /** @return multiplicateur à appliquer aux effets, de 0 à 1 (0 si le son est coupé) */
    public float effectsVolume() {
        return muted ? 0f : effectsLevel / (float) MAX_LEVEL;
    }

    public void resetToDefaults() {
        musicLevel = DEFAULT_MUSIC_LEVEL;
        effectsLevel = DEFAULT_EFFECTS_LEVEL;
        muted = false;
    }

    private static int clamp(int level) {
        return Math.max(0, Math.min(MAX_LEVEL, level));
    }
}
