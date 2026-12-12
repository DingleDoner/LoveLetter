package loveletter.gui;

import java.util.List;
import loveletter.model.PlayerKind;

/** What the player chose on the "New game" screen. */
public record NewGameSettings(List<String> names, List<PlayerKind> kinds, int tokensToWin) {
}
