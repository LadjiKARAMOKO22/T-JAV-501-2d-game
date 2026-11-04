package com.thronerush.config;

/** Constantes de gameplay partagées par le modèle, les règles et la vue. */
public final class GameConfig {
    /** Vitesse de course d'un chevalier, en pixels de map par seconde. */
    public static final float RUN_SPEED = 120f;
    /** Vitesse de roulé-boulé d'un chevalier, en pixels de map par seconde. */
    public static final float ROLL_SPEED = 200f;
    /** Durée d'un roulé-boulé, en secondes. */
    public static final float ROLL_DURATION = 0.6f;
    private GameConfig() {
    }
}
