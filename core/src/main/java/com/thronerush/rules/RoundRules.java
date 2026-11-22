package com.thronerush.rules;

/**
 * Règles de match que la {@link CombatLoop} applique entre deux sous-pas de simulation.
 * La boucle ne connaît que ce contrat : elle ignore qui décide des morts ou de la progression.
 * Java pur, sans LibGDX.
 */
interface RoundRules {
    /** Combat seul, sans règles de match : aucun kill, aucune réapparition, aucune limite d'écran. */
    RoundRules NONE = new RoundRules() {
        @Override public void afterStep(float step) { }
        @Override public void afterExchange(CombatResult result) { }
        @Override public boolean isWaiting() { return false; }
    };

    /**
     * Appelée après chaque sous-pas de simulation des deux combattants.
     *
     * @param step durée du sous-pas qui vient d'être simulé, en secondes
     */
    void afterStep(float step);

    /**
     * Appelée après chaque coup ou parade résolu, avant la notification des événements.
     *
     * @param result coup ou parade que la boucle vient de résoudre
     */
    void afterExchange(CombatResult result);

    /** {@return true si un délai en cours impose des sous-pas courts pour ne pas rater son expiration} */
    boolean isWaiting();
}
