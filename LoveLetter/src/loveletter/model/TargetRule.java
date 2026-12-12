package loveletter.model;

/** Decides which players a card may target. Implemented by three different rules. */
public interface TargetRule {

    boolean requiresTarget();

    boolean isValidTarget(Player actor, Player candidate);

    String describe();
}
