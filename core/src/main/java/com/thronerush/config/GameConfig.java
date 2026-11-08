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
    /** Distance visée devant le prioritaire et marge entre le corps et le bord d'écran. */
    public static final float RESPAWN_DISTANCE = 200f;
    public static final float RESPAWN_EDGE_MARGIN = 32f;
    /** Durée d'affichage du texte « FIGHT » au début du match, en secondes. */
    public static final float FIGHT_BANNER_DURATION = 1f;

    /** Vitesse de saut d'un chevalier, en pixels de map par seconde. */
    public static final float JUMP_SPEED = 360f;
    /** Gravité de la physique, en pixels de map par seconde carrée. */
    public static final float GRAVITY = 900f;

    private GameConfig() {
    }
}
