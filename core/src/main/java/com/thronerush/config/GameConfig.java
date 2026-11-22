package com.thronerush.config;

/**
 * Constantes de gameplay partagées par le modèle, les règles et la vue.
 * Les valeurs propres à un personnage (vitesses, boîtes) sont dans {@link com.thronerush.model.FighterStats}.
 */
public final class GameConfig {
    /** Largeur d'un écran de l'arène, en pixels de map (calque « ecrans » de castle.tmx). */
    public static final float SCREEN_WIDTH = 640f;
    /** Nombre d'écrans de chaque côté de l'écran central 0 : les index vont de -3 à +3. */
    public static final int SCREENS_PER_SIDE = 3;
    /** Nombre total d'écrans de l'arène. */
    public static final int SCREEN_COUNT = 2 * SCREENS_PER_SIDE + 1;

    /** Délai maximal avant la réapparition d'un combattant tué, en secondes. */
    public static final float RESPAWN_DELAY = 3f;
    /** Délai de réapparition après un premier décès à l'épée, en secondes. */
    public static final float RESPAWN_INITIAL_DELAY = 1f;
    /** Délai ajouté par décès consécutif, jusqu'au plafond {@link #RESPAWN_DELAY}, en secondes. */
    public static final float RESPAWN_DELAY_INCREMENT = 0.5f;
    /** Marge entre le corps du réapparu et le bord d'écran où il réapparaît. */
    public static final float RESPAWN_EDGE_MARGIN = 32f;
    /** Durée pendant laquelle un combattant réapparu après une mort ne peut ni attaquer ni être touché, en secondes. */
    public static final float RESPAWN_PROTECTION = 1f;
    /** Demi-période du clignotement pendant la protection, en secondes. */
    public static final float RESPAWN_BLINK_PERIOD = 0.1f;
    /** Durée d'affichage du texte « FIGHT » au début du match, en secondes. */
    public static final float FIGHT_BANNER_DURATION = 1f;

    /** Gravité de la physique, en pixels de map par seconde carrée. */
    public static final float GRAVITY = 900f;
    /**
     * Durée maximale d'une image envoyée au modèle, en secondes. Au-delà (fenêtre déplacée, ralentissement),
     * un combattant pourrait se déplacer de plus que l'épaisseur d'un solide (16 px) et le traverser.
     */
    public static final float MAX_FRAME_DELTA = 1f / 30f;

    /** Classe de constantes : aucune instance. */
    private GameConfig() {
    }
}
