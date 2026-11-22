package com.thronerush.model;

/**
 * Classes de combattant proposées avant le match. Java pur, sans LibGDX.
 * Une classe n'est qu'un identifiant et des {@link FighterStats} : tous les combattants partagent le même code
 * ({@link StandardFighter}), et le reste du jeu les crée par {@link #create} puis les manipule
 * comme des {@link Fighter}, sans jamais savoir de quelle classe ils sont.
 *
 * <p>Pour ajouter une classe : déposer ses planches dans {@code assets/characters/<id>/colour1}
 * et {@code colour2}, ajouter une ligne ici, puis ses textes dans {@code view.ui.FighterLabel}
 * (le compilateur refuse de construire le jeu tant qu'ils manquent).
 */
public enum FighterClass {
    KNIGHT("knight", FighterStats.of(1f / 12f, 0f, 44f)),
    SPEARMAN("spearman", FighterStats.of(1f / 8f, 0.45f, 55f));

    private final String id;
    private final FighterStats stats;

    FighterClass(String id, FighterStats stats) {
        this.id = id;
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

    /** @return vitesses, tempo, portée et corps de cette classe */
    public FighterStats getStats() {
        return stats;
    }
}
