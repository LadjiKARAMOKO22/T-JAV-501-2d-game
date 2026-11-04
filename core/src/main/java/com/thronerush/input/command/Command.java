package com.thronerush.input.command;

import com.thronerush.model.Knight;

/** Action demandée par un contrôleur, appliquée à un chevalier (pattern Command). */
public interface Command {
    /** Applique l'action au chevalier donné. */
    void execute(Knight knight);
}
