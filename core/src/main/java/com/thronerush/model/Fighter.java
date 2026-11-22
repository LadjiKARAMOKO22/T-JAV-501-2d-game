package com.thronerush.model;

/**
 * Contrat d'un combattant, utilisé par les commandes, les règles et la vue. Java pur, sans LibGDX.
 * Les classes de combattant ne sont nommées qu'à leur création ({@link FighterClass}) et pour choisir
 * leurs planches de sprites : partout ailleurs on manipule un Fighter, sans instanceof.
 * Aucun setter : les seules modifications sont des intentions de joueur ou des décisions des règles.
 */
public interface Fighter {

    // --- Intentions du joueur (commandes) ; le combattant décide si son état les permet ---

    /**
     * Fait courir le combattant, ou l'arrête. Ignoré pendant un coup, une parade subie ou la mort.
     *
     * @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite
     */
    void move(int direction);

    /** Lance un saut, seulement au sol et hors coup, roulade ou parade subie. */
    void jump();

    /**
     * Change la garde basse, seulement au sol et hors coup ou parade subie.
     *
     * @param down {@code true} pour s'accroupir, {@code false} pour se redresser
     */
    void crouch(boolean down);

    /**
     * Lance un coup, seulement au sol, hors roulade, protection, recharge ou coup déjà en cours.
     *
     * @param height hauteur du coup, obligatoire
     */
    void attack(AttackHeight height);

    /** Lance une roulade dans le sens du regard, seulement au sol et hors coup ou parade subie. */
    void roll();

    // --- Cycle de vie et décisions des règles ---

    /**
     * Fait avancer la simulation d'une image : minuteurs, axe X, puis axe Y.
     *
     * @param delta durée de l'image, en secondes
     */
    void update(float delta);

    /**
     * Tue le combattant et efface ses actions en cours. Décidé par les règles, jamais par le combattant.
     *
     * @return {@code false} si le combattant était déjà mort, {@code true} pour un nouveau décès
     */
    boolean die();

    /**
     * Replace le combattant vivant au sol, sans protection (voir {@link #protect()}).
     *
     * @param x axe horizontal de réapparition, en coordonnées monde
     * @param y hauteur des pieds, en coordonnées monde
     * @param facingRight {@code true} pour regarder vers la droite
     */
    void respawn(float x, float y, boolean facingRight);

    /** Protège le combattant après une réapparition consécutive à une mort. */
    void protect();

    /**
     * Applique une parade décidée par l'arbitre : recul borné et blocage des commandes.
     *
     * @param displacement recul signé (négatif vers la gauche), en pixels
     * @param duration durée de blocage des commandes, en secondes
     * @param minX première abscisse autorisée pour l'axe du combattant
     * @param maxX dernière abscisse autorisée pour l'axe du combattant
     */
    void applyParry(float displacement, float duration, float minX, float maxX);

    /**
     * Maintient la hurtbox entière entre deux bords autorisés.
     *
     * @param left bord gauche autorisé, en coordonnées monde
     * @param right bord droit autorisé, en coordonnées monde
     */
    void constrainTo(float left, float right);

    // --- Lectures (règles et vue) ---

    /** {@return true si les pieds reposent sur un solide ou sur une plateforme} */
    boolean isOnGround();

    /** {@return zone vulnérable dans le monde, selon la posture} */
    Box getHurtbox();

    /** {@return zone de lame dans le monde pendant la phase active, sinon null} */
    Box getAttackHitbox();

    /** {@return caractéristiques immuables du personnage} */
    FighterStats getStats();

    /** {@return axe horizontal du combattant (centre des pieds), en coordonnées monde} */
    float getX();

    /** {@return hauteur des pieds, en coordonnées monde} */
    float getY();

    /** {@return true si le combattant regarde vers la droite} */
    boolean isFacingRight();

    /** {@return true s'il court : vitesse horizontale non nulle et pas accroupi} */
    boolean isMoving();

    /** {@return true pendant la montée d'un saut} */
    boolean isRising();

    /** {@return true pendant une chute, après un saut ou depuis un bord} */
    boolean isFalling();

    /** {@return true en garde basse} */
    boolean isCrouching();

    /** {@return true pendant une roulade} */
    boolean isRolling();

    /** {@return true pendant les trois phases d'un coup, retour compris} */
    boolean isAttacking();

    /** {@return hauteur du coup en cours, ou null hors attaque} */
    AttackHeight getAttackHeight();

    /** {@return secondes écoulées depuis le début du coup, horloge du renderer} */
    float getAttackElapsed();

    /** {@return phase du coup en cours au tempo du personnage, ou NONE hors attaque} */
    AttackPhase getAttackPhase();

    /** {@return true tant que le coup précédent recharge : un nouveau coup serait refusé} */
    boolean isAttackCoolingDown();

    /** {@return numéro du dernier coup accepté, pour ne résoudre chaque coup qu'une fois} */
    long getAttackSequence();

    /** {@return true tant que les commandes sont ignorées après une parade subie} */
    boolean isParryBlocked();

    /** {@return true entre la mort et la réapparition} */
    boolean isDead();

    /** {@return secondes de simulation depuis la mort, pour l'animation non bouclée} */
    float getDeathElapsed();

    /** {@return génération de vie, change à chaque réapparition} */
    long getLifeSequence();

    /** {@return true pendant la protection de réapparition : il ne peut ni attaquer ni être touché} */
    boolean isProtected();

    /** {@return secondes de protection restantes, 0 si vulnérable (sert aussi au clignotement)} */
    float getProtectionRemaining();

    /** {@return true si le corps touche une zone mortelle de l'arène} */
    boolean isInDeathZone();
}
