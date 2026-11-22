package com.thronerush.model;

/**
 * Fabrique de combattants pour les tests, qui passe par {@link FighterClass} comme le jeu.
 * Elle garde des appels courts (sol plat, orientation par défaut) et fournit un troisième profil,
 * {@link #LONG_REACH}, qui n'existe pas dans le jeu : il prouve qu'un nouveau combattant se résume à des stats.
 */
public final class Fighters {
    /** Stats du chevalier, avec une lame deux fois plus longue. */
    public static final FighterStats LONG_REACH = withReach(FighterClass.KNIGHT.getStats(),
            2f * FighterClass.KNIGHT.getStats().reach());

    private Fighters() {
    }

    /** Chevalier tourné vers la droite sur un sol plat infini à la hauteur {@code groundY}. */
    public static Fighter knight(float x, float y, float groundY) {
        return knight(x, y, groundY, true);
    }

    /** Chevalier sur un sol plat infini à la hauteur {@code groundY}. */
    public static Fighter knight(float x, float y, float groundY, boolean facingRight) {
        return knight(x, y, facingRight, Arena.flatGround(groundY));
    }

    public static Fighter knight(float x, float y, boolean facingRight, Arena arena) {
        return FighterClass.KNIGHT.create(x, y, facingRight, arena);
    }

    public static Fighter spearman(float x, float y, boolean facingRight, Arena arena) {
        return FighterClass.SPEARMAN.create(x, y, facingRight, arena);
    }

    /** Combattant aux stats {@link #LONG_REACH}. */
    public static Fighter longReach(float x, float y, boolean facingRight, Arena arena) {
        return new StandardFighter(x, y, facingRight, arena, LONG_REACH);
    }

    /** @return copie de {@code base} dont seule la portée change */
    public static FighterStats withReach(FighterStats base, float reach) {
        return new FighterStats(base.runSpeed(), base.jumpSpeed(), base.rollSpeed(), base.rollDuration(),
                base.attackFrameDuration(), base.attackCooldown(), reach, base.standingBox(), base.loweredBox());
    }
}
