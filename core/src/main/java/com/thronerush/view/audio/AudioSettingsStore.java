package com.thronerush.view.audio;

import com.badlogic.gdx.Preferences;

/**
 * Sauvegarde les réglages du son dans les {@link Preferences} LibGDX.
 * Les entrées absentes gardent leur valeur par défaut ; les valeurs hors bornes sont ramenées dans les bornes.
 */
public final class AudioSettingsStore {
    /** Entrée du volume de la musique. */
    private static final String MUSIC = "music";
    /** Entrée du volume des effets. */
    private static final String EFFECTS = "effects";
    /** Stocké en entier (0 ou 1), comme les autres entrées. */
    private static final String MUTED = "muted";

    /** Fichier de préférences LibGDX où sont écrits les réglages. */
    private final Preferences preferences;

    /**
     * Branche la sauvegarde sur un fichier de préférences.
     *
     * @param preferences fichier de préférences LibGDX, déjà ouvert
     */
    public AudioSettingsStore(Preferences preferences) {
        this.preferences = preferences;
    }

    /** {@return réglages sauvegardés, complétés par les valeurs par défaut} */
    public AudioSettings load() {
        AudioSettings settings = new AudioSettings();
        if (preferences.contains(MUSIC)) settings.setMusicLevel(preferences.getInteger(MUSIC));
        if (preferences.contains(EFFECTS)) settings.setEffectsLevel(preferences.getInteger(EFFECTS));
        if (preferences.contains(MUTED)) settings.setMuted(preferences.getInteger(MUTED) != 0);
        return settings;
    }

    /**
     * Écrit les réglages sur le disque.
     *
     * @param settings réglages à sauvegarder
     */
    public void save(AudioSettings settings) {
        preferences.putInteger(MUSIC, settings.getMusicLevel());
        preferences.putInteger(EFFECTS, settings.getEffectsLevel());
        preferences.putInteger(MUTED, settings.isMuted() ? 1 : 0);
        preferences.flush(); // sans flush, rien n'est écrit sur le disque
    }
}
