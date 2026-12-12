package loveletter.model;

/** Any player in the round, including yourself. Other players must not be protected. */
public class AnyPlayerRule implements TargetRule {
    @Override public boolean requiresTarget() { return true; }

    @Override
    public boolean isValidTarget(Player actor, Player candidate) {
        if (candidate.isEliminated()) return false;
        return candidate == actor || !candidate.isProtected();
    }

    @Override public String describe() { return "Any player (including yourself)"; }
}
