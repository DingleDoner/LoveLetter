package loveletter.logic;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Simple per-player counters for the statistics window. Kept for the current session only. */
public class MatchStats {
    public enum Stat { CARDS_PLAYED, ELIMINATIONS, THROWN, HIT }

    private final Map<String, Map<Stat, Integer>> data = new HashMap<>();

    public void recordPlay(String actor, int eliminationsCaused) {
        add(actor, Stat.CARDS_PLAYED, 1);
        add(actor, Stat.ELIMINATIONS, eliminationsCaused);
    }

    public void recordThrow(String thrower, String target) {
        add(thrower, Stat.THROWN, 1);
        add(target, Stat.HIT, 1);
    }

    public int get(String player, Stat stat) {
        return data.getOrDefault(player, Map.of()).getOrDefault(stat, 0);
    }

    private void add(String player, Stat stat, int amount) {
        data.computeIfAbsent(player, k -> new EnumMap<>(Stat.class)).merge(stat, amount, Integer::sum);
    }
}
