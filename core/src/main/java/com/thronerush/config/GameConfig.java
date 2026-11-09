package com.thronerush.config;

/** Constantes de gameplay partagées par le modèle, les règles et la vue. */
public final class GameConfig {
    /** Vitesse de course d'un chevalier, en pixels de map par seconde. */
    public static final float RUN_SPEED = 120f;
    /** Vitesse de roulé-boulé d'un chevalier, en pixels de map par seconde. */
    public static final float ROLL_SPEED = 200f;
    /** Durée d'un roulé-boulé, en secondes. */
    public static final float ROLL_DURATION = 0.6f;

    /** Largeur d'un écran de l'arène, en pixels de map (calque « ecrans » de castle.tmx). */
    public static final float SCREEN_WIDTH = 640f;
    /** Nombre d'écrans de chaque côté de l'écran central 0 : les index vont de -3 à +3. */
    public static final int SCREENS_PER_SIDE = 3;
    /** Nombre total d'écrans de l'arène. */
    public static final int SCREEN_COUNT = 2 * SCREENS_PER_SIDE + 1;

    /** Délai maximal avant la réapparition d'un chevalier tué, en secondes. */
    public static final float RESPAWN_DELAY = 3f;
    /** Premier décès, augmentation par décès consécutif et plafond (RESPAWN_DELAY). */
    public static final float RESPAWN_INITIAL_DELAY = 1f;
    public static final float RESPAWN_DELAY_INCREMENT = 0.5f;
    /** Marge entre le corps du réapparu et le bord d'écran où il réapparaît. */
    public static final float RESPAWN_EDGE_MARGIN = 32f;
    /** Durée pendant laquelle un chevalier réapparu après une chute ne peut ni attaquer ni être touché, en secondes. */
    public static final float RESPAWN_PROTECTION = 1f;
    /** Demi-période du clignotement pendant la protection, en secondes. */
    public static final float RESPAWN_BLINK_PERIOD = 0.1f;
    /** Durée d'affichage du texte « FIGHT » au début du match, en secondes. */
    public static final float FIGHT_BANNER_DURATION = 1f;

    /** Vitesse de saut d'un chevalier, en pixels de map par seconde. */
    public static final float JUMP_SPEED = 360f;
    /** Gravité de la physique, en pixels de map par seconde carrée. */
    public static final float GRAVITY = 900f;
    /**
     * Durée maximale d'une image envoyée au modèle, en secondes. Au-delà (fenêtre déplacée, ralentissement),
     * un chevalier pourrait se déplacer de plus que l'épaisseur d'un solide (16 px) et le traverser.
     */
    public static final float MAX_FRAME_DELTA = 1f / 30f;
    /** Vitesse de chute maximale : évite de traverser un sol de 16 px en une image. */
    public static final float MAX_FALL_SPEED = 600f;

    /** Corps du chevalier face au décor (même taille que sa hurtbox debout), en pixels de map. */
    public static final float BODY_WIDTH = 20f;
    public static final float BODY_HEIGHT = 36f;
    /** Hauteur de marche franchie sans sauter (une tuile), pour les escaliers. */
    public static final float STEP_HEIGHT = 16f;

    private GameConfig() {
    }
}
