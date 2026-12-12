package loveletter.model;

public class PrinceCard extends CharacterCard {
    public PrinceCard() {
        super(5, "Prince", 2, "A player (even you) discards their hand and draws a new card.");
    }

    @Override public TargetRule getTargetRule() { return new AnyPlayerRule(); }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        CharacterCard dropped = target.discardHand();
        String who = target == actor ? "themselves" : target.getName();
        String text = actor + " played Prince on " + who + ". " + target + " discarded " + dropped;
        if (dropped.eliminatesWhenDiscarded()) {
            target.eliminate();
            text += " and is eliminated!";
        } else {
            target.receive(source.drawReplacement());
            text += " and drew a new card.";
        }
        return Outcome.ofPublic(text);
    }
}
