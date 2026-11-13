package com.thronerush.model;

/**
 * Timings métier communs au modèle et au renderer, sans dépendance à LibGDX.
 * Chaque image dure 1/12 s : six images donnent 0,50 s, quatre environ 0,33 s.
 */
public enum AttackHeight {
    HIGH(2, 2, 2), MID(1, 2, 1), LOW(1, 2, 1);
    public static final float FRAME_DURATION = 1f / 12f;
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

    /** @return durée totale en secondes, partagée avec tous les combattants. */
    public float getDuration() { return getFrameCount() * FRAME_DURATION; }

    /**
     * Convertit le temps écoulé en phase ; une frontière appartient à la phase suivante.
     * @param elapsed secondes depuis le début du coup
     * @return NONE lorsque la durée totale est atteinte
     */
    public AttackPhase phaseAt(float elapsed) {
        if (elapsed < preparation * FRAME_DURATION) return AttackPhase.PREPARATION;
        if (elapsed < (preparation + active) * FRAME_DURATION) return AttackPhase.ACTIVE;
        return elapsed < getDuration() ? AttackPhase.RECOVERY : AttackPhase.NONE;
    }
}
