package com.thronerush.view.input;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.thronerush.input.Controller;
import com.thronerush.input.command.AttackCommand;
import com.thronerush.input.command.Command;
import com.thronerush.input.command.CrouchCommand;
import com.thronerush.input.command.JumpCommand;
import com.thronerush.input.command.MoveCommand;
import com.thronerush.input.command.RollCommand;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.PlayerId;

/** Lit le clavier à chaque image et le traduit en commandes, selon les touches choisies par le joueur. */
public class KeyController implements Controller {
    /** Table de touches partagée avec l'écran des contrôles. */
    private final KeyBindings bindings;
    /** Joueur dont on lit les touches. */
    private final PlayerId player;

    /**
     * Crée le contrôleur clavier d'un joueur.
     *
     * @param bindings table partagée : une touche changée dans le menu s'applique sans recréer le contrôleur
     * @param player   joueur dont on lit les touches
     */
    public KeyController(KeyBindings bindings, PlayerId player) {
        this.bindings = bindings;
        this.player = player;
    }

    /**
     * Les coups précèdent les mouvements pour les verrouiller dans la même image.
     * L'attaque haute prime sur la moyenne ; l'accroupissement transforme l'attaque moyenne en attaque basse.
     * isKeyJustPressed empêche la répétition lorsque la touche d'attaque reste maintenue.
     */
    @Override
    public List<Command> poll() {
        List<Command> commands = new ArrayList<>();
        boolean crouching = held(Action.CROUCH);
        if (pressed(Action.ATTACK_HIGH)) {
            commands.add(new AttackCommand(AttackHeight.HIGH));
        } else if (pressed(Action.ATTACK_MID)) {
            commands.add(new AttackCommand(crouching ? AttackHeight.LOW : AttackHeight.MID));
        }
        if (pressed(Action.ROLL)) {
            commands.add(new RollCommand());
        }
        if (pressed(Action.JUMP)) {
            commands.add(new JumpCommand());
        }
        int direction = (held(Action.RIGHT) ? 1 : 0) - (held(Action.LEFT) ? 1 : 0);
        commands.add(new MoveCommand(direction));
        commands.add(new CrouchCommand(crouching));
        return commands;
    }

    /**
     * Indique si la touche d'une action est maintenue.
     *
     * @param action action testée
     * @return {@code true} tant que sa touche est enfoncée
     */
    private boolean held(Action action) {
        return Gdx.input.isKeyPressed(bindings.keyOf(player, action));
    }

    /**
     * Indique si la touche d'une action vient d'être pressée, sans répétition.
     *
     * @param action action testée
     * @return {@code true} seulement à l'image où la touche est enfoncée
     */
    private boolean pressed(Action action) {
        return Gdx.input.isKeyJustPressed(bindings.keyOf(player, action));
    }
}
