package loveletter.model;

import java.util.ArrayList;
import java.util.List;

/** Creates cards by value and builds the standard 16-card deck. */
public final class CardFactory {
    public static final int LOWEST_VALUE = 1;
    public static final int HIGHEST_VALUE = 8;

    private CardFactory() { }

    public static CharacterCard create(int value) {
        return switch (value) {
            case 1 -> new GuardCard();
            case 2 -> new PriestCard();
            case 3 -> new BaronCard();
            case 4 -> new HandmaidCard();
            case 5 -> new PrinceCard();
            case 6 -> new KingCard();
            case 7 -> new CountessCard();
            case 8 -> new PrincessCard();
            default -> throw new IllegalArgumentException("Unknown card value: " + value);
        };
    }

    public static int copiesOf(int value) {
        return create(value).getCopies();
    }

    public static List<CharacterCard> createStandardDeck() {
        List<CharacterCard> deck = new ArrayList<>();
        for (int value = LOWEST_VALUE; value <= HIGHEST_VALUE; value++) {
            for (int i = 0; i < copiesOf(value); i++) deck.add(create(value));
        }
        return deck;
    }
}
