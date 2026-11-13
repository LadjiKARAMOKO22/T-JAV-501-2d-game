package com.thronerush.view.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.thronerush.config.GameConfig;
import com.thronerush.model.Fighter;
import com.thronerush.model.Knight;
import com.thronerush.model.AttackHeight;
import java.util.EnumMap;
import java.util.Map;

/** Dessine un chevalier animé à partir d'une planche de sprites FreeKnight. */
public class KnightRenderer implements FighterRenderer {
    private static final int FRAME_WIDTH = 120;
    private static final int FRAME_HEIGHT = 80;
    private static final float FRAME_DURATION = 0.1f;

    private final Texture idleSheet;
    private final Texture runSheet;
    private final Texture crouchSheet;
    private final Texture rollSheet;
    private final Texture jumpSheet;
    private final Texture fallSheet;
    /** Mort sans déplacement : son mouvement ne doit pas contredire la position du modèle. */
    private final Texture deathSheet;
    private final Animation<TextureRegion> death;
    private long renderedLife;


    private final Animation<TextureRegion> idle;
    private final Animation<TextureRegion> run;
    private final Animation<TextureRegion> crouch;
    private final Animation<TextureRegion> roll;
    private final Animation<TextureRegion> jump;
    private final Animation<TextureRegion> fall;
    /** Animation jouée à l'image précédente, pour détecter un changement. */
    private Animation<TextureRegion> currentAnimation;
    private float stateTime;
    /** Ressources de coups possédées par ce renderer et indexées par hauteur métier. */
    private final Map<AttackHeight, Texture> attackSheets = new EnumMap<>(AttackHeight.class);
    private final Map<AttackHeight, Animation<TextureRegion>> attacks = new EnumMap<>(AttackHeight.class);

    /** @param colour dossier de couleur : "colour1" pour J1, "colour2" pour J2 */
    public KnightRenderer(String colour) {
        idleSheet = new Texture("characters/knight/" + colour + "/_Idle.png");
        TextureRegion[] frames = TextureRegion.split(idleSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        idle = new Animation<>(FRAME_DURATION, frames);
        idle.setPlayMode(Animation.PlayMode.LOOP);

        runSheet = new Texture("characters/knight/" + colour + "/_Run.png");
        TextureRegion[] runFrames = TextureRegion.split(runSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        run = new Animation<>(FRAME_DURATION, runFrames);
        run.setPlayMode(Animation.PlayMode.LOOP);

        crouchSheet = new Texture("characters/knight/" + colour + "/_CrouchFull.png");
        TextureRegion[] crouchFrames = TextureRegion.split(crouchSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        crouch = new Animation<>(FRAME_DURATION, crouchFrames);
        crouch.setPlayMode(Animation.PlayMode.NORMAL);

        rollSheet = new Texture("characters/knight/" + colour + "/_Roll.png");
        TextureRegion[] rollFrames = TextureRegion.split(rollSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        roll = new Animation<>(Knight.STATS.rollDuration() / rollFrames.length, rollFrames);
        roll.setPlayMode(Animation.PlayMode.NORMAL);

        jumpSheet = new Texture("characters/knight/" + colour + "/_Jump.png");
        TextureRegion[] jumpFrames = TextureRegion.split(jumpSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        jump = new Animation<>(FRAME_DURATION, jumpFrames);
        jump.setPlayMode(Animation.PlayMode.NORMAL);

        fallSheet = new Texture("characters/knight/" + colour + "/_JumpFallInbetween.png");
        TextureRegion[] fallFrames = TextureRegion.split(fallSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        fall = new Animation<>(FRAME_DURATION, fallFrames);
        fall.setPlayMode(Animation.PlayMode.NORMAL);
        deathSheet = new Texture("characters/knight/" + colour + "/_DeathNoMovement.png");
        death = new Animation<>(FRAME_DURATION, TextureRegion.split(deathSheet, FRAME_WIDTH, FRAME_HEIGHT)[0]);
        death.setPlayMode(Animation.PlayMode.NORMAL); // La dernière image reste affichée, sans boucle.
        // Même découpage que les animations existantes, avec la durée partagée du combat.
        loadAttack(colour, AttackHeight.HIGH, "_Attack2NoMovement.png");
        loadAttack(colour, AttackHeight.MID, "_AttackNoMovement.png");
        loadAttack(colour, AttackHeight.LOW, "_CrouchAttack.png");

    }

    /**
     * Dessine le chevalier, pieds posés sur sa position (bas de l'image, centre horizontal).
     * Choisit l'animation selon son mouvement et le retourne s'il regarde à gauche.
     */
    @Override
    public void draw(SpriteBatch batch, float delta, Fighter knight) {
        // Une mort et une réapparition peuvent survenir entre deux dessins (grand delta).
        // La génération de vie réinitialise alors aussi l'ancienne animation de repos.
        if (renderedLife != knight.getLifeSequence()) {
            renderedLife = knight.getLifeSequence();
            currentAnimation = null;
            stateTime = 0f;
        }
        Animation<TextureRegion> animation;
        // L'attaque verrouille les actions : son animation est donc prioritaire.
        if (knight.isDead()) {
            animation = death;
        } else if (knight.isAttacking()) {
            animation = attacks.get(knight.getAttackHeight());
        } else if (knight.isRolling()) {
            animation = roll;
        } 
        else if (knight.isRising()) {
            animation = jump;
        }
        else if (knight.isFalling()) {
            animation = fall;
        }
        else if (knight.isCrouching()) {
            animation = crouch;
        } else if (knight.isMoving()) {
            animation = run;
        } else {
            animation = idle;
        }

        if (animation != currentAnimation) {
            // Nouvelle animation : on la démarre à sa première image.
            currentAnimation = animation;
            stateTime = 0f;
        }
        // Une seule horloge pour le coup : pas de dérive du rendu, même en pause.
        // Les mouvements existants gardent leur propre temps d'animation.
        if (knight.isDead()) stateTime = knight.getDeathElapsed();
        else if (knight.isAttacking()) stateTime = knight.getAttackElapsed();
        else stateTime += delta;
        TextureRegion frame = animation.getKeyFrame(stateTime);
        if (isBlinkedOut(knight)) return;   // l'animation avance quand même pendant le clignotement

        if (knight.isFacingRight()) {
            batch.draw(frame, knight.getX() - FRAME_WIDTH / 2f, knight.getY(), FRAME_WIDTH, FRAME_HEIGHT);
        } else {
            // Largeur négative : l'image est dessinée en miroir, vers la gauche depuis x.
            batch.draw(frame, knight.getX() + FRAME_WIDTH / 2f, knight.getY(), -FRAME_WIDTH, FRAME_HEIGHT);
        }
    }

    /**
     * Clignotement de protection : alterne une phase visible et une phase cachée de
     * {@link GameConfig#RESPAWN_BLINK_PERIOD} secondes, en commençant visible.
     * Calculé depuis le minuteur du modèle, donc figé pendant la pause.
     */
    private static boolean isBlinkedOut(Fighter knight) {
        if (!knight.isProtected()) return false;
        float elapsed = GameConfig.RESPAWN_PROTECTION - knight.getProtectionRemaining();
        return (int) (elapsed / GameConfig.RESPAWN_BLINK_PERIOD) % 2 == 1;
    }

    /**
     * Charge une planche d'attaque avec le découpage existant et vérifie son nombre d'images.
     * @param colour dossier de couleur du chevalier
     * @param height hauteur qui permettra de retrouver l'animation
     * @param file planche à une ligne de cellules 120 x 80
     */
    private void loadAttack(String colour, AttackHeight height, String file) {
        Texture sheet = new Texture("characters/knight/" + colour + "/" + file);
        if (sheet.getWidth() != height.getFrameCount() * FRAME_WIDTH || sheet.getHeight() != FRAME_HEIGHT) {
            sheet.dispose();
            throw new IllegalArgumentException("Dimensions de planche incorrectes : " + file);
        }
        TextureRegion[] frames = TextureRegion.split(sheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        Animation<TextureRegion> animation = new Animation<>(AttackHeight.FRAME_DURATION, frames);
        animation.setPlayMode(Animation.PlayMode.NORMAL); // un passage, sans boucle
        attackSheets.put(height, sheet);
        attacks.put(height, animation);
    }

    @Override
    public void dispose() {
        idleSheet.dispose();
        runSheet.dispose();
        crouchSheet.dispose();
        rollSheet.dispose();
        deathSheet.dispose();
        // Libération des trois nouvelles textures lorsque l'écran de jeu est fermé.
        for (Texture sheet : attackSheets.values()) sheet.dispose();
    }
}
