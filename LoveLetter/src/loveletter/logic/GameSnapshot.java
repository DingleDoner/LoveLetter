package loveletter.logic;

import java.util.List;
import loveletter.model.CharacterCard;
import loveletter.model.Player;

/** All state needed to save and restore a game. Used by the file storage. */
public record GameSnapshot(List<Player> players, List<CharacterCard> deck, CharacterCard faceDown,
                           List<CharacterCard> faceUp, int tokensToWin, int round, int currentIndex,
                           boolean roundOver, boolean matchOver, List<Integer> winnerIndexes) {
}
