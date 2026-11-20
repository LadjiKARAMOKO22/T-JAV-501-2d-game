package com.thronerush.model;

/**
 * Classes de combattant proposées avant le match. Java pur, sans LibGDX.
 * Avec les sous-classes elles-mêmes, c'est le seul endroit qui nomme {@link Knight} et {@link Spearman} :
 * le reste du jeu crée un combattant par {@link #create} et le manipule comme un {@link Fighter}.
 *
 * <p>Pour ajouter une classe : écrire la sous-classe d'{@link AbstractFighter}, déposer ses planches dans
 * {@code assets/characters/<id>/colour1} et {@code colour2}, puis ajouter une ligne ici.
 */
public enum FighterClass {
    KNIGHT("knight", "CHEVALIER", "+ COUPS RAPIDES", "- PORTEE COURTE", Knight::new),
    SPEARMAN("spearman", "LANCIER", "+ LONGUE PORTEE", "- COUPS LENTS", Spearman::new);

    private final String id;
    private final String title;
    private final String strength;
    private final String weakness;
    private final Factory factory;

    FighterClass(String id, String title, String strength, String weakness, Factory factory) {
        this.id = id;
        this.title = title;
        this.strength = strength;
        this.weakness = weakness;
        this.factory = factory;
    }

    /**
     * Crée un combattant de cette classe.
     * @param x axe horizontal du personnage, lu depuis son point d'apparition
     * @param y bas de la cellule du sprite
     * @param facingRight orientation de départ
     * @param arena décor de la partie
     */
    public Fighter create(float x, float y, boolean facingRight, Arena arena) {
        return factory.create(x, y, facingRight, arena);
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

    /** Signature commune aux constructeurs des combattants concrets. */
    @FunctionalInterface
    private interface Factory {
        Fighter create(float x, float y, boolean facingRight, Arena arena);
    }
}
