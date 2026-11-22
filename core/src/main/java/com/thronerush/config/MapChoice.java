package com.thronerush.config;

/**
 * Maps jouables, proposées dans l'écran de choix de map.
 * Pour ajouter une map : créer le .tmx dans assets/maps (mêmes calques que castle.tmx), ajouter une ligne ici
 * et lui donner une ambiance dans {@code view.render.ArenaAmbience}.
 */
public enum MapChoice {
    CHATEAU("CHATEAU", 1, "2 FOSSES ET PLATEFORMES", "maps/castle.tmx"),
    CRYPTE("CRYPTE", 2, "FOSSES ET BRIQUES", "maps/crypte.tmx"),
    DONJON("DONJON", 3, "GRANDES FOSSES ET PLATEFORMES", "maps/donjon.tmx");

    private final String title;
    private final int difficulty;
    private final String description;
    private final String file;

    MapChoice(String title, int difficulty, String description, String file) {
        this.title = title;
        this.difficulty = difficulty;
        this.description = description;
        this.file = file;
    }

    /** @return nom affiché dans le menu */
    public String getTitle() {
        return title;
    }

    /** @return difficulté de 1 (facile) à 3 (difficile) */
    public int getDifficulty() {
        return difficulty;
    }

    /** @return pièges et obstacles de la map, affichés sous l'aperçu */
    public String getDescription() {
        return description;
    }

    /** @return chemin du .tmx, relatif au dossier assets */
    public String getFile() {
        return file;
    }
}
