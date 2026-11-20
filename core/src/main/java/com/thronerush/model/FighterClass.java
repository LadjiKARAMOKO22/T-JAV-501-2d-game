package com.thronerush.model;

/**
 * Classes de combattant proposées avant le match. Java pur, sans LibGDX.
 * Une classe n'est qu'un nom et des {@link FighterStats} : tous les combattants partagent le même code
 * ({@link StandardFighter}), et le reste du jeu les crée par {@link #create} puis les manipule
 * comme des {@link Fighter}, sans jamais savoir de quelle classe ils sont.
 *
 * <p>Pour ajouter une classe : déposer ses planches dans {@code assets/characters/<id>/colour1}
 * et {@code colour2}, puis ajouter une ligne ici.
 */
public enum FighterClass {
    KNIGHT("knight", "CHEVALIER", "+ COUPS RAPIDES", "- PORTEE COURTE", FighterStats.of(1f / 12f, 0f, 44f)),
    SPEARMAN("spearman", "LANCIER", "+ LONGUE PORTEE", "- COUPS LENTS", FighterStats.of(1f / 8f, 0.45f, 55f));

    private final String id;
    private final String title;
    private final String strength;
    private final String weakness;
    private final FighterStats stats;

    FighterClass(String id, String title, String strength, String weakness, FighterStats stats) {
        this.id = id;
        this.title = title;
        this.strength = strength;
        this.weakness = weakness;
        this.stats = stats;
    }

    /**
     * Crée un combattant de cette classe.
     * @param x axe horizontal du personnage, lu depuis son point d'apparition
     * @param y bas de la cellule du sprite
     * @param facingRight orientation de départ
     * @param arena décor de la partie
     */
    public Fighter create(float x, float y, boolean facingRight, Arena arena) {
        return new StandardFighter(x, y, facingRight, arena, stats);
    }

    /** @return identifiant stable, aussi nom du dossier des sprites dans {@code assets/characters} */
    public String getId() {
        return id;
    }

    /** @return nom affiché dans l'écran de choix */
    public String getTitle() {
        return title;
    }

    /** @return point fort, affiché sous le personnage */
    public String getStrength() {
        return strength;
    }

    /** @return point faible, affiché sous le point fort */
    public String getWeakness() {
        return weakness;
    }

    /** @return vitesses, tempo, portée et corps de cette classe */
    public FighterStats getStats() {
        return stats;
    }
}
