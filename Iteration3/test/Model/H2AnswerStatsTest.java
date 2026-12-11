package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;

/** Answer statistics in the encrypted database (bonus B3, Learning Loop, part 3). Owner: Mohamed Zereny. */
@EnabledIf("Model.SharksDatabase#isDriverAvailable")
class H2AnswerStatsTest {

    @TempDir
    Path folder;

    private final Question q = CourseQuestions.all().get(0);

    private H2AnswerStats now() {
        return new H2AnswerStats(new SharksDatabase(folder), Runnable::run);   // writes at once
    }

    @Test
    @DisplayName("B3: each recorded answer is counted once, with the correct ones, and survives a restart")
    void countsAnswers() {
        H2AnswerStats stats = now();
        stats.record(q, true);
        stats.record(q, false);
        stats.record(q, true);
        assertEquals(new AnswerStat(3, 2), now().forQuestions(List.of(q)).get(q.id()));
    }

    @Test
    @DisplayName("B3: an edited question starts from zero; its old statistics are kept for the old content only")
    void anEditStartsAfresh() {
        H2AnswerStats stats = now();
        stats.record(q, true);
        Question edited = new Question(q.id(), q.level(), q.text() + " (edited)", q.answers(), q.correctIndex());
        assertEquals(AnswerStat.NONE, stats.forQuestions(List.of(edited)).get(q.id()));
        stats.record(edited, false);
        assertEquals(new AnswerStat(1, 0), stats.forQuestions(List.of(edited)).get(q.id()));
        assertEquals(new AnswerStat(1, 1), stats.forQuestions(List.of(q)).get(q.id()), "not mixed");
    }

    @Test
    @DisplayName("B3: a new question that reuses a deleted id does not inherit the old question's answers")
    void aReusedIdIsNotMixed() {
        H2AnswerStats stats = now();
        stats.record(q, true);
        Question reused = new Question(q.id(), Difficulty.HARD, "A different question?", 0, "w", "x", "y", "z");
        assertEquals(AnswerStat.NONE, stats.forQuestions(List.of(reused)).get(q.id()));
    }

    @Test
    @DisplayName("B3: record only hands the write over, so the game never waits for the database")
    void recordDoesNotWait() {
        List<Runnable> queued = new ArrayList<>();
        H2AnswerStats stats = new H2AnswerStats(new SharksDatabase(folder), queued::add);
        stats.record(q, true);
        assertEquals(1, queued.size(), "the write is queued, not done on the caller's thread");
        assertEquals(AnswerStat.NONE, now().forQuestions(List.of(q)).get(q.id()));
        queued.get(0).run();
        assertEquals(new AnswerStat(1, 1), now().forQuestions(List.of(q)).get(q.id()));
    }

    @Test
    @DisplayName("B3, NFR-11: a database that cannot be written never throws into the game")
    void aBrokenDatabaseIsIgnored() throws Exception {
        Path notAFolder = Files.writeString(folder.resolve("file"), "x");
        H2AnswerStats stats = new H2AnswerStats(new SharksDatabase(notAFolder), Runnable::run);
        stats.record(q, true);                                    // must not throw
        H2AnswerStats rejecting = new H2AnswerStats(new SharksDatabase(folder), r -> {
            throw new java.util.concurrent.RejectedExecutionException("shut down");
        });
        rejecting.record(q, true);                                // must not throw either
    }

    @Test
    @DisplayName("B3: the real background writer stores the answer")
    void theBackgroundWriterWrites() throws Exception {
        new H2AnswerStats(new SharksDatabase(folder)).record(q, true);
        Map<String, AnswerStat> read = Map.of();
        for (int i = 0; i < 100 && !new AnswerStat(1, 1).equals(read.get(q.id())); i++) {
            Thread.sleep(50);
            read = now().forQuestions(List.of(q));
        }
        assertEquals(new AnswerStat(1, 1), read.get(q.id()));
    }

    @Test
    @DisplayName("B3: a normal shutdown writes the queued answers first, then drops later ones without an error")
    void shutdownWritesWhatIsQueued() {
        H2AnswerStats stats = new H2AnswerStats(new SharksDatabase(folder));
        for (int i = 0; i < 20; i++) {
            stats.record(q, i % 2 == 0);
        }
        assertEquals(true, stats.finishWriting(), "the queue was written within the wait");
        assertEquals(new AnswerStat(20, 10), now().forQuestions(List.of(q)).get(q.id()));
        stats.record(q, true);                                    // after shutdown: dropped, no exception
        assertEquals(new AnswerStat(20, 10), now().forQuestions(List.of(q)).get(q.id()));
    }
}
