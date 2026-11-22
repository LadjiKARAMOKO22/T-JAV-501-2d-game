package com.thronerush.input.command;
import com.thronerush.model.Fighter;

/** Accroupit le combattant ou le redresse (pattern Command). */
public class CrouchCommand implements Command {
    /** {@code true} pour s'accroupir, {@code false} pour se redresser. */
    private final boolean down;

    /**
     * Crée une demande de changement de garde basse.
     *
     * @param down {@code true} pour s'accroupir, {@code false} pour se redresser
     */
    public CrouchCommand(boolean down) {
        this.down = down;
    }

    /** Demande au modèle de s'accroupir ou de se redresser. */
    @Override
    public void execute(Fighter fighter) {
        fighter.crouch(down);
    }

    /** {@return true si la commande accroupit, false si elle redresse} */
    public boolean isDown() {
        return down;
    }
}
