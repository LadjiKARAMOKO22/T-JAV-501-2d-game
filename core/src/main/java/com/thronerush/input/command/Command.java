package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Action demandée par un contrôleur, appliquée à un combattant (pattern Command). */
public interface Command {
    /**
     * Applique l'action au combattant donné.
     *
     * @param fighter combattant qui reçoit l'action ; son modèle décide si son état la permet
     */
    void execute(Fighter fighter);
}
