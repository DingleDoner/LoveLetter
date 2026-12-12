package loveletter.model;

public class PrincessCard extends CharacterCard {
    public PrincessCard() {
        super(8, "Princess", 1, "If you discard this card for any reason, you are out.");
    }

    @Override public TargetRule getTargetRule() { return new NoTargetRule(); }

    @Override public boolean eliminatesWhenDiscarded() { return true; }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        actor.eliminate();
        return Outcome.ofPublic(actor + " discarded the Princess and is eliminated!");
    }
}
