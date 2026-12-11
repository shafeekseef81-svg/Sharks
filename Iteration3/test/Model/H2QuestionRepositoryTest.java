package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;

/**
 * T3-01 (#138): the encrypted H2 question database. Each test uses its own new folder.
 *
 * <p>These tests need the H2 driver on the class path. Until the team approves adding it to the build (decision
 * D-A, Rakan's {@code build.*} and {@code test.*}), {@code test.sh} runs without it and they are skipped.
 */
@EnabledIf(value = "Model.SharksDatabase#isDriverAvailable",
        disabledReason = "the H2 driver is not on the class path (pending team decision D-A)")
class H2QuestionRepositoryTest {

    @TempDir
    Path folder;

    private H2QuestionRepository repository() {
        return new H2QuestionRepository(new SharksDatabase(folder), CourseQuestions.all());
    }

    @Test
    @DisplayName("FR-64: the first start creates the database and seeds it with the course questions, in order")
    void firstStartSeeds() {
        H2QuestionRepository repo = repository();
        assertEquals(CourseQuestions.all(), repo.loadAll());
        assertTrue(Files.exists(folder.resolve(SharksDatabase.FILE_NAME + ".mv.db")));
    }

    @Test
    @DisplayName("T3-08: a database seeded by an older version keeps the administrator's deletions; new seed "
            + "questions reach only new databases")
    void anExistingDatabaseIsNotReseeded() {
        List<Question> olderSeed = CourseQuestions.all().subList(0, 36);   // the bank before T3-08
        new H2QuestionRepository(new SharksDatabase(folder), olderSeed).delete("Q-001");

        List<Question> afterUpdate = repository().loadAll();                // started with the 39-question seed
        assertEquals(35, afterUpdate.size(), "no question is added back or added");
        assertTrue(afterUpdate.stream().noneMatch(q -> q.id().equals("Q-001")), "the deletion is kept");
        assertTrue(afterUpdate.stream().noneMatch(q -> q.id().equals("Q-037")), "no migration of new questions");
    }

    @Test
    @DisplayName("FR-61: a saved question is still there after a restart, and the seed is not added a second time")
    void savedQuestionsSurviveARestart() {
        Question added = new Question("Q-040", Difficulty.HARD, "Which maintenance type adapts software to a new "
                + "environment?", 1, "Corrective", "Adaptive", "Perfective", "Preventive");
        repository().save(added);

        List<Question> afterRestart = repository().loadAll();
        assertEquals(CourseQuestions.all().size() + 1, afterRestart.size(), "seeded once, plus the new question");
        assertEquals(added, afterRestart.get(afterRestart.size() - 1));
    }

    @Test
    @DisplayName("FR-59: saving a question with an existing id replaces it instead of adding a copy")
    void savingAnExistingIdUpdatesIt() {
        Question first = CourseQuestions.all().get(0);
        Question edited = new Question(first.id(), Difficulty.HARD, first.text() + " (edited)", 3,
                first.answers().toArray(String[]::new));
        repository().save(edited);

        List<Question> all = repository().loadAll();
        assertEquals(CourseQuestions.all().size(), all.size());
        assertEquals(edited, all.get(0), "the edit is stored in the same place");
    }

    @Test
    @DisplayName("FR-60: a question can be deleted, but never below the 30 the game needs")
    void deleteKeepsTheMinimum() {
        H2QuestionRepository repo = repository();
        int size = repo.loadAll().size();
        String last = repo.loadAll().get(size - 1).id();
        repo.delete(last);
        assertEquals(size - 1, repository().loadAll().size());
        assertFalse(repository().loadAll().stream().anyMatch(q -> q.id().equals(last)));

        List<Question> left = repo.loadAll();
        for (int i = left.size() - 1; i >= QuestionBank.MINIMUM_QUESTIONS; i--) {
            repo.delete(left.get(i).id());
        }
        assertEquals(QuestionBank.MINIMUM_QUESTIONS, repo.loadAll().size());
        String any = repo.loadAll().get(0).id();
        IllegalStateException refused = assertThrows(IllegalStateException.class, () -> repo.delete(any));
        assertTrue(refused.getMessage().contains(String.valueOf(QuestionBank.MINIMUM_QUESTIONS)), refused.getMessage());
        assertEquals(QuestionBank.MINIMUM_QUESTIONS, repo.loadAll().size(), "nothing was deleted");
    }

    @Test
    @DisplayName("FR-34, FR-60: the last question of a level cannot be deleted, or a game of that level could not start")
    void theLastQuestionOfALevelStays() {
        List<Question> seed = new ArrayList<>(CourseQuestions.all());
        for (int i = 0; i < 20; i++) {
            seed.add(new Question(String.format("Q-%03d", 100 + i), Difficulty.EASY, "Extra " + i + "?", 0,
                    "a", "b", "c", "d"));
        }
        H2QuestionRepository repo = new H2QuestionRepository(new SharksDatabase(folder), seed);
        List<Question> hard = repo.loadAll().stream().filter(q -> q.level() == Difficulty.HARD).toList();
        for (int i = 0; i < hard.size() - 1; i++) {
            repo.delete(hard.get(i).id());
        }
        String last = hard.get(hard.size() - 1).id();
        IllegalStateException refused = assertThrows(IllegalStateException.class, () -> repo.delete(last));
        assertTrue(refused.getMessage().contains("last Hard question"), refused.getMessage());
        assertTrue(repo.loadAll().stream().anyMatch(q -> q.id().equals(last)), "it is still there");
    }

    @Test
    @DisplayName("T3-04: the next id follows the highest one, so a new question never takes an existing id")
    void nextIdFollowsTheHighest() {
        H2QuestionRepository repo = repository();
        assertEquals("Q-040", repo.nextId());
        repo.save(new Question("Q-050", Difficulty.EASY, "Text?", 0, "a", "b", "c", "d"));
        assertEquals("Q-051", repo.nextId());
    }

    @Test
    @DisplayName("NFR-22, #138: Hebrew text and a folder with Hebrew letters and a space are kept exactly (UTF-8)")
    void hebrewTextAndFolder() throws IOException {
        Path hebrew = Files.createDirectories(folder.resolve("משחק שרקים"));
        Question q = new Question("Q-040", Difficulty.EASY, "מהי בדיקת קופסה לבנה?", 0,
                "בדיקה לפי הקוד", "בדיקה לפי הדרישות", "בדיקת ביצועים", "בדיקת קבלה");
        new H2QuestionRepository(new SharksDatabase(hebrew), CourseQuestions.all()).save(q);

        List<Question> read = new H2QuestionRepository(new SharksDatabase(hebrew), CourseQuestions.all()).loadAll();
        assertEquals(q, read.get(read.size() - 1));
    }

    @Test
    @DisplayName("NFR-18: the file is encrypted - neither a question nor the table name can be read from it")
    void theFileIsEncrypted() throws IOException {
        repository().loadAll();
        String raw = new String(Files.readAllBytes(folder.resolve(SharksDatabase.FILE_NAME + ".mv.db")),
                StandardCharsets.ISO_8859_1);
        String someText = CourseQuestions.all().get(0).text();
        assertFalse(raw.contains(someText.substring(0, Math.min(20, someText.length()))), "question text in clear");
        assertFalse(raw.toUpperCase().contains("QUESTIONS"), "table name in clear");
    }

    @Test
    @DisplayName("NFR-11, #138: a damaged file is moved aside (never deleted), a new one is seeded, and this is reported")
    void aDamagedFileIsMovedAsideAndReseeded() throws IOException {
        repository().save(new Question("Q-040", Difficulty.EASY, "Lost?", 0, "a", "b", "c", "d"));
        Path file = folder.resolve(SharksDatabase.FILE_NAME + ".mv.db");
        byte[] before = Files.readAllBytes(file);
        try (RandomAccessFile f = new RandomAccessFile(file.toFile(), "rw")) {
            f.seek(0);
            f.write(new byte[4096]);
        }

        SharksDatabase db = new SharksDatabase(folder);
        H2QuestionRepository repo = new H2QuestionRepository(db, CourseQuestions.all());
        assertEquals(CourseQuestions.all(), repo.loadAll(), "a fresh database with the course questions");
        assertTrue(db.recoveredFrom().isPresent(), "the recovery is reported, so the screen can say so");
        Path aside = db.recoveredFrom().get();
        assertTrue(Files.exists(aside), "the damaged file is kept: " + aside);
        assertEquals(before.length, Files.size(aside), "it is the damaged file itself, moved, not a copy");
    }

    @Test
    @DisplayName("#138: no trace file is left next to the database")
    void noTraceFile() throws IOException {
        repository().loadAll();
        try (Stream<Path> files = Files.list(folder)) {
            List<String> names = new ArrayList<>(files.map(p -> p.getFileName().toString()).toList());
            assertFalse(names.stream().anyMatch(n -> n.endsWith(".trace.db")), "files: " + names);
        }
    }

    @Test
    @DisplayName("#138: no connection is kept open, so a second copy of the game can open the same file")
    void noLockIsHeldBetweenOperations() {
        H2QuestionRepository first = repository();
        first.loadAll();
        H2QuestionRepository second = repository();
        second.save(new Question("Q-040", Difficulty.EASY, "Both?", 0, "a", "b", "c", "d"));
        assertEquals(CourseQuestions.all().size() + 1, first.loadAll().size());
    }

    @Test
    @DisplayName("FR-55, FR-65: the administrator account is stored as username, salt and hash, and a changed "
            + "password is still in force after a restart")
    void theAdminAccountPersists() {
        SharksDatabase db = new SharksDatabase(folder);
        assertEquals(AdminAccount.PREDEFINED, new H2AdminAccountStore(db).load(), "seeded with the predefined account");

        AdminAccount changed = new PasswordHasher().createAccount("admin", "Changed123".toCharArray());
        new H2AdminAccountStore(db).save(changed);

        AdminAccount reloaded = new H2AdminAccountStore(new SharksDatabase(folder)).load();
        assertEquals(changed, reloaded);
        assertArrayEquals(changed.salt(), reloaded.salt());
        AdminAuthenticator auth = new AdminAuthenticator(reloaded, new PasswordHasher(), () -> 0L);
        assertEquals(AdminAuthenticator.LoginResult.SUCCESS, auth.login("admin", "Changed123".toCharArray()));
    }

    // ------------------------------------------------------------------ bonus B3: notes and migration

    @Test
    @DisplayName("B3: a topic and an explanation are saved and read back; a new database has the seed's notes")
    void notesSurviveARestart() {
        assertEquals(CourseQuestions.all(), repository().loadAll(), "seeded with topics and explanations");
        Question q = repository().loadAll().get(2).withNotes(CourseTopic.REVIEWS, "מוסבר בעברית, with English.");
        repository().save(q);
        assertEquals(q, byId(repository().loadAll(), q.id()));
    }

    @Test
    @DisplayName("B3: notes the administrator cleared stay cleared after a restart")
    void clearedNotesAreNotFilledInAgain() {
        Question cleared = byId(repository().loadAll(), "Q-003").withNotes(null, "");
        repository().save(cleared);
        Question after = byId(repository().loadAll(), "Q-003");
        assertEquals(null, after.topic());
        assertFalse(after.hasExplanation());
    }

    @Test
    @DisplayName("B3: a database made before the notes keeps every edit and deletion; only unchanged seed rows "
            + "get the notes")
    void anOlderDatabaseIsMigratedWithoutLosingAdminData() throws Exception {
        SharksDatabase old = new SharksDatabase(folder);
        try (Connection c = old.connect(); Statement s = c.createStatement()) {
            s.execute("ALTER TABLE questions DROP COLUMN topic");          // the T3-01 schema
            s.execute("ALTER TABLE questions DROP COLUMN explanation");
            try (PreparedStatement p = c.prepareStatement(
                    "INSERT INTO questions (id, level, text, a, b, c, d, correct) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                for (Question q : CourseQuestions.all().subList(0, 36)) {  // the bank before T3-08
                    if (q.id().equals("Q-001")) {
                        continue;                                           // deleted by the administrator
                    }
                    String text = q.id().equals("Q-002") ? "Edited by the administrator?" : q.text();
                    p.setString(1, q.id());
                    p.setString(2, q.level().name());
                    p.setString(3, text);
                    for (int i = 0; i < 4; i++) {
                        p.setString(4 + i, q.answer(i));
                    }
                    p.setInt(8, q.correctIndex());
                    p.addBatch();
                }
                p.executeBatch();
            }
        }

        List<Question> migrated = repository().loadAll();                 // a new start of this version
        assertEquals(35, migrated.size(), "nothing added back, nothing added");
        assertTrue(migrated.stream().noneMatch(q -> q.id().equals("Q-001")), "the deletion is kept");
        Question edited = byId(migrated, "Q-002");
        assertEquals("Edited by the administrator?", edited.text(), "the edit is kept");
        assertEquals(null, edited.topic(), "an edited question gets no seed notes");
        assertFalse(edited.hasExplanation());
        assertEquals(byId(CourseQuestions.all(), "Q-003"), byId(migrated, "Q-003"), "an unchanged one gets them");
        assertEquals(migrated, repository().loadAll(), "running the migration again changes nothing");
    }

    private static Question byId(List<Question> questions, String id) {
        return questions.stream().filter(q -> q.id().equals(id)).findFirst().orElseThrow();
    }
}
