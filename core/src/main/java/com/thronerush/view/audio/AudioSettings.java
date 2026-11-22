package com.thronerush.view.audio;

/**
 * Réglages du son choisis par le joueur : volume de la musique, volume des effets, son coupé.
 * Les volumes vont de 0 à {@link #MAX_LEVEL} par crans de 10 %. Java pur : testable sans LibGDX.
 */
public final class AudioSettings {
    /** Cran maximal d'un volume (100 %). */
    public static final int MAX_LEVEL = 10;
    /** Cran de la musique tant que le joueur ne l'a pas changé (70 %). */
    public static final int DEFAULT_MUSIC_LEVEL = 7;
    /** Cran des effets tant que le joueur ne l'a pas changé (80 %). */
    public static final int DEFAULT_EFFECTS_LEVEL = 8;

    /** Volume de la musique, de 0 à {@link #MAX_LEVEL}. */
    private int musicLevel = DEFAULT_MUSIC_LEVEL;
    /** Volume des effets, de 0 à {@link #MAX_LEVEL}. */
    private int effectsLevel = DEFAULT_EFFECTS_LEVEL;
    /** Son coupé : les deux volumes effectifs valent 0, les crans sont conservés. */
    private boolean muted;

    /** Crée des réglages aux valeurs par défaut, son actif. */
    public AudioSettings() {
    }

    /** {@return volume de la musique, de 0 à {@link #MAX_LEVEL}} */
    public int getMusicLevel() {
        return musicLevel;
    }

    /** {@return volume des effets, de 0 à {@link #MAX_LEVEL}} */
    public int getEffectsLevel() {
        return effectsLevel;
    }

    /** {@return true si le son est coupé} */
    public boolean isMuted() {
        return muted;
    }

    /**
     * Change le volume de la musique.
     *
     * @param level ramené entre 0 et {@link #MAX_LEVEL}
     */
    public void setMusicLevel(int level) {
        musicLevel = clamp(level);
    }

    /**
     * Change le volume des effets.
     *
     * @param level ramené entre 0 et {@link #MAX_LEVEL}
     */
    public void setEffectsLevel(int level) {
        effectsLevel = clamp(level);
    }

    /**
     * Coupe ou rétablit le son, sans perdre les crans de volume.
     *
     * @param muted {@code true} pour couper le son
     */
    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    /** {@return multiplicateur à appliquer aux musiques, de 0 à 1 (0 si le son est coupé)} */
    public float musicVolume() {
        return muted ? 0f : musicLevel / (float) MAX_LEVEL;
    }

    /** {@return multiplicateur à appliquer aux effets, de 0 à 1 (0 si le son est coupé)} */
    public float effectsVolume() {
        return muted ? 0f : effectsLevel / (float) MAX_LEVEL;
    }

    /** Rétablit les volumes par défaut et le son. */
    public void resetToDefaults() {
        musicLevel = DEFAULT_MUSIC_LEVEL;
        effectsLevel = DEFAULT_EFFECTS_LEVEL;
        muted = false;
    }

    /**
     * Ramène un cran dans les bornes.
     *
     * @param level cran demandé
     * @return cran entre 0 et {@link #MAX_LEVEL}
     */
    private static int clamp(int level) {
        return Math.max(0, Math.min(MAX_LEVEL, level));
    }
}
