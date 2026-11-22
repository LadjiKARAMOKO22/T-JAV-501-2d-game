package com.thronerush.model;

/**
 * Caractéristiques propres à une classe de combattant : ses vitesses, son tempo, sa portée et son corps.
 * Java pur, sans LibGDX. Deux classes qui ne diffèrent que par des nombres partagent donc le même code
 * ({@link StandardFighter}) : c'est {@link FighterClass} qui associe un jeu de stats à chaque classe.
 *
 * <p>Les boîtes sont locales : ancrées au centre horizontal des pieds, orientées vers la droite,
 * puis placées dans le monde par {@link Box#at}. La lame n'est décrite que par sa portée :
 * sa bande verticale dépend de la hauteur du coup ({@link AttackHeight#blade}), pas du personnage,
 * pour que deux coups de même hauteur se croisent toujours au même niveau.
 *
 * @param runSpeed vitesse de course, en pixels de map par seconde
 * @param jumpSpeed vitesse verticale au décollage, en pixels de map par seconde
 * @param rollSpeed vitesse de roulé-boulé, en pixels de map par seconde
 * @param rollDuration durée d'un roulé-boulé, en secondes
 * @param attackFrameDuration durée d'une image d'attaque, en secondes : plus elle est longue, plus le coup est lent
 * @param attackCooldown délai après la fin d'un coup (fini ou paré) avant d'en relancer un, en secondes ; 0 = aucun
 * @param reach distance entre l'axe du personnage et le bout de sa lame, en pixels, pour toutes les hauteurs
 * @param standingBox corps debout : hurtbox debout ET corps physique contre le décor
 * @param loweredBox hurtbox accroupie ou en roulade
 */
public record FighterStats(float runSpeed, float jumpSpeed, float rollSpeed, float rollDuration,
                           float attackFrameDuration, float attackCooldown, float reach,
                           Box standingBox, Box loweredBox) {

    /** Corps debout commun aux planches 120x80 du pack : 20 px de large, 36 px de haut. */
    public static final Box STANDING_BODY = new Box(-10f, 0f, 20f, 36f);
    /** Corps accroupi ou en roulade commun aux planches du pack : 20 px de large, 22 px de haut. */
    public static final Box LOWERED_BODY = new Box(-10f, 0f, 20f, 22f);

    /** Refuse des stats incomplètes ou incohérentes. */
    public FighterStats {
        if (!(attackFrameDuration > 0f) || Float.isInfinite(attackFrameDuration)) {
            throw new IllegalArgumentException("durée d'image d'attaque strictement positive et finie requise");
        }
        if (!(attackCooldown >= 0f) || Float.isInfinite(attackCooldown)) {
            throw new IllegalArgumentException("temps de recharge positif ou nul et fini requis");
        }
        if (!(reach > 0f) || Float.isInfinite(reach)) {
            throw new IllegalArgumentException("portée strictement positive et finie requise");
        }
        if (standingBox == null || loweredBox == null) {
            throw new IllegalArgumentException("boîtes du personnage obligatoires");
        }
    }

    /**
     * Stats d'un combattant qui garde la mobilité et le corps communs à tout le pack de sprites,
     * et ne se distingue que par son style d'attaque.
     *
     * @param attackFrameDuration durée d'une image d'attaque, en secondes
     * @param attackCooldown délai avant de relancer un coup, en secondes ; 0 = aucun
     * @param reach portée de la lame, en pixels depuis l'axe du personnage
     * @return stats complètes
     */
    public static FighterStats of(float attackFrameDuration, float attackCooldown, float reach) {
        return new FighterStats(120f, 360f, 200f, 0.6f, attackFrameDuration, attackCooldown, reach,
                STANDING_BODY, LOWERED_BODY);
    }

    /**
     * Lame de ce combattant pour une hauteur de coup.
     *
     * @param height hauteur du coup
     * @return lame locale (orientée vers la droite) : la bande verticale de la hauteur, longue de {@link #reach}
     */
    public Box blade(AttackHeight height) {
        return height.blade(reach);
    }
}
