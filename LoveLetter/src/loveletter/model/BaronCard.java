package loveletter.model;

public class BaronCard extends CharacterCard {
    public BaronCard() {
        super(3, "Baron", 2, "Compare hands with another player. The lower card is out.");
    }

    @Override public TargetRule getTargetRule() { return new OtherPlayerRule(); }

    @Override
    protected Outcome applyEffect(Player actor, Player target, int guess, CardSource source) {
        CharacterCard mine = actor.getHand().get(0);
        CharacterCard theirs = target.getHand().get(0);
        String secret = "You hold " + mine + ", " + target + " holds " + theirs + ".";
        String text = actor + " played Baron and compared hands with " + target + ". ";
        if (mine.getValue() > theirs.getValue()) {
            target.eliminate();
            text += target + " is eliminated.";
        } else if (mine.getValue() < theirs.getValue()) {
            actor.eliminate();
            text += actor + " is eliminated.";
        } else {
            text += "Tie: nobody is eliminated.";
        }
        return new Outcome(text, secret);
    }
}
