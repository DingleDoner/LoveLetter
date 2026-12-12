package loveletter.logic;

/** Thrown when a move, a setup or loaded data breaks the game rules. */
public class GameException extends Exception {
    public GameException(String message) {
        super(message);
    }
}
