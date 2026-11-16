package com.thronerush.input.command;

import com.thronerush.model.Fighter;

/** Action demandée par un contrôleur, appliquée à un combattant (pattern Command). */
public interface Command {
    /** Applique l'action au combattant donné. */
    void execute(Fighter fighter);
}
