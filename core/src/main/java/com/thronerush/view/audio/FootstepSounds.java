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
    private static final String FOLDER = "music/sounds_effects/movement/";
    /** Pas sur sol dur : footstep_concrete_000.ogg à footstep_concrete_004.ogg. */
    private static final String FILE_PATTERN = "footstep_concrete_%03d.ogg";
    private static final int FILE_COUNT = 5;

    private static final float RUN_INTERVAL = 0.3f;
    private static final float CROUCH_INTERVAL = 0.45f;
    private static final float RUN_VOLUME = 0.35f;
    private static final float CROUCH_VOLUME = 0.2f;
    private static final float LANDING_VOLUME = 0.5f;
    /** Variation de hauteur autour de 1 (1 = hauteur d'origine). */
    private static final float PITCH_SPREAD = 0.1f;

    private final AudioSettings settings;
    private final Sound[] steps = new Sound[FILE_COUNT];
    /** État propre à chaque combattant : les deux joueurs ont leur propre rythme. */
    private final Map<Fighter, Walker> walkers = new IdentityHashMap<>();
    private int lastIndex = -1;

    /** @param settings réglages du joueur ; le volume des effets est relu à chaque pas */
    public FootstepSounds(AudioSettings settings) {
        this.settings = settings;
        for (int i = 0; i < FILE_COUNT; i++) {
            steps[i] = Gdx.audio.newSound(Gdx.files.internal(FOLDER + String.format(FILE_PATTERN, i)));
        }
    }

    /**
     * À appeler à chaque image de jeu (pas en pause).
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

    private void play(float volume, float pan) {
        float finalVolume = volume * settings.effectsVolume();
        if (finalVolume <= 0f) return;
        int index = MathUtils.random(FILE_COUNT - 1);
        if (index == lastIndex) index = (index + 1) % FILE_COUNT;
        lastIndex = index;
        float pitch = 1f + MathUtils.random(-PITCH_SPREAD, PITCH_SPREAD);
        steps[index].play(finalVolume, pitch, MathUtils.clamp(pan, -1f, 1f));
    }

    public void dispose() {
        for (Sound sound : steps) sound.dispose();
    }

    /** Mémoire d'un combattant entre deux images. */
    private static final class Walker {
        boolean wasOnGround;
        /** Secondes avant le prochain pas ; 0 ou moins = pas immédiat. */
        float cooldown;

        Walker(boolean onGround) {
            this.wasOnGround = onGround;
        }
    }
}
