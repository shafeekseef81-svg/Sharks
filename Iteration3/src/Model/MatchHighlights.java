package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import Model.MatchReplayer.KeyMoment;

/**
 * Bonus B17: chooses the key moments worth showing when there are too many.
 *
 * <p>Owner: Mohamed Zereny.
 */
public final class MatchHighlights {

    /** Kinds of moment, the most important first. */
    private static final List<KeyMoment.Type> RANK = List.of(KeyMoment.Type.GAME_OVER,
            KeyMoment.Type.PLAYER_FINISHED, KeyMoment.Type.CAPTURE, KeyMoment.Type.ANSWER_WRONG,
            KeyMoment.Type.SURPRISE, KeyMoment.Type.PIECE_FINISHED, KeyMoment.Type.ANSWER_RIGHT);

    private MatchHighlights() {
    }

    /**
     * At most {@code max} steps of the match, one moment each, in match order. The end of the game and of each
     * player always come first; the other kinds take turns in order of importance, so one common kind cannot
     * crowd out the rest, and the moments of a kind are spread over the whole match.
     *
     * @param moments the key moments in match order
     */
    public static List<KeyMoment> pick(List<KeyMoment> moments, int max) {
        Map<Integer, KeyMoment> steps = new TreeMap<>();
        for (KeyMoment m : moments) {
            steps.merge(m.step(), m, (a, b) -> RANK.indexOf(a.type()) <= RANK.indexOf(b.type()) ? a : b);
        }
        List<List<KeyMoment>> kinds = RANK.stream()
                .map(type -> steps.values().stream().filter(m -> m.type() == type).toList()).toList();
        int[] quota = new int[RANK.size()];
        int left = max;
        for (int i = 0; i < 2; i++) {
            quota[i] = Math.min(left, kinds.get(i).size());
            left -= quota[i];
        }
        for (boolean added = true; added && left > 0; ) {
            added = false;
            for (int i = 2; i < RANK.size() && left > 0; i++) {
                if (quota[i] < kinds.get(i).size()) {
                    quota[i]++;
                    left--;
                    added = true;
                }
            }
        }
        List<KeyMoment> picked = new ArrayList<>();
        for (int i = 0; i < RANK.size(); i++) {
            int size = kinds.get(i).size();
            for (int k = 0; k < quota[i]; k++) {
                picked.add(kinds.get(i).get((2 * k + 1) * size / (2 * quota[i])));
            }
        }
        picked.sort(Comparator.comparingInt(KeyMoment::step));
        return List.copyOf(picked);
    }
}
