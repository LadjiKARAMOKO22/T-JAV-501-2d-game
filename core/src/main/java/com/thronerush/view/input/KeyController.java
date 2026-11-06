package com.thronerush.view.input;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.thronerush.model.AttackHeight;
import com.thronerush.input.command.AttackCommand;
import com.thronerush.input.Controller;
import com.thronerush.input.command.Command;
import com.thronerush.input.command.CrouchCommand;
import com.thronerush.input.command.JumpCommand;
import com.thronerush.input.command.MoveCommand;
import com.thronerush.input.command.RollCommand;

/** Lit le clavier à chaque image et le traduit en commandes. */
public class KeyController implements Controller {
    private final int leftKey;
    private final int rightKey;
    private final int crouchKey;
    private final int rollKey;
    private final int jumpKey;
    /** Les deux attaques sont configurées par instance, comme les mouvements. LOW utilise crouchKey. */
    private final int midAttackKey;
    private final int highAttackKey;

    /**
     * @param leftKey  touche pour aller à gauche (constante de {@link com.badlogic.gdx.Input.Keys})
     * @param rightKey touche pour aller à droite
     * @param crouchKey touche pour s'accroupir
     * @param rollKey touche pour roulade
     * @param jumpKey touche pour sauter
     */
    public KeyController(int leftKey, int rightKey, int crouchKey, int rollKey, int jumpKey) {
        this(leftKey, rightKey, crouchKey, rollKey, jumpKey, Input.Keys.F, Input.Keys.R);
    }

    /**
     * Configure toutes les touches sans changer la logique des commandes (même Strategy pour J1/J2).
     * Le constructeur à cinq paramètres reste disponible et conserve F/R pour les appels existants.
     * @param leftKey déplacement gauche
     * @param rightKey déplacement droite
     * @param crouchKey accroupissement, aussi utilisé pour choisir LOW au lieu de MID
     * @param rollKey roulade
     * @param jumpKey saut
     * @param midAttackKey attaque moyenne, ou basse si crouchKey est maintenue
     * @param highAttackKey attaque haute, prioritaire si les deux attaques arrivent ensemble
     */
    public KeyController(int leftKey, int rightKey, int crouchKey, int rollKey, int jumpKey,
                         int midAttackKey, int highAttackKey) {
        this.midAttackKey = midAttackKey;
        this.highAttackKey = highAttackKey;
        this.leftKey = leftKey;
        this.rightKey = rightKey;
        this.crouchKey = crouchKey;
        this.rollKey = rollKey;
        this.jumpKey = jumpKey;
    }

    /**
     * Les coups précèdent les mouvements pour les verrouiller dans la même image.
     * La touche haute prime sur la moyenne ; la touche accroupie est lue immédiatement pour choisir LOW.
     * isKeyJustPressed empêche la répétition lorsque la touche d’attaque reste maintenue.
     */
    @Override
    public List<Command> poll() {
        List<Command> commands = new ArrayList<>();
        // Chaque contrôleur ne lit que sa configuration ; aucun état clavier n’est consommé pour l’autre joueur.
        boolean crouchDown = Gdx.input.isKeyPressed(crouchKey);
        if (Gdx.input.isKeyJustPressed(highAttackKey)) {
            commands.add(new AttackCommand(AttackHeight.HIGH));
        } else if (Gdx.input.isKeyJustPressed(midAttackKey)) {
            commands.add(new AttackCommand(crouchDown ? AttackHeight.LOW : AttackHeight.MID));
        }
        int direction = 0;
        if (Gdx.input.isKeyPressed(leftKey)) direction -= 1;
        if (Gdx.input.isKeyPressed(rightKey)) direction += 1;
        if (Gdx.input.isKeyJustPressed(rollKey)) {
            commands.add(new RollCommand());
        }
        if (Gdx.input.isKeyJustPressed(jumpKey)) {
            commands.add(new JumpCommand());
        }
        commands.add(new MoveCommand(direction));
        commands.add(new CrouchCommand(crouchDown));
        return commands;
    }
}
