package com.thronerush.view.input;

/**
 * Entrée logique d'une manette, indépendante du modèle (Xbox, PlayStation, Switch...).
 * Les boutons de façade sont nommés par leur position, comme sur une manette Xbox :
 * A en bas, B à droite, X à gauche, Y en haut.
 * Les directions regroupent la croix directionnelle et le stick gauche.
 */
public enum PadInput {
    LEFT, RIGHT, UP, DOWN,
    /** Bouton du bas (A Xbox, Croix PlayStation). */
    A,
    /** Bouton de droite (B Xbox, Rond PlayStation). */
    B,
    /** Bouton de gauche (X Xbox, Carré PlayStation). */
    X,
    /** Bouton du haut (Y Xbox, Triangle PlayStation). */
    Y,
    L1, R1, START, BACK
}
