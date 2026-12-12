package loveletter.model;

/** Lets a card effect draw a card without knowing how the game stores its deck. */
public interface CardSource {
    CharacterCard drawReplacement();
}
