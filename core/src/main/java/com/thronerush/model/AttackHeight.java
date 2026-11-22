package com.thronerush.model;

/**
 * Structure d'un coup, commune au modèle et au renderer, sans dépendance à LibGDX.
 * Elle compte les images de préparation, d'activité et de retour, qui suivent les planches de sprites,
 * et donne la bande verticale balayée par la lame, mesurée depuis le bas de la cellule 120x80.
 * Ni la durée d'une image ni la longueur de la lame ne sont ici : ce sont le tempo et la portée
 * du personnage ({@link FighterStats#attackFrameDuration()}, {@link FighterStats#reach()}).
 * À 1/12 s par image (chevalier), six images donnent 0,50 s et quatre environ 0,33 s.
 */
public enum AttackHeight {
    /** Coup haut : lent (2 + 2 + 2 images), lame de 2 à 40 px au-dessus des pieds. */
    HIGH(2, 2, 2, 2f, 38f),
    /** Coup moyen : rapide (1 + 2 + 1 images), lame de 0 à 42 px, toute la hauteur du corps debout. */
    MID(1, 2, 1, 0f, 42f),
    /** Coup bas : rapide (1 + 2 + 1 images), lame de 2 à 24 px, à hauteur d'un corps accroupi. */
    LOW(1, 2, 1, 2f, 22f);

    /** Nombre d'images avant la première image active. */
    private final int preparation;
    /** Nombre d'images pendant lesquelles la lame peut toucher. */
    private final int active;
    /** Nombre d'images de retour en garde après la phase active. */
    private final int recovery;
    /** Bas de la lame, en pixels au-dessus des pieds. */
    private final float bladeBottom;
    /** Hauteur de la bande balayée par la lame, en pixels. */
    private final float bladeHeight;

    /**
     * Décrit la structure d'un coup.
     *
     * @param preparation nombre d'images avant la première image active
     * @param active nombre d'images pendant lesquelles la lame peut toucher
     * @param recovery nombre d'images de retour en garde
     * @param bladeBottom bas de la lame, en pixels au-dessus des pieds
     * @param bladeHeight hauteur de la bande balayée par la lame, en pixels
     */
    AttackHeight(int preparation, int active, int recovery, float bladeBottom, float bladeHeight) {
        this.preparation = preparation;
        this.active = active;
        this.recovery = recovery;
        this.bladeBottom = bladeBottom;
        this.bladeHeight = bladeHeight;
    }

    /** {@return nombre d'images avant la première image active : sert à numéroter les images actives} */
    public int getPreparationFrames() { return preparation; }

    /** {@return nombre d'images attendu dans la planche graphique} */
    public int getFrameCount() { return preparation + active + recovery; }

    /**
     * Calcule la durée totale du coup pour le tempo d'un personnage.
     *
     * @param frameDuration durée d'une image du personnage, en secondes
     * @return durée totale du coup en secondes
     */
    public float getDuration(float frameDuration) { return getFrameCount() * frameDuration; }

    /**
     * Lame locale, orientée vers la droite, qui part de l'axe du personnage.
     * Une seule boîte couvre toute la phase active : c'est l'enveloppe du balayage, pas une image précise.
     *
     * @param reach portée du personnage, en pixels
     * @return boîte à placer dans le monde avec {@link Box#at}
     */
    public Box blade(float reach) { return new Box(0f, bladeBottom, reach, bladeHeight); }

    /**
     * Convertit le temps écoulé en phase ; une frontière appartient à la phase suivante.
     *
     * @param elapsed secondes depuis le début du coup
     * @param frameDuration durée d'une image du personnage, en secondes
     * @return NONE lorsque la durée totale est atteinte
     */
    public AttackPhase phaseAt(float elapsed, float frameDuration) {
        if (elapsed < preparation * frameDuration) return AttackPhase.PREPARATION;
        if (elapsed < (preparation + active) * frameDuration) return AttackPhase.ACTIVE;
        return elapsed < getDuration(frameDuration) ? AttackPhase.RECOVERY : AttackPhase.NONE;
    }
}
