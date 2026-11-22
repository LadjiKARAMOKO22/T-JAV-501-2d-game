package com.thronerush.view.render;

import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.thronerush.model.Arena;
import com.thronerush.model.Box;
import com.thronerush.model.Fighter;

/**
 * Affichage de debug des zones de jeu (F1), sans influence sur la simulation :
 * <ul>
 *   <li>décor : vert pour les solides, jaune pour les plateformes, magenta pour les zones mortelles ;</li>
 *   <li>combattants : bleu pour le corps vulnérable, rouge pour la lame pendant la phase active.</li>
 * </ul>
 * Caché au départ. Les zones sont dessinées avec la caméra du monde, exactement comme les sprites.
 */
public class DebugBoxRenderer {
    /** Décor physique de la manche. */
    private final Arena arena;
    /** Combattants dont on affiche les zones. */
    private final List<Fighter> fighters;
    /** {@code true} quand les zones sont affichées (touche F1). */
    private boolean visible;

    /**
     * Prépare l'affichage des zones d'une manche ; il est caché au départ.
     *
     * @param arena décor physique de la manche
     * @param fighters combattants dont on affiche les zones
     */
    public DebugBoxRenderer(Arena arena, List<Fighter> fighters) {
        this.arena = arena;
        this.fighters = List.copyOf(fighters);
    }

    /** Affiche ou cache les zones. */
    public void toggle() {
        visible = !visible;
    }

    /**
     * Dessine les zones si elles sont visibles. Les batchs doivent être fermés : aucun begin/end imbriqué.
     * Le ShapeRenderer appartient au jeu : il n'est ni créé ni libéré ici.
     *
     * @param shapes pinceau de formes du jeu, fermé
     * @param camera caméra du monde
     */
    public void draw(ShapeRenderer shapes, OrthographicCamera camera) {
        if (!visible) return;
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawAll(shapes, arena.getSolids(), Color.GREEN);
        drawAll(shapes, arena.getPlatforms(), Color.YELLOW);
        drawAll(shapes, arena.getDeathZones(), Color.MAGENTA);
        for (Fighter fighter : fighters) drawFighter(shapes, fighter);
        shapes.end();
    }

    /**
     * Dessine le contour d'une liste de rectangles.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param boxes rectangles à dessiner
     * @param color couleur des contours
     */
    private void drawAll(ShapeRenderer shapes, List<Box> boxes, Color color) {
        shapes.setColor(color);
        for (Box box : boxes) drawOutline(shapes, box);
    }

    /**
     * Zones d'un combattant vivant ; un cadavre n'est plus une zone de combat.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param fighter combattant à dessiner
     */
    private void drawFighter(ShapeRenderer shapes, Fighter fighter) {
        if (fighter.isDead()) return;
        shapes.setColor(Color.BLUE);
        drawOutline(shapes, fighter.getHurtbox());
        Box attack = fighter.getAttackHitbox();
        if (attack != null) {
            shapes.setColor(Color.RED);
            drawOutline(shapes, attack);
        }
    }

    /**
     * Contour intérieur de 1 pixel monde. Quatre bandes pleines évitent les limites de largeur de ligne
     * de certains pilotes OpenGL.
     *
     * @param shapes pinceau de formes, ouvert en mode Filled
     * @param box rectangle à dessiner, en coordonnées monde
     */
    private void drawOutline(ShapeRenderer shapes, Box box) {
        float thickness = Math.min(1f, Math.min(box.width(), box.height()) / 2f);
        shapes.rect(box.x(), box.y(), box.width(), thickness);
        shapes.rect(box.x(), box.y() + box.height() - thickness, box.width(), thickness);
        shapes.rect(box.x(), box.y(), thickness, box.height());
        shapes.rect(box.x() + box.width() - thickness, box.y(), thickness, box.height());
    }
}
