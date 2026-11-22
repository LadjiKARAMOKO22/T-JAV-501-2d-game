package com.thronerush.view.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.thronerush.config.GameConfig;
import com.thronerush.model.AttackHeight;
import com.thronerush.model.Fighter;
import com.thronerush.model.FighterClass;
import com.thronerush.model.FighterStats;
import com.thronerush.model.PlayerId;
import java.util.EnumMap;
import java.util.Map;

/**
 * Dessine un combattant animé à partir de ses planches de sprites (cellules 120x80, une ligne par animation).
 * Sert à tout personnage dont le dossier suit le découpage du pack FreeKnight : chevalier, lancier…
 * Les durées qui dépendent du modèle (roulade, tempo des coups) viennent de ses {@link FighterStats}.
 */
public class SpriteSheetRenderer implements FighterRenderer {
    /** Largeur d'une cellule des planches du pack FreeKnight, partagée avec l'aperçu du choix des classes. */
    public static final int FRAME_WIDTH = 120;
    /** Hauteur d'une cellule des planches du pack FreeKnight. */
    public static final int FRAME_HEIGHT = 80;
    /** Durée d'une image des animations de mouvement, en secondes. */
    public static final float FRAME_DURATION = 0.1f;

    /** Planche de l'attente. */
    private final Texture idleSheet;
    /** Planche de la course. */
    private final Texture runSheet;
    /** Planche de l'accroupissement. */
    private final Texture crouchSheet;
    /** Planche de la roulade. */
    private final Texture rollSheet;
    /** Planche de la montée d'un saut. */
    private final Texture jumpSheet;
    /** Planche de la chute. */
    private final Texture fallSheet;
    /** Mort sans déplacement : son mouvement ne doit pas contredire la position du modèle. */
    private final Texture deathSheet;
    /** Animation de mort, jouée une fois puis figée sur sa dernière image. */
    private final Animation<TextureRegion> death;
    /** Choc de parade : sans déplacement, affiché pendant le blocage décidé par le modèle. */
    private final Texture hitSheet;
    /** Animation du choc de parade. */
    private final Animation<TextureRegion> hit;
    /** Génération de vie dessinée en dernier, pour repartir de zéro après une réapparition. */
    private long renderedLife;

    /** Animation d'attente, en boucle. */
    private final Animation<TextureRegion> idle;
    /** Animation de course, en boucle. */
    private final Animation<TextureRegion> run;
    /** Animation d'accroupissement, jouée une fois. */
    private final Animation<TextureRegion> crouch;
    /** Animation de roulade, calée sur la durée de roulade du modèle. */
    private final Animation<TextureRegion> roll;
    /** Animation de montée d'un saut. */
    private final Animation<TextureRegion> jump;
    /** Animation de chute. */
    private final Animation<TextureRegion> fall;
    /** Animation jouée à l'image précédente, pour détecter un changement. */
    private Animation<TextureRegion> currentAnimation;
    /** Secondes écoulées dans l'animation en cours. */
    private float stateTime;
    /** Ressources de coups possédées par ce renderer et indexées par hauteur métier. */
    private final Map<AttackHeight, Texture> attackSheets = new EnumMap<>(AttackHeight.class);
    /** Animation de chaque hauteur de coup, au tempo du personnage. */
    private final Map<AttackHeight, Animation<TextureRegion>> attacks = new EnumMap<>(AttackHeight.class);

    /** Dossier des planches de ce personnage dans cette couleur, terminé par « / ». */
    private final String folder;

    /**
     * Charge toutes les planches d'un personnage dans la couleur de son joueur.
     *
     * @param type classe du personnage, qui donne son dossier de sprites
     * @param player joueur qui le contrôle, qui donne sa couleur
     * @param stats caractéristiques du combattant dessiné, pour caler la roulade et les coups sur le modèle
     */
    public SpriteSheetRenderer(FighterClass type, PlayerId player, FighterStats stats) {
        folder = folderOf(type, player);
        idleSheet = new Texture(folder + "_Idle.png");
        TextureRegion[] frames = TextureRegion.split(idleSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        idle = new Animation<>(FRAME_DURATION, frames);
        idle.setPlayMode(Animation.PlayMode.LOOP);

        runSheet = new Texture(folder + "_Run.png");
        TextureRegion[] runFrames = TextureRegion.split(runSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        run = new Animation<>(FRAME_DURATION, runFrames);
        run.setPlayMode(Animation.PlayMode.LOOP);

        crouchSheet = new Texture(folder + "_CrouchFull.png");
        TextureRegion[] crouchFrames = TextureRegion.split(crouchSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        crouch = new Animation<>(FRAME_DURATION, crouchFrames);
        crouch.setPlayMode(Animation.PlayMode.NORMAL);

        rollSheet = new Texture(folder + "_Roll.png");
        TextureRegion[] rollFrames = TextureRegion.split(rollSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        roll = new Animation<>(stats.rollDuration() / rollFrames.length, rollFrames);
        roll.setPlayMode(Animation.PlayMode.NORMAL);

        jumpSheet = new Texture(folder + "_Jump.png");
        TextureRegion[] jumpFrames = TextureRegion.split(jumpSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        jump = new Animation<>(FRAME_DURATION, jumpFrames);
        jump.setPlayMode(Animation.PlayMode.NORMAL);

        fallSheet = new Texture(folder + "_JumpFallInbetween.png");
        TextureRegion[] fallFrames = TextureRegion.split(fallSheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        fall = new Animation<>(FRAME_DURATION, fallFrames);
        fall.setPlayMode(Animation.PlayMode.NORMAL);
        deathSheet = new Texture(folder + "_DeathNoMovement.png");
        death = new Animation<>(FRAME_DURATION, TextureRegion.split(deathSheet, FRAME_WIDTH, FRAME_HEIGHT)[0]);
        death.setPlayMode(Animation.PlayMode.NORMAL); // La dernière image reste affichée, sans boucle.
        hitSheet = new Texture(folder + "_Hit.png");
        hit = new Animation<>(FRAME_DURATION, TextureRegion.split(hitSheet, FRAME_WIDTH, FRAME_HEIGHT)[0]);
        hit.setPlayMode(Animation.PlayMode.NORMAL);
        // Même découpage que les animations existantes, au tempo de coup du personnage.
        loadAttack(AttackHeight.HIGH, "_Attack2NoMovement.png", stats.attackFrameDuration());
        loadAttack(AttackHeight.MID, "_AttackNoMovement.png", stats.attackFrameDuration());
        loadAttack(AttackHeight.LOW, "_CrouchAttack.png", stats.attackFrameDuration());

    }

    /**
     * Dossier des planches d'une classe dans la couleur d'un joueur.
     *
     * @param type classe du personnage
     * @param player joueur qui le contrôle
     * @return dossier relatif au dossier assets, terminé par « / » : colour1 pour J1, colour2 pour J2
     */
    public static String folderOf(FighterClass type, PlayerId player) {
        return "characters/" + type.getId() + "/" + player.select("colour1", "colour2") + "/";
    }

    /**
     * Dessine le combattant, pieds posés sur sa position (bas de l'image, centre horizontal).
     * Choisit l'animation selon son mouvement et le retourne s'il regarde à gauche.
     */
    @Override
    public void draw(SpriteBatch batch, float delta, Fighter fighter) {
        // Une mort et une réapparition peuvent survenir entre deux dessins (grand delta).
        // La génération de vie réinitialise alors aussi l'ancienne animation de repos.
        if (renderedLife != fighter.getLifeSequence()) {
            renderedLife = fighter.getLifeSequence();
            currentAnimation = null;
            stateTime = 0f;
        }
        Animation<TextureRegion> animation;
        // L'attaque verrouille les actions : son animation est donc prioritaire.
        if (fighter.isDead()) {
            animation = death;
        } else if (fighter.isParryBlocked()) {
            // La parade annule le coup et bloque les commandes : le choc reste affiché jusqu'au déblocage.
            animation = hit;
        } else if (fighter.isAttacking()) {
            animation = attacks.get(fighter.getAttackHeight());
        } else if (fighter.isRolling()) {
            animation = roll;
        } 
        else if (fighter.isRising()) {
            animation = jump;
        }
        else if (fighter.isFalling()) {
            animation = fall;
        }
        else if (fighter.isCrouching()) {
            animation = crouch;
        } else if (fighter.isMoving()) {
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
        if (fighter.isDead()) stateTime = fighter.getDeathElapsed();
        else if (fighter.isAttacking()) stateTime = fighter.getAttackElapsed();
        else stateTime += delta;
        TextureRegion frame = animation.getKeyFrame(stateTime);
        if (isBlinkedOut(fighter)) return;   // l'animation avance quand même pendant le clignotement

        if (fighter.isFacingRight()) {
            batch.draw(frame, fighter.getX() - FRAME_WIDTH / 2f, fighter.getY(), FRAME_WIDTH, FRAME_HEIGHT);
        } else {
            // Largeur négative : l'image est dessinée en miroir, vers la gauche depuis x.
            batch.draw(frame, fighter.getX() + FRAME_WIDTH / 2f, fighter.getY(), -FRAME_WIDTH, FRAME_HEIGHT);
        }
    }

    /**
     * Clignotement de protection : alterne une phase visible et une phase cachée de
     * {@link GameConfig#RESPAWN_BLINK_PERIOD} secondes, en commençant visible.
     * Calculé depuis le minuteur du modèle, donc figé pendant la pause.
     *
     * @param fighter combattant dessiné
     * @return {@code true} pendant la phase cachée du clignotement
     */
    private static boolean isBlinkedOut(Fighter fighter) {
        if (!fighter.isProtected()) return false;
        float elapsed = GameConfig.RESPAWN_PROTECTION - fighter.getProtectionRemaining();
        return (int) (elapsed / GameConfig.RESPAWN_BLINK_PERIOD) % 2 == 1;
    }

    /**
     * Charge une planche d'attaque avec le découpage existant et vérifie son nombre d'images.
     *
     * @param height hauteur qui permettra de retrouver l'animation
     * @param file planche à une ligne de cellules 120 x 80
     * @param frameDuration durée d'une image : celle du modèle, pour que la lame dessinée suive la hitbox
     */
    private void loadAttack(AttackHeight height, String file, float frameDuration) {
        Texture sheet = new Texture(folder + file);
        if (sheet.getWidth() != height.getFrameCount() * FRAME_WIDTH || sheet.getHeight() != FRAME_HEIGHT) {
            sheet.dispose();
            throw new IllegalArgumentException("Dimensions de planche incorrectes : " + file);
        }
        TextureRegion[] frames = TextureRegion.split(sheet, FRAME_WIDTH, FRAME_HEIGHT)[0];
        Animation<TextureRegion> animation = new Animation<>(frameDuration, frames);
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
        jumpSheet.dispose();
        fallSheet.dispose();
        deathSheet.dispose();
        hitSheet.dispose();
        // Libération des trois nouvelles textures lorsque l'écran de jeu est fermé.
        for (Texture sheet : attackSheets.values()) sheet.dispose();
    }
}
