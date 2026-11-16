package com.thronerush.model;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Second personnage factice, uniquement pour les tests : mêmes vitesses et même corps que le chevalier,
 * mais des lames deux fois plus longues. Prouve qu'un nouveau combattant se résume à des données.
 */
public class TestFighter extends AbstractFighter {
    /** Stats du chevalier, chaque boîte de lame élargie d'un facteur 2 vers l'avant. */
    public static final FighterStats STATS = longReach(Knight.STATS);

    public TestFighter(float x, float y, boolean facingRight, Arena arena) {
        super(x, y, facingRight, arena, STATS);
    }

    private static FighterStats longReach(FighterStats base) {
        Map<AttackHeight, List<Box>> frames = new EnumMap<>(AttackHeight.class);
        base.attackFrames().forEach((height, boxes) -> frames.put(height, boxes.stream()
                .map(box -> new Box(box.x(), box.y(), 2f * box.width(), box.height()))
                .toList()));
        return new FighterStats(base.runSpeed(), base.jumpSpeed(), base.rollSpeed(), base.rollDuration(), base.attackFrameDuration(), base.attackCooldown(),
                base.standingBox(), base.loweredBox(), frames);
    }
}
