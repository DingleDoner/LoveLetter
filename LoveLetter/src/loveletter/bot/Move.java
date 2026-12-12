package loveletter.bot;

import loveletter.model.CharacterCard;
import loveletter.model.Player;

/** A bot's decision: which card, against whom (may be null) and, for the Guard, which card it names. */
public record Move(CharacterCard card, Player target, int guess) {
}
