package com.thronerush.model;

/**
 * Structure d'un coup, commune au modèle et au renderer, sans dépendance à LibGDX.
 * Elle compte les images de préparation, d'activité et de retour, qui suivent les planches de sprites.
 * La durée d'une image n'est pas ici : c'est le tempo du personnage ({@link FighterStats#attackFrameDuration()}).
 * À 1/12 s par image (chevalier), six images donnent 0,50 s et quatre environ 0,33 s.
 */
public enum AttackHeight {
    HIGH(2, 2, 2), MID(1, 2, 1), LOW(1, 2, 1);
    private final int preparation, active, recovery;

    /** Les paramètres comptent les images de préparation, d'activité et de retour. */
    AttackHeight(int preparation, int active, int recovery) {
        this.preparation = preparation;
        this.active = active;
        this.recovery = recovery;
    }

    /** @return nombre d'images avant la première image active : sert à numéroter les images actives. */
    public int getPreparationFrames() { return preparation; }

    /** @return nombre d'images attendu dans la planche graphique. */
    public int getFrameCount() { return preparation + active + recovery; }

    /**
     * @param frameDuration durée d'une image du personnage, en secondes
     * @return durée totale du coup en secondes
     */
    public float getDuration(float frameDuration) { return getFrameCount() * frameDuration; }

    /**
     * Convertit le temps écoulé en phase ; une frontière appartient à la phase suivante.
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
