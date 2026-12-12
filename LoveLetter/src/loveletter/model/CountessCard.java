package loveletter.model;

public class CountessCard extends CharacterCard {
    public CountessCard() {
        super(7, "Countess", 1, "Must be discarded if you also hold the King or the Prince.");
    }

    @Override public TargetRule getTargetRule() { return new NoTargetRule(); }

    @Override
    public boolean mustBePlayedWith(CharacterCard other) {
        return other instanceof KingCard || other instanceof PrinceCard;
    }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        return Outcome.ofPublic(actor + " played Countess.");
    }
}
