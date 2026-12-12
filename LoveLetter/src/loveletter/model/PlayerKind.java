package loveletter.model;

/** Who controls a player: a person at the keyboard or one of two computer strategies. */
public enum PlayerKind {
    HUMAN("Human"),
    BOT_EASY("Bot (easy)"),
    BOT_SMART("Bot (smart)");

    private final String label;

    PlayerKind(String label) {
        this.label = label;
    }

    public boolean isBot() {
        return this != HUMAN;
    }

    @Override
    public String toString() {
        return label;
    }
}
