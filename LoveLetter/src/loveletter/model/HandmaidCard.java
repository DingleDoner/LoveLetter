package loveletter.model;

public class HandmaidCard extends CharacterCard {
    public HandmaidCard() {
        super(4, "Handmaid", 2, "You are protected until your next turn.");
    }

    @Override public TargetRule getTargetRule() { return new NoTargetRule(); }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        actor.setProtected(true);
        return Outcome.ofPublic(actor + " played Handmaid and is protected until their next turn.");
    }
}
