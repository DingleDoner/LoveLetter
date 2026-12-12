package loveletter.model;

/** Another player who is still in the round and not protected by the Handmaid. */
public class OtherPlayerRule implements TargetRule {
    @Override public boolean requiresTarget() { return true; }

    @Override
    public boolean isValidTarget(Player actor, Player candidate) {
        return candidate != actor && !candidate.isEliminated() && !candidate.isProtected();
    }

    @Override public String describe() { return "Another player"; }
}
