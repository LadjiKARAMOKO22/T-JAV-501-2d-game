package com.thronerush.view.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.thronerush.view.ThroneRushGame;
import com.thronerush.view.audio.AudioSettings;
import com.thronerush.view.ui.MenuList;
import com.thronerush.view.ui.Palette;
import com.thronerush.view.ui.UiText;

/**
 * Paramètres du jeu : réglage du son.
 * <ul>
 *   <li>Gauche / droite (ou Q / D sur AZERTY) : baisser / monter le volume de la ligne choisie ;</li>
 *   <li>Entrée ou clic sur un volume : monter d'un cran, et repartir de 0 après 100 % ;</li>
 *   <li>« Son » : coupe ou rétablit tout le son.</li>
 * </ul>
 * Chaque changement s'entend aussitôt et est sauvegardé.
 */
public class SettingsScreen extends MenuScreen {
    /** Ligne du volume de la musique. */
    private static final int MUSIC_ROW = 0;
    /** Ligne du volume des effets. */
    private static final int EFFECTS_ROW = 1;
    /** Ligne qui coupe ou rétablit le son. */
    private static final int MUTE_ROW = 2;
    /** Pas joué quand on règle les effets, pour entendre le nouveau volume. */
    private static final String PREVIEW_SOUND = "music/sounds_effects/movement/footstep_concrete_000.ogg";
    /** Volume de base du pas d'essai. */
    private static final float PREVIEW_VOLUME = 0.5f;

    /** Réglages du son, partagés avec le jeu. */
    private final AudioSettings settings;
    /** Entrées du menu, pour mettre à jour leurs textes. */
    private MenuList menu;
    /** Pas d'essai, chargé à l'affichage et libéré à la sortie. */
    private Sound preview;

    /**
     * Prépare l'écran des paramètres.
     *
     * @param game jeu, qui fournit les réglages du son et les changements d'écran
     */
    public SettingsScreen(ThroneRushGame game) {
        super(game, "PARAMETRES");
        this.settings = game.getAudioSettings();
    }

    /** Charge le pas d'essai, puis affiche le menu. */
    @Override
    public void show() {
        preview = Gdx.audio.newSound(Gdx.files.internal(PREVIEW_SOUND));
        super.show();
    }

    @Override
    protected MenuList createMenu() {
        menu = new MenuList(fonts.medium(), CENTER_X, HEIGHT - 120f, 32f)
                .add(musicLabel(), () -> changeMusic(cycle(settings.getMusicLevel())))
                .add(effectsLabel(), () -> changeEffects(cycle(settings.getEffectsLevel())))
                .add(muteLabel(), this::toggleMute)
                .add("PAR DEFAUT", this::resetToDefaults)
                .add("RETOUR", game::showMainMenu);
        return menu;
    }

    /** Gauche / droite règlent la ligne choisie ; le reste (haut, bas, Entrée) est laissé au menu. */
    @Override
    protected boolean interceptInput() {
        int step = 0;
        if (Gdx.input.isKeyJustPressed(Keys.LEFT) || Gdx.input.isKeyJustPressed(Keys.A)) step = -1;
        if (Gdx.input.isKeyJustPressed(Keys.RIGHT) || Gdx.input.isKeyJustPressed(Keys.D)) step = 1;
        if (step == 0) return false;

        switch (menu.getSelected()) {
            case MUSIC_ROW -> changeMusic(settings.getMusicLevel() + step);
            case EFFECTS_ROW -> changeEffects(settings.getEffectsLevel() + step);
            case MUTE_ROW -> toggleMute();
            default -> { }
        }
        return false;
    }

    @Override
    protected void drawContent(SpriteBatch batch, float time) {
        UiText.drawCentered(batch, fonts.small(), "SON", Palette.TEXT_DIM, CENTER_X, HEIGHT - 96f);
        UiText.drawCentered(batch, fonts.small(), "GAUCHE / DROITE : REGLER     ECHAP : RETOUR",
                Palette.TEXT_DIM, CENTER_X, 24f);
    }

    /**
     * Change le volume de la musique, puis sauvegarde.
     *
     * @param level nouveau cran, ramené dans les bornes
     */
    private void changeMusic(int level) {
        settings.setMusicLevel(level);
        apply();
    }

    /**
     * Change le volume des effets, sauvegarde et joue un pas au nouveau volume.
     *
     * @param level nouveau cran, ramené dans les bornes
     */
    private void changeEffects(int level) {
        settings.setEffectsLevel(level);
        apply();
        float volume = PREVIEW_VOLUME * settings.effectsVolume();
        if (volume > 0f) preview.play(volume);
    }

    /** Coupe ou rétablit le son, puis sauvegarde. */
    private void toggleMute() {
        settings.setMuted(!settings.isMuted());
        apply();
    }

    /** Rétablit les volumes par défaut et le son, puis sauvegarde. */
    private void resetToDefaults() {
        settings.resetToDefaults();
        apply();
    }

    /** Sauvegarde, applique à la musique en cours et met à jour les textes. */
    private void apply() {
        game.saveAudioSettings();
        menu.setLabel(MUSIC_ROW, musicLabel());
        menu.setLabel(EFFECTS_ROW, effectsLabel());
        menu.setLabel(MUTE_ROW, muteLabel());
    }

    /**
     * Cran suivant pour Entrée / clic : 0 après le maximum.
     *
     * @param level cran actuel
     * @return cran suivant
     */
    private static int cycle(int level) {
        return level >= AudioSettings.MAX_LEVEL ? 0 : level + 1;
    }

    /** {@return texte de la ligne de la musique, avec son pourcentage} */
    private String musicLabel() {
        return "MUSIQUE  < " + percent(settings.getMusicLevel()) + " >";
    }

    /** {@return texte de la ligne des effets, avec son pourcentage} */
    private String effectsLabel() {
        return "EFFETS  < " + percent(settings.getEffectsLevel()) + " >";
    }

    /** {@return texte de la ligne du son : coupé ou activé} */
    private String muteLabel() {
        return settings.isMuted() ? "SON : COUPE" : "SON : ACTIVE";
    }

    /**
     * Convertit un cran en pourcentage affichable.
     *
     * @param level cran de 0 à {@link AudioSettings#MAX_LEVEL}
     * @return pourcentage suivi de « % »
     */
    private static String percent(int level) {
        return level * 100 / AudioSettings.MAX_LEVEL + "%";
    }

    /** Libère le pas d'essai. */
    @Override
    public void dispose() {
        if (preview != null) {
            preview.dispose();
            preview = null;
        }
    }
}
