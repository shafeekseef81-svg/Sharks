package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Smart question rotation (local, 16/12): a level with two or more questions never asks the same question twice
 * in a row, not even where one round of the deck ends and the next begins. FR-37 (no repeat until the whole
 * level was asked) and FR-34 (the square's level only) still hold, a level with one question still repeats
 * it, and the deck draws exactly as many random numbers as before, so the dice of a seeded game do not change.
 * Owner: Mohamed Zereny.
 */
class QuestionRotationTest {

    private static List<Question> level(Difficulty level, int count) {
        List<Question> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new Question(level.name() + "-" + i, level, level.label() + " question " + i, i % 4,
                    "A" + i, "B" + i, "C" + i, "D" + i));
        }
        return list;
    }

    private static List<String> deal(QuestionDeck deck, int n) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ids.add(deck.deal().id());
        }
        return ids;
    }

    @ParameterizedTest(name = "{0} questions")
    @ValueSource(ints = {2, 3, 4, 5, 15})
    @DisplayName("Rotation: never the same question twice in a row, also across rounds; every round asks all (FR-37)")
    void noImmediateRepeatAcrossRounds(int size) {
        List<Question> pool = level(Difficulty.MEDIUM, size);
        for (long seed = 0; seed < 300; seed++) {
            QuestionDeck deck = new QuestionDeck(Difficulty.MEDIUM, pool, new Random(seed));
            List<String> ids = deal(deck, size * 40);                 // 40 rounds
            for (int i = 1; i < ids.size(); i++) {
                assertNotEquals(ids.get(i - 1), ids.get(i), "seed " + seed + ", deal " + i + ": asked twice in a row");
            }
            for (int r = 0; r < 40; r++) {
                Set<String> round = new HashSet<>(ids.subList(r * size, (r + 1) * size));
                assertEquals(size, round.size(), "seed " + seed + ", round " + r + ": FR-37 asks every question once");
            }
            assertEquals(40, deck.round());
        }
    }

    @Test
    @DisplayName("Rotation: a level with one question asks it again, safely")
    void oneQuestionRepeats() {
        QuestionDeck deck = new QuestionDeck(Difficulty.HARD, level(Difficulty.HARD, 1), new Random(3));
        assertEquals(List.of("HARD-0", "HARD-0", "HARD-0", "HARD-0", "HARD-0"), deal(deck, 5));
        assertEquals(5, deck.round());
    }

    @ParameterizedTest(name = "{0} questions")
    @ValueSource(ints = {1, 2, 3, 15})
    @DisplayName("Rotation: the deck uses exactly the random numbers of a plain shuffle, so the dice do not change")
    void theSameRandomDraws(int size) {
        List<Question> pool = level(Difficulty.EASY, size);
        for (long seed = 0; seed < 50; seed++) {
            Random used = new Random(seed);
            QuestionDeck deck = new QuestionDeck(Difficulty.EASY, pool, used);
            deal(deck, size * 7);
            Random reference = new Random(seed);
            for (int r = 0; r < 7; r++) {
                Collections.shuffle(new ArrayList<>(pool), reference);
            }
            assertEquals(reference.nextLong(), used.nextLong(), "seed " + seed + ": the next die would differ");
        }
    }

    @Test
    @DisplayName("Rotation: the same seed asks the same questions in the same order")
    void seededReproducibility() {
        List<Question> pool = level(Difficulty.EASY, 3);
        List<String> a = deal(new QuestionDeck(Difficulty.EASY, pool, new Random(42)), 30);
        List<String> b = deal(new QuestionDeck(Difficulty.EASY, pool, new Random(42)), 30);
        assertEquals(a, b);
    }

    @Test
    @DisplayName("Rotation: only the deck's own questions are asked - never another level, never a deleted one")
    void onlyTheGivenQuestions() {
        List<Question> pool = level(Difficulty.MEDIUM, 3);
        Set<String> allowed = new HashSet<>();
        pool.forEach(q -> allowed.add(q.id()));
        QuestionDeck deck = new QuestionDeck(Difficulty.MEDIUM, pool, new Random(9));
        for (int i = 0; i < 300; i++) {
            Question q = deck.deal();
            assertEquals(Difficulty.MEDIUM, q.level());
            assertTrue(allowed.contains(q.id()), q.id());
        }
    }

    @ParameterizedTest(name = "{0} questions per level")
    @ValueSource(ints = {2, 3})
    @DisplayName("Rotation: whole Medium and Hard games with 2-4 players never ask a question twice in a row")
    void wholeGames(int perLevel) {
        List<Question> all = new ArrayList<>();
        for (Difficulty l : Difficulty.values()) {
            all.addAll(level(l, perLevel));
        }
        QuestionBank bank = new QuestionBank(all);
        PlayerColor[] colors = PlayerColor.values();
        int questionsAsked = 0;
        for (Difficulty gameLevel : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            for (int players = 2; players <= 4; players++) {
                for (long seed = 0; seed < 8; seed++) {
                    List<GameSettings.PlayerSetup> setups = new ArrayList<>();
                    for (int p = 0; p < players; p++) {
                        setups.add(new GameSettings.PlayerSetup("P" + p, colors[p]));
                    }
                    GameModel model = new GameModel(new GameSettings(gameLevel, setups), new Random(seed), bank);
                    Map<Difficulty, List<String>> asked = play(model, new Random(seed + 1000));
                    for (Map.Entry<Difficulty, List<String>> e : asked.entrySet()) {
                        List<String> ids = e.getValue();
                        questionsAsked += ids.size();
                        for (int i = 1; i < ids.size(); i++) {
                            assertNotEquals(ids.get(i - 1), ids.get(i), gameLevel + " " + players + " players, seed "
                                    + seed + ": " + e.getKey() + " question asked twice in a row");
                        }
                        for (int r = 0; (r + 1) * perLevel <= ids.size(); r++) {
                            assertEquals(perLevel, new HashSet<>(ids.subList(r * perLevel, (r + 1) * perLevel)).size(),
                                    "FR-37 in a real game");
                        }
                    }
                }
            }
        }
        assertTrue(questionsAsked > 100, "the games asked enough questions to cross many rounds: " + questionsAsked);
    }

    /** Plays a game to its end with the model only; returns the questions asked, by level, in order. */
    private static Map<Difficulty, List<String>> play(GameModel model, Random choice) {
        Map<Difficulty, List<String>> asked = new EnumMap<>(Difficulty.class);
        int rolls = 0;
        while (!model.isGameOver()) {
            assertTrue(rolls++ < 20_000, "the game must end");
            model.roll();
            List<Piece> movable = new ArrayList<>(model.legalMoves().keySet());
            if (movable.isEmpty()) {
                continue;
            }
            model.move(movable.get(choice.nextInt(movable.size())));
            while (model.pendingEffect() != null) {
                if (model.pendingEffect().type() == SquareType.QUESTION) {
                    Question q = model.pendingQuestion();
                    assertEquals(model.pendingEffect().square().questionLevel(), q.level(), "FR-34");
                    asked.computeIfAbsent(q.level(), k -> new ArrayList<>()).add(q.id());
                    model.applyAnswer(model.judgeAnswer(choice.nextInt(Question.ANSWER_COUNT)));
                } else {
                    SurprisePrompt prompt = model.pendingSurprise();
                    model.applySurprise(prompt.needsChoice()
                            ? model.resolveSurprise(prompt, prompt.targets().get(choice.nextInt(prompt.targets().size())))
                            : prompt.resolve());
                }
            }
        }
        return asked;
    }
}
