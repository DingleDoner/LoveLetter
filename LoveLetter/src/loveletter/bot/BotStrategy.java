package loveletter.bot;

import loveletter.logic.Game;
import loveletter.model.Player;

/** A computer player's brain. The game calls it only through this interface. */
public interface BotStrategy {
    /** Returns a legal move for the bot whose turn it is (the bot already holds two cards). */
    Move chooseMove(Game game, Player self);
}
