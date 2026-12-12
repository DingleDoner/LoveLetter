package loveletter.model;

/** Result of playing a card: a message for everyone and an optional secret message for the actor only. */
public record Outcome(String publicMessage, String privateMessage) {

    public static Outcome ofPublic(String message) {
        return new Outcome(message, null);
    }

    public boolean hasPrivateMessage() {
        return privateMessage != null;
    }
}
