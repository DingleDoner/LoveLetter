package loveletter.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import loveletter.logic.Game;
import loveletter.model.CharacterCard;
import loveletter.model.Player;

/** Easy opponent: plays random legal cards, but never throws away the Princess on purpose. */
public class RandomBot implements BotStrategy {
    private final Random random;

    public RandomBot(Random random) {
        this.random = random;
    }

    @Override
    public Move chooseMove(Game game, Player self) {
        List<CharacterCard> options = new ArrayList<>(game.getPlayableCards(self));
        List<CharacterCard> safe = options.stream().filter(c -> !c.eliminatesWhenDiscarded()).toList();
        if (!safe.isEmpty()) options = new ArrayList<>(safe);

        CharacterCard card = options.get(random.nextInt(options.size()));
        Player target = null;
        int guess = 0;
        List<Player> targets = game.getValidTargets(self, card);
        if (!targets.isEmpty()) {
            target = targets.get(random.nextInt(targets.size()));
            if (card.needsGuess()) guess = 2 + random.nextInt(7);
        }
        return new Move(card, target, guess);
    }
}
