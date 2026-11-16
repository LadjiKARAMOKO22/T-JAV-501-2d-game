package com.thronerush.view.audio;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Fighter;
import com.thronerush.rules.CombatResult;

/**
 * Bruits d'épée :
 * <ul>
 *   <li>début d'une attaque : un son fixe par hauteur (haute, moyenne, basse), voir {@link Swing} ;</li>
 *   <li>coup qui touche ({@link CombatResult.Type#HIT}) : la lame qui tranche ;</li>
 *   <li>parade ({@link CombatResult.Type#PARRY}) : le choc métallique des deux lames.</li>
 * </ul>
 * Le début d'attaque est détecté par la vue grâce au compteur de coups du modèle
 * ({@link Fighter#getAttackSequence()}), dans l'image même où la touche est appuyée ;
 * les touches et parades viennent des décisions de l'arbitre. Le modèle ne connaît pas le son.
 */
public class CombatSounds {
    private static final String FOLDER = "music/sounds_effects/weapon/";
    private static final String WOOSH_FILE = "268226__xxchr0nosxx__woosh-2.wav";
    private static final String SWISH_FILE = "877976__qvantor__swish-swipe-short.wav";

    /**
     * Son propre à chaque attaque, toujours le même : le joueur reconnaît le coup à l'oreille.
     * {@code pitch} : 1 = hauteur d'origine, plus petit = plus grave.
     */
    private enum Swing {
        /** Coup haut, ample et lourd. */
        HIGH(WOOSH_FILE, 0.9f),
        /** Coup moyen, rapide et sec. */
        MID(SWISH_FILE, 1f),
        /** Coup bas, balayage au ras du sol : même lame que le moyen, en plus grave. */
        LOW(SWISH_FILE, 0.75f);

        private final String file;
        private final float pitch;

        Swing(String file, float pitch) {
            this.file = file;
            this.pitch = pitch;
        }

        static Swing of(AttackHeight height) {
            return switch (height) {
                case HIGH -> HIGH;
                case MID -> MID;
                case LOW -> LOW;
            };
        }
    }

    private static final String HIT_FILE = "54427377-sword-slash-476148.wav";
    private static final String PARRY_FILE = "536104__eminyildirim__sword-hit-heavy.wav";

    private static final float SWING_VOLUME = 0.5f;
    private static final float HIT_VOLUME = 0.8f;
    private static final float PARRY_VOLUME = 0.7f;
    /** Variation de hauteur des touches et parades (pas des swings), pour éviter un son mécanique. */
    private static final float PITCH_SPREAD = 0.08f;

    private final AudioSettings settings;
    /** Un fichier n'est chargé qu'une fois, même s'il sert à deux attaques. */
    private final Map<String, Sound> loaded = new HashMap<>();
    private final Map<Swing, Sound> swings = new EnumMap<>(Swing.class);
    private final Sound hit;
    private final Sound parry;
    /**
     * Dernier numéro de coup entendu, par combattant. Le modèle l'incrémente à chaque coup accepté :
     * un coup qui en suit un autre sans pause est donc détecté aussi.
     */
    private final Map<Fighter, Long> lastAttack = new IdentityHashMap<>();

    /** @param settings réglages du joueur ; le volume des effets est relu à chaque son */
    public CombatSounds(AudioSettings settings) {
        this.settings = settings;
        for (Swing swing : Swing.values()) swings.put(swing, load(swing.file));
        hit = load(HIT_FILE);
        parry = load(PARRY_FILE);
    }

    private Sound load(String file) {
        return loaded.computeIfAbsent(file, f -> Gdx.audio.newSound(Gdx.files.internal(FOLDER + f)));
    }

    /**
     * À appeler à chaque image de jeu (pas en pause) : joue le swing quand une attaque commence.
     * @param pan position stéréo du combattant, de -1 (gauche) à 1 (droite)
     */
    public void update(Fighter fighter, float pan) {
        long attack = fighter.getAttackSequence();
        Long before = lastAttack.put(fighter, attack);
        // Première image : on mémorise sans jouer, aucun coup n'a encore été donné.
        if (before != null && attack != before && fighter.isAttacking()) {
            Swing swing = Swing.of(fighter.getAttackHeight());
            play(swings.get(swing), SWING_VOLUME, swing.pitch, pan);
        }
    }

    /**
     * Joue le son d'une décision de l'arbitre.
     * @param pan position stéréo de l'échange, de -1 (gauche) à 1 (droite)
     */
    public void onCombat(CombatResult result, float pan) {
        switch (result.type()) {
            case HIT -> play(hit, HIT_VOLUME, variedPitch(), pan);
            case PARRY -> play(parry, PARRY_VOLUME, variedPitch(), pan);
            default -> { }
        }
    }

    private static float variedPitch() {
        return 1f + MathUtils.random(-PITCH_SPREAD, PITCH_SPREAD);
    }

    private void play(Sound sound, float volume, float pitch, float pan) {
        float finalVolume = volume * settings.effectsVolume();
        if (finalVolume <= 0f) return;
        sound.play(finalVolume, pitch, MathUtils.clamp(pan, -1f, 1f));
    }

    public void dispose() {
        // Chaque fichier une seule fois : swings, touche et parade sont tous dans « loaded ».
        for (Sound sound : loaded.values()) sound.dispose();
    }
}
