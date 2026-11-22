package com.thronerush.config;

/**
 * Maps jouables, proposées dans l'écran de choix de map.
 * Pour ajouter une map : créer le .tmx dans assets/maps (mêmes calques que castle.tmx), ajouter une ligne ici
 * et lui donner une ambiance dans {@code view.render.ArenaAmbience}.
 */
public enum MapChoice {
    /** Map d'apprentissage : deux fosses et quelques plateformes. */
    CHATEAU("CHATEAU", 1, "2 FOSSES ET PLATEFORMES", "maps/castle.tmx"),
    /** Map intermédiaire : fosses et murets de briques. */
    CRYPTE("CRYPTE", 2, "FOSSES ET BRIQUES", "maps/crypte.tmx"),
    /** Map la plus difficile : grandes fosses et plateformes. */
    DONJON("DONJON", 3, "GRANDES FOSSES ET PLATEFORMES", "maps/donjon.tmx");

    /** Nom affiché dans le menu. */
    private final String title;
    /** Difficulté de 1 (facile) à 3 (difficile). */
    private final int difficulty;
    /** Pièges et obstacles de la map, affichés sous l'aperçu. */
    private final String description;
    /** Chemin du .tmx, relatif au dossier assets. */
    private final String file;

    /**
     * Décrit une map jouable.
     *
     * @param title nom affiché dans le menu
     * @param difficulty difficulté de 1 (facile) à 3 (difficile)
     * @param description pièges et obstacles, affichés sous l'aperçu
     * @param file chemin du .tmx, relatif au dossier assets
     */
    MapChoice(String title, int difficulty, String description, String file) {
        this.title = title;
        this.difficulty = difficulty;
        this.description = description;
        this.file = file;
    }

    /** {@return nom affiché dans le menu} */
    public String getTitle() {
        return title;
    }

    /** {@return difficulté de 1 (facile) à 3 (difficile)} */
    public int getDifficulty() {
        return difficulty;
    }

    /** {@return pièges et obstacles de la map, affichés sous l'aperçu} */
    public String getDescription() {
        return description;
    }

    /** {@return chemin du .tmx, relatif au dossier assets} */
    public String getFile() {
        return file;
    }
}
