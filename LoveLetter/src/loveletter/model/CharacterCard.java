package loveletter.model;

/**
 * Abstract base of all character cards. Subclasses define the effect and the target rule;
 * the game calls them only through this type (polymorphism).
 */
public abstract class CharacterCard {
    private final int value;
    private final String name;
    private final int copies;
    private final String description;

    protected CharacterCard(int value, String name, int copies, String description) {
        this.value = value;
        this.name = name;
        this.copies = copies;
        this.description = description;
    }

    public int getValue() { return value; }
    public String getName() { return name; }
    public int getCopies() { return copies; }
    public String getDescription() { return description; }

    public abstract TargetRule getTargetRule();

    /** The card's effect. Called after the card was moved to the discard pile and the target was validated. */
    protected abstract Outcome applyEffect(Player actor, Player target, int guess, CardSource source);

    /** Template method: handles the "nobody can be targeted" case, then runs the specific effect. */
    public final Outcome play(Player actor, Player target, int guess, CardSource source) {
        if (getTargetRule().requiresTarget() && target == null) {
            return Outcome.ofPublic(actor.getName() + " played " + name + ", but nobody could be targeted. No effect.");
        }
        return applyEffect(actor, target, guess, source);
    }

    public boolean needsGuess() { return false; }

    public boolean eliminatesWhenDiscarded() { return false; }

    /** True if this card must be played when held together with {@code other} (Countess rule). */
    public boolean mustBePlayedWith(CharacterCard other) { return false; }

    @Override
    public boolean equals(Object o) {
        return o instanceof CharacterCard c && c.value == value;
    }

    @Override public int hashCode() { return value; }

    @Override public String toString() { return value + " " + name; }
}
