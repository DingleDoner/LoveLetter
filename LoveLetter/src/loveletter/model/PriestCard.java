package loveletter.model;

public class PriestCard extends CharacterCard {
    public PriestCard() {
        super(2, "Priest", 2, "Secretly look at another player's hand.");
    }

    @Override public TargetRule getTargetRule() { return new OtherPlayerRule(); }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        return new Outcome(actor + " played Priest and looked at " + target + "'s hand.",
                target + " holds: " + target.getHand().get(0));
    }
}
