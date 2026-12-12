package loveletter.model;

/** For cards that affect only the player who plays them. */
public class NoTargetRule implements TargetRule {
    @Override public boolean requiresTarget() { return false; }
    @Override public boolean isValidTarget(Player actor, Player candidate) { return false; }
    @Override public String describe() { return "No target"; }
}
