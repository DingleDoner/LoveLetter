package loveletter.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import loveletter.logic.Game;
import loveletter.model.CharacterCard;
import loveletter.model.Player;

/**
 * Smarter opponent. It knows which cards are still unseen (not in its hand, not discarded, not removed
 * face up) and treats an opponent's hidden card as a random draw from them. Every possible move gets a
 * score from the odds and the best one is played.
 */
public class DeductionBot implements BotStrategy {
    private static final double FORBIDDEN = -1000;

    private final Random random;

    public DeductionBot(Random random) {
        this.random = random;
    }

    @Override
    public Move chooseMove(Game game, Player self) {
        int[] unseen = game.countUnseenCards(self);
        int total = 0;
        for (int count : unseen) total += count;

        Move best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (CharacterCard card : game.getPlayableCards(self)) {
            CharacterCard kept = otherCard(self, card);
            List<Player> targets = game.getValidTargets(self, card);
            if (targets.isEmpty()) {
                double score = score(card, kept, false, unseen, total, 0) + noise();
                if (score > bestScore) {
                    bestScore = score;
                    best = new Move(card, null, 0);
                }
                continue;
            }
            for (Player target : targets) {
                int guess = card.needsGuess() ? bestGuess(unseen) : 0;
                double score = score(card, kept, target == self, unseen, total, guess)
                        + 0.3 * target.getTokens() + noise();
                if (score > bestScore) {
                    bestScore = score;
                    best = new Move(card, target, guess);
                }
            }
        }
        return best;
    }

    private double noise() {
        return random.nextDouble() * 0.1; // breaks ties randomly
    }

    private static CharacterCard otherCard(Player self, CharacterCard played) {
        List<CharacterCard> rest = new ArrayList<>(self.getHand());
        rest.remove(played);
        return rest.get(0);
    }

    /** The unseen card (2-8) that is most likely to be in an opponent's hand. */
    private static int bestGuess(int[] unseen) {
        int best = 2;
        for (int v = 2; v < unseen.length; v++) {
            if (unseen[v] >= unseen[best]) best = v;
        }
        return best;
    }

    private static double probability(int[] unseen, int total, int value) {
        return total == 0 ? 0 : (double) unseen[value] / total;
    }

    private double score(CharacterCard card, CharacterCard kept, boolean onSelf, int[] unseen, int total, int guess) {
        if (card.eliminatesWhenDiscarded()) return FORBIDDEN;
        // Slight preference to keep the stronger card.
        double base = 0.4 * (kept.getValue() - card.getValue());
        switch (card.getValue()) {
            case 1: // Guard
                return base + 2 + 25 * probability(unseen, total, guess);
            case 2: // Priest
                return base + 2.5;
            case 3: { // Baron
                double win = 0;
                double lose = 0;
                for (int v = 1; v < unseen.length; v++) {
                    if (v < kept.getValue()) win += probability(unseen, total, v);
                    if (v > kept.getValue()) lose += probability(unseen, total, v);
                }
                return base + 1 + 12 * (win - lose);
            }
            case 4: // Handmaid
                return base + 5;
            case 5: // Prince
                if (onSelf) {
                    if (kept.eliminatesWhenDiscarded()) return FORBIDDEN;
                    return base + 1.5 + 0.7 * (5 - kept.getValue());
                }
                return base + 3 + 30 * probability(unseen, total, 8);
            case 6: { // King
                if (kept.eliminatesWhenDiscarded()) return FORBIDDEN;
                double expected = 0;
                for (int v = 1; v < unseen.length; v++) expected += v * probability(unseen, total, v);
                return base + 1 + 1.5 * (expected - kept.getValue());
            }
            default: // Countess
                return base + 2;
        }
    }
}
