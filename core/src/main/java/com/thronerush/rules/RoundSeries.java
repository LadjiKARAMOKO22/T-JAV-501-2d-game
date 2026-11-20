package com.thronerush.rules;

import com.thronerush.model.PlayerId;

/**
 * Série de manches au meilleur de N : chaque manche est un {@link Match} complet (le premier sur son trône),
 * et le premier joueur à remporter la majorité des manches gagne la partie. Java pur, sans LibGDX.
 */
public final class RoundSeries {
    private final int rounds;
    /** Manches gagnées, indexées par l'identité du joueur. */
    private final int[] wins = new int[PlayerId.values().length];
    private PlayerId champion;

    /** @param rounds nombre de manches, impair et positif (1, 3, 5...) */
    public RoundSeries(int rounds) {
        if (rounds < 1 || rounds % 2 == 0) {
            throw new IllegalArgumentException("nombre de manches impair et positif attendu : " + rounds);
        }
        this.rounds = rounds;
    }

    /** @return manches à gagner pour remporter une série de {@code rounds} manches */
    public static int winsNeeded(int rounds) {
        return rounds / 2 + 1;
    }

    /** Enregistre le vainqueur de la manche qui vient de se terminer. */
    public void recordWin(PlayerId winner) {
        if (winner == null) {
            throw new IllegalArgumentException("winner ne peut pas être null");
        }
        if (isOver()) {
            throw new IllegalStateException("la série est déjà terminée");
        }
        wins[winner.ordinal()]++;
        if (wins[winner.ordinal()] == winsNeeded()) {
            champion = winner;
        }
    }

    public int getRounds() {
        return rounds;
    }

    public int winsNeeded() {
        return winsNeeded(rounds);
    }

    public int getWins(PlayerId player) {
        return wins[player.ordinal()];
    }

    /** @return numéro de la manche en cours, à partir de 1 */
    public int getCurrentRound() {
        return wins[PlayerId.P1.ordinal()] + wins[PlayerId.P2.ordinal()] + 1;
    }

    public boolean isOver() {
        return champion != null;
    }

    /** @return le vainqueur de la série, ou null tant qu'elle continue */
    public PlayerId getChampion() {
        return champion;
    }
}
