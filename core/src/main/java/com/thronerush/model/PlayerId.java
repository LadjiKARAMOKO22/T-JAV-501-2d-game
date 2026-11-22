package com.thronerush.model;

/** Identifie un joueur et le sens dans lequel il doit avancer pour gagner. Java pur, sans LibGDX. */
public enum PlayerId {
    /** Joueur 1 : apparaît à gauche, son trône est tout à droite de la map. */
    P1(1, 1),
    /** Joueur 2 : apparaît à droite, son trône est tout à gauche de la map. */
    P2(2, -1);

    /** Numéro affiché à l'écran : 1 ou 2. */
    private final int number;
    /** Sens d'avancée vers le trône : +1 vers la droite, -1 vers la gauche. */
    private final int goalDirection;

    /**
     * Décrit un joueur.
     *
     * @param number numéro affiché à l'écran
     * @param goalDirection +1 si le trône est à droite, -1 s'il est à gauche
     */
    PlayerId(int number, int goalDirection) {
        this.number = number;
        this.goalDirection = goalDirection;
    }

    /** {@return 1 ou 2, tel qu'affiché à l'écran et stocké dans la propriété {@code joueur} de la map} */
    public int getNumber() {
        return number;
    }

    /** {@return +1 si le joueur doit aller vers la droite pour gagner, -1 vers la gauche} */
    public int getGoalDirection() {
        return goalDirection;
    }

    /**
     * Seul endroit qui associe un joueur à « sa » valeur parmi deux (combattant, couleur, état…).
     *
     * @param <T> type des deux valeurs
     * @param forP1 valeur du joueur 1
     * @param forP2 valeur du joueur 2
     * @return forP1 pour P1, forP2 pour P2
     */
    public <T> T select(T forP1, T forP2) {
        return this == P1 ? forP1 : forP2;
    }

    /** {@return l'autre joueur : P2 pour P1, P1 pour P2} */
    public PlayerId opponent() {
        return this == P1 ? P2 : P1;
    }
}
