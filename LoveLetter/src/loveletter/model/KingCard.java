package loveletter.model;

public class KingCard extends CharacterCard {
    public KingCard() {
        super(6, "King", 1, "Trade hands with another player.");
    }

    @Override public TargetRule getTargetRule() { return new OtherPlayerRule(); }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        actor.swapHandWith(target);
        return new Outcome(actor + " played King and traded hands with " + target + ".",
                "You now hold: " + actor.getHand().get(0));
    }
}
