package com.thronerush.view.audio;

import java.util.IdentityHashMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.thronerush.model.Fighter;

/**
 * Bruits de pas des combattants. La vue lit l'état du modèle à chaque image et décide quand jouer un pas :
 * <ul>
 *   <li>course au sol : un pas à intervalle régulier, le premier dès le départ ;</li>
 *   <li>marche accroupie : pas plus espacés et plus discrets ;</li>
 *   <li>retombée au sol après un saut ou une chute : un pas un peu plus fort.</li>
 * </ul>
 * Rien pendant une roulade, en l'air ou mort. Chaque pas tire un des fichiers au hasard (jamais deux fois
 * le même de suite) avec une hauteur légèrement variée, pour éviter l'effet « mitraillette ».
 * Le son est placé à gauche ou à droite selon la position du combattant à l'écran.
 */
public class FootstepSounds {
    /** Dossier des sons de déplacement, relatif au dossier assets. */
    private static final String FOLDER = "music/sounds_effects/movement/";
    /** Pas sur sol dur : footstep_concrete_000.ogg à footstep_concrete_004.ogg. */
    private static final String FILE_PATTERN = "footstep_concrete_%03d.ogg";
    /** Nombre de fichiers de pas. */
    private static final int FILE_COUNT = 5;

    /** Secondes entre deux pas en course. */
    private static final float RUN_INTERVAL = 0.3f;
    /** Secondes entre deux pas accroupi. */
    private static final float CROUCH_INTERVAL = 0.45f;
    /** Volume de base d'un pas de course. */
    private static final float RUN_VOLUME = 0.35f;
    /** Volume de base d'un pas accroupi. */
    private static final float CROUCH_VOLUME = 0.2f;
    /** Volume de base de la retombée au sol. */
    private static final float LANDING_VOLUME = 0.5f;
    /** Variation de hauteur autour de 1 (1 = hauteur d'origine). */
    private static final float PITCH_SPREAD = 0.1f;

    /** Réglages du joueur ; le volume des effets est relu à chaque pas. */
    private final AudioSettings settings;
    /** Sons de pas chargés, un par fichier. */
    private final Sound[] steps = new Sound[FILE_COUNT];
    /** État propre à chaque combattant : les deux joueurs ont leur propre rythme. */
    private final Map<Fighter, Walker> walkers = new IdentityHashMap<>();
    /** Index du dernier fichier joué, pour ne pas le rejouer deux fois de suite ; -1 au départ. */
    private int lastIndex = -1;

    /**
     * Charge les sons de pas.
     *
     * @param settings réglages du joueur ; le volume des effets est relu à chaque pas
     */
    public FootstepSounds(AudioSettings settings) {
        this.settings = settings;
        for (int i = 0; i < FILE_COUNT; i++) {
            steps[i] = Gdx.audio.newSound(Gdx.files.internal(FOLDER + String.format(FILE_PATTERN, i)));
        }
    }

    /**
     * À appeler à chaque image de jeu (pas en pause).
     *
     * @param fighter combattant à écouter
     * @param delta temps écoulé depuis l'image précédente
     * @param pan position stéréo, de -1 (gauche) à 1 (droite)
     */
    public void update(Fighter fighter, float delta, float pan) {
        Walker walker = walkers.computeIfAbsent(fighter, f -> new Walker(f.isOnGround()));
        boolean onGround = fighter.isOnGround();
        boolean landed = onGround && !walker.wasOnGround;
        walker.wasOnGround = onGround;

        if (fighter.isDead()) {
            walker.cooldown = 0f;
            return;
        }
        if (landed) {
            play(LANDING_VOLUME, pan);
            walker.cooldown = RUN_INTERVAL;
            return;
        }
        if (!onGround || !fighter.isMoving() || fighter.isRolling()) {
            // À l'arrêt, le prochain départ fait un pas tout de suite.
            walker.cooldown = 0f;
            return;
        }

        walker.cooldown -= delta;
        if (walker.cooldown <= 0f) {
            boolean crouching = fighter.isCrouching();
            play(crouching ? CROUCH_VOLUME : RUN_VOLUME, pan);
            walker.cooldown += crouching ? CROUCH_INTERVAL : RUN_INTERVAL;
            if (walker.cooldown < 0f) walker.cooldown = 0f;
        }
    }

    /**
     * Joue un pas au hasard, jamais le même fichier deux fois de suite ; rien si le volume des effets est nul.
     *
     * @param volume volume de base, avant le réglage du joueur
     * @param pan position stéréo, ramenée entre -1 et 1
     */
    private void play(float volume, float pan) {
        float finalVolume = volume * settings.effectsVolume();
        if (finalVolume <= 0f) return;
        int index = MathUtils.random(FILE_COUNT - 1);
        if (index == lastIndex) index = (index + 1) % FILE_COUNT;
        lastIndex = index;
        float pitch = 1f + MathUtils.random(-PITCH_SPREAD, PITCH_SPREAD);
        steps[index].play(finalVolume, pitch, MathUtils.clamp(pan, -1f, 1f));
    }

    /** Libère les sons de pas. */
    public void dispose() {
        for (Sound sound : steps) sound.dispose();
    }

    /** Mémoire d'un combattant entre deux images. */
    private static final class Walker {
        /** {@code true} si le combattant était au sol à l'image précédente, pour détecter la retombée. */
        boolean wasOnGround;
        /** Secondes avant le prochain pas ; 0 ou moins = pas immédiat. */
        float cooldown;

        /**
         * Commence la mémoire d'un combattant.
         *
         * @param onGround {@code true} s'il est au sol à sa première image
         */
        Walker(boolean onGround) {
            this.wasOnGround = onGround;
        }
    }
}
