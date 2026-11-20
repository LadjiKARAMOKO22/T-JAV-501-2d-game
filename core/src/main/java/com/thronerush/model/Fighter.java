package com.thronerush.model;

/**
 * Contrat d'un combattant, utilisé par les commandes, les règles et la vue. Java pur, sans LibGDX.
 * Les classes de combattant ne sont nommées qu'à leur création ({@link FighterClass}) et pour choisir
 * leurs planches de sprites : partout ailleurs on manipule un Fighter, sans instanceof.
 * Aucun setter : les seules modifications sont des intentions de joueur ou des décisions des règles.
 */
public interface Fighter {

    // --- Intentions du joueur (commandes) ; le combattant décide si son état les permet ---

    /** @param direction -1 pour la gauche, 0 pour s'arrêter, +1 pour la droite */
    void move(int direction);

    void jump();

    /** @param down true pour s'accroupir, false pour se redresser */
    void crouch(boolean down);

    /** @param height hauteur du coup, obligatoire */
    void attack(AttackHeight height);

    void roll();

    // --- Cycle de vie et décisions des règles ---

    /** Fait avancer la simulation d'une image : minuteurs, axe X, puis axe Y. */
    void update(float delta);

    /** @return false si le combattant était déjà mort, true pour un nouveau décès */
    boolean die();

    /** Replace le combattant vivant au sol, sans protection (voir {@link #protect()}). */
    void respawn(float x, float y, boolean facingRight);

    /** Protège le combattant après une réapparition consécutive à une mort. */
    void protect();

    /** Applique une parade décidée par l'arbitre : recul borné et blocage des commandes. */
    void applyParry(float displacement, float duration, float minX, float maxX);

    /** Maintient la hurtbox entière entre deux bords autorisés. */
    void constrainTo(float left, float right);

    // --- Lectures (règles et vue) ---

    boolean isOnGround();

    /** @return zone vulnérable dans le monde, selon la posture */
    Box getHurtbox();

    /** @return zone de lame dans le monde pendant la phase active, sinon null */
    Box getAttackHitbox();

    /** @return caractéristiques immuables du personnage */
    FighterStats getStats();

    float getX();

    float getY();

    boolean isFacingRight();

    boolean isMoving();

    boolean isRising();

    boolean isFalling();

    boolean isCrouching();

    boolean isRolling();

    boolean isAttacking();

    /** @return hauteur du coup en cours, ou null hors attaque */
    AttackHeight getAttackHeight();

    /** @return secondes écoulées depuis le début du coup, horloge du renderer */
    float getAttackElapsed();

    /** @return phase du coup en cours au tempo du personnage, ou NONE hors attaque */
    AttackPhase getAttackPhase();

    /** @return true tant que le coup précédent recharge : un nouveau coup serait refusé */
    boolean isAttackCoolingDown();

    /** @return numéro du dernier coup accepté, pour ne résoudre chaque coup qu'une fois */
    long getAttackSequence();

    boolean isParryBlocked();

    boolean isDead();

    float getDeathElapsed();

    /** @return génération de vie, change à chaque réapparition */
    long getLifeSequence();

    boolean isProtected();

    float getProtectionRemaining();

    /** @return true si le corps touche une zone mortelle de l'arène */
    boolean isInDeathZone();
}
