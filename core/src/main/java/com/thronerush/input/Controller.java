package com.thronerush.input;

import java.util.List;

import com.thronerush.input.command.Command;

/**
 * Décide des actions d'un combattant à chaque image (pattern Strategy).
 * Le clavier et l'IA en sont deux implémentations interchangeables.
 */
public interface Controller {
    /** {@return les commandes à appliquer pour cette image, jamais {@code null}} */
    List<Command> poll();
}
