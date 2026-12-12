package loveletter.model;

public class GuardCard extends CharacterCard {
    public GuardCard() {
        super(1, "Guard", 5, "Name a card (not Guard). If the target holds it, they are out.");
    }

    @Override public TargetRule getTargetRule() { return new OtherPlayerRule(); }

    @Override public boolean needsGuess() { return true; }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        String text = actor + " played Guard and guessed " + CardFactory.create(guess).getName()
                + " for " + target + ". ";
        if (target.getHand().get(0).getValue() == guess) {
            target.eliminate();
            return Outcome.ofPublic(text + "Correct! " + target + " is eliminated.");
        }
        return Outcome.ofPublic(text + "Wrong guess.");
    }
}
