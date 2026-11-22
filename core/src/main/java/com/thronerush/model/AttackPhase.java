package com.thronerush.model;

/** Phases exposées par un Fighter ; NONE indique l'absence de coup. Aucun dégât n'est calculé ici. */
public enum AttackPhase {
    /** Aucun coup en cours. */
    NONE,
    /** Armé du coup : la lame ne touche pas encore, l'attaquant est engagé. */
    PREPARATION,
    /** Images où la lame peut toucher ou être parée. */
    ACTIVE,
    /** Retour en garde : la lame ne touche plus, le coup n'est pas encore fini. */
    RECOVERY
}
