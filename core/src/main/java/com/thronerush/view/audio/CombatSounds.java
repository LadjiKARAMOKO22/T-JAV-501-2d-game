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
    /** Dossier des sons d'arme, relatif au dossier assets. */
    private static final String FOLDER = "music/sounds_effects/weapon/";
    /** Souffle ample, utilisé pour le coup haut. */
    private static final String WOOSH_FILE = "268226__xxchr0nosxx__woosh-2.wav";
    /** Sifflement court, utilisé pour les coups moyen et bas. */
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

        /** Fichier du son, dans {@link #FOLDER}. */
        private final String file;
        /** Hauteur de lecture : 1 = hauteur d'origine, plus petit = plus grave. */
        private final float pitch;

        /**
         * Associe un fichier et une hauteur de lecture.
         *
         * @param file fichier du son, dans {@link #FOLDER}
         * @param pitch hauteur de lecture
         */
        Swing(String file, float pitch) {
            this.file = file;
            this.pitch = pitch;
        }

        /**
         * Son d'une hauteur de coup.
         *
         * @param height hauteur du coup qui commence
         * @return son associé
         */
        static Swing of(AttackHeight height) {
            return switch (height) {
                case HIGH -> HIGH;
                case MID -> MID;
                case LOW -> LOW;
            };
        }
    }

    /** Lame qui tranche, joué quand un coup touche. */
    private static final String HIT_FILE = "54427377-sword-slash-476148.wav";
    /** Choc métallique, joué à la parade. */
    private static final String PARRY_FILE = "536104__eminyildirim__sword-hit-heavy.wav";

    /** Volume de base d'un début d'attaque. */
    private static final float SWING_VOLUME = 0.5f;
    /** Volume de base d'un coup qui touche. */
    private static final float HIT_VOLUME = 0.8f;
    /** Volume de base d'une parade. */
    private static final float PARRY_VOLUME = 0.7f;
    /** Variation de hauteur des touches et parades (pas des swings), pour éviter un son mécanique. */
    private static final float PITCH_SPREAD = 0.08f;

    /** Réglages du joueur ; le volume des effets est relu à chaque son. */
    private final AudioSettings settings;
    /** Un fichier n'est chargé qu'une fois, même s'il sert à deux attaques. */
    private final Map<String, Sound> loaded = new HashMap<>();
    /** Son de début d'attaque, par hauteur. */
    private final Map<Swing, Sound> swings = new EnumMap<>(Swing.class);
    /** Son d'un coup qui touche. */
    private final Sound hit;
    /** Son d'une parade. */
    private final Sound parry;
    /**
     * Dernier numéro de coup entendu, par combattant. Le modèle l'incrémente à chaque coup accepté :
     * un coup qui en suit un autre sans pause est donc détecté aussi.
     */
    private final Map<Fighter, Long> lastAttack = new IdentityHashMap<>();

    /**
     * Charge tous les sons d'arme.
     *
     * @param settings réglages du joueur ; le volume des effets est relu à chaque son
     */
    public CombatSounds(AudioSettings settings) {
        this.settings = settings;
        for (Swing swing : Swing.values()) swings.put(swing, load(swing.file));
        hit = load(HIT_FILE);
        parry = load(PARRY_FILE);
    }

    /**
     * Charge un fichier, ou réutilise le son déjà chargé.
     *
     * @param file nom du fichier, dans {@link #FOLDER}
     * @return son prêt à jouer
     */
    private Sound load(String file) {
        return loaded.computeIfAbsent(file, f -> Gdx.audio.newSound(Gdx.files.internal(FOLDER + f)));
    }

    /**
     * À appeler à chaque image de jeu (pas en pause) : joue le swing quand une attaque commence.
     *
     * @param fighter combattant à écouter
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
     *
     * @param result décision de l'arbitre ; seuls HIT et PARRY font du bruit
     * @param pan position stéréo de l'échange, de -1 (gauche) à 1 (droite)
     */
    public void onCombat(CombatResult result, float pan) {
        switch (result.type()) {
            case HIT -> play(hit, HIT_VOLUME, variedPitch(), pan);
            case PARRY -> play(parry, PARRY_VOLUME, variedPitch(), pan);
            default -> { }
        }
    }

    /** {@return hauteur de lecture tirée autour de 1, à {@link #PITCH_SPREAD} près} */
    private static float variedPitch() {
        return 1f + MathUtils.random(-PITCH_SPREAD, PITCH_SPREAD);
    }

    /**
     * Joue un son au volume des effets ; rien si ce volume est nul.
     *
     * @param sound son à jouer
     * @param volume volume de base, avant le réglage du joueur
     * @param pitch hauteur de lecture, 1 = hauteur d'origine
     * @param pan position stéréo, ramenée entre -1 et 1
     */
    private void play(Sound sound, float volume, float pitch, float pan) {
        float finalVolume = volume * settings.effectsVolume();
        if (finalVolume <= 0f) return;
        sound.play(finalVolume, pitch, MathUtils.clamp(pan, -1f, 1f));
    }

    /** Libère tous les sons chargés. */
    public void dispose() {
        // Chaque fichier une seule fois : swings, touche et parade sont tous dans « loaded ».
        for (Sound sound : loaded.values()) sound.dispose();
    }
}
