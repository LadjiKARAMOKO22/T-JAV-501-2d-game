package com.thronerush.view.input;

import java.util.ArrayList;
import java.util.List;

import com.thronerush.input.Controller;
import com.thronerush.input.command.AttackCommand;
import com.thronerush.input.command.Command;
import com.thronerush.input.command.CrouchCommand;
import com.thronerush.input.command.JumpCommand;
import com.thronerush.input.command.MoveCommand;
import com.thronerush.input.command.RollCommand;
import com.thronerush.model.AttackHeight;

/**
 * Traduit les actions d'un joueur en commandes, quel que soit le périphérique qui les produit
 * (clavier, manette ou les deux à la fois, voir {@link ActionSource}).
 */
public class PlayerController implements Controller {
    private final ActionSource source;

    /** @param source entrées du joueur ; lue à chaque image, jamais mise en cache */
    public PlayerController(ActionSource source) {
        this.source = source;
    }

    /**
     * Les coups précèdent les mouvements pour les verrouiller dans la même image.
     * L'attaque haute prime sur la moyenne ; l'accroupissement transforme l'attaque moyenne en attaque basse.
     * Les attaques utilisent {@code isPressed} : maintenir le bouton ne répète pas le coup.
     */
    @Override
    public List<Command> poll() {
        List<Command> commands = new ArrayList<>();
        boolean crouching = source.isHeld(Action.CROUCH);
        if (source.isPressed(Action.ATTACK_HIGH)) {
            commands.add(new AttackCommand(AttackHeight.HIGH));
        } else if (source.isPressed(Action.ATTACK_MID)) {
            commands.add(new AttackCommand(crouching ? AttackHeight.LOW : AttackHeight.MID));
        }
        if (source.isPressed(Action.ROLL)) {
            commands.add(new RollCommand());
        }
        if (source.isPressed(Action.JUMP)) {
            commands.add(new JumpCommand());
        }
        int direction = (source.isHeld(Action.RIGHT) ? 1 : 0) - (source.isHeld(Action.LEFT) ? 1 : 0);
        commands.add(new MoveCommand(direction));
        commands.add(new CrouchCommand(crouching));
        return commands;
    }
}
