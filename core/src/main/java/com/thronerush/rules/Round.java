package com.thronerush.rules;

import java.util.function.Consumer;

import com.thronerush.model.Arena;
import com.thronerush.model.Fighter;

/**
 * Une manche, vue de l'extérieur du paquet {@code rules} (pattern Façade). Java pur, sans LibGDX.
 * L'écran de jeu lui transmet le temps écoulé et lit l'état du {@link Match} : il ne sait rien
 * de la boucle de combat, de l'arbitre ni des règles de mort, qui restent internes au paquet.
 *
 * <p>Ordre des règles, fixé ici une seule fois :
 * <ol>
 *   <li>à chaque sous-pas de combat : limites d'écran ({@link Referee}), puis délai et placement
 *       des morts à l'épée ({@link DeathRules}) ;</li>
 *   <li>après chaque coup ou parade : mort éventuelle, puis limites d'écran ;</li>
 *   <li>une fois par image : chutes, puis caméra, replacement et victoire ;</li>
 *   <li>à la victoire : la manche est comptée dans la série.</li>
 * </ol>
 */
public final class Round {
    /** État du match de cette manche : priorité, écran, réapparition et gagnant. */
    private final Match match = new Match();
    /** Série en cours, qui reçoit le vainqueur de la manche. */
    private final RoundSeries series;
    /** Numéro de cette manche dans la série, à partir de 1. */
    private final int number;
    /** Règles des morts et des réapparitions. */
    private final DeathRules deaths;
    /** Règles de progression d'écran et de victoire. */
    private final Referee referee;
    /** Boucle de simulation du combat, en sous-pas. */
    private final CombatLoop loop;

    /**
     * Prépare une manche : ses règles sont créées neuves, rien ne traverse d'une manche à l'autre.
     *
     * @param first combattant J1
     * @param second combattant J2
     * @param arena décor de la manche, avec ses zones mortelles et ses trônes
     * @param arenaWidth largeur totale de la carte, en pixels
     * @param respawnY hauteur des pieds à la réapparition après une chute (celle des points de spawn)
     * @param series série en cours, qui reçoit le vainqueur de la manche
     * @param events reçoit chaque coup et chaque parade une seule fois (sons, journal)
     * @throws IllegalArgumentException si {@code arena} ou {@code series} vaut {@code null}
     */
    public Round(Fighter first, Fighter second, Arena arena, float arenaWidth, float respawnY,
                 RoundSeries series, Consumer<CombatResult> events) {
        if (arena == null || series == null) {
            throw new IllegalArgumentException("arène et série obligatoires");
        }
        this.series = series;
        this.number = series.getCurrentRound();
        RespawnPolicy respawnPolicy = new RespawnPolicy(respawnY);
        deaths = new DeathRules(match, first, second, arena.getSolids(), arena.getDeathZones(), respawnPolicy);
        referee = new Referee(match, first, second, arena.getGoals(), arenaWidth, respawnPolicy);
        // Arbitre de combat neuf à chaque manche : aucune mémoire d'impact ne traverse un redémarrage.
        loop = new CombatLoop(first, second, new CombatResolver(), arenaWidth,
                new MatchRules(deaths, referee), events);
    }

    /**
     * Simule une image de jeu non suspendue. Ne fait plus rien une fois la manche gagnée.
     *
     * @param delta secondes à simuler ; l'appelant le plafonne pour qu'un combattant ne traverse pas un solide
     */
    public void advance(float delta) {
        if (match.isOver()) return;
        loop.advance(delta);
        referee.update(deaths.handleFalls());
        if (match.isOver()) series.recordWin(match.getWinner());
    }

    /** {@return état du match, en lecture seule hors du paquet {@code rules} (HUD, caméra)} */
    public Match getMatch() {
        return match;
    }

    /** {@return numéro de cette manche dans la série, à partir de 1} */
    public int getNumber() {
        return number;
    }

    /** {@return true dès qu'un joueur a atteint son trône} */
    public boolean isOver() {
        return match.isOver();
    }

    /**
     * Branche les règles de match sur la boucle de combat, dans l'ordre décrit plus haut.
     *
     * @param deaths règles des morts et des réapparitions
     * @param referee règles de progression d'écran et de victoire
     */
    private record MatchRules(DeathRules deaths, Referee referee) implements RoundRules {
        @Override
        public void afterStep(float step) {
            referee.constrainProgression();
            deaths.update(step);
        }

        @Override
        public void afterExchange(CombatResult result) {
            deaths.handleCombat(result);
            referee.constrainProgression();
        }

        @Override
        public boolean isWaiting() {
            return deaths.isWaitingForRespawn();
        }
    }
}
