package loveletter.bot;

import java.util.Random;
import loveletter.model.PlayerKind;

/** Chooses the strategy that matches a bot player's kind. */
public final class BotFactory {
    private BotFactory() { }

    public static BotStrategy create(PlayerKind kind, Random random) {
        return switch (kind) {
            case BOT_EASY -> new RandomBot(random);
            case BOT_SMART -> new DeductionBot(random);
            case HUMAN -> throw new IllegalArgumentException("Humans do not have a bot strategy.");
        };
    }
}
