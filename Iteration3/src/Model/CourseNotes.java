package Model;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Bonus B18: the course topic of each course question and a short explanation of its correct answer, shown on
 * the question card after answering. Owner: Mohamed Zereny.
 *
 * <p>Nothing is stored in the database: the notes live here, and a note applies only while its question still
 * has the text, answers and correct answer it was written for. A question the administrator edited or added has
 * none, so an explanation can never contradict the card.
 *
 * <p>Drafted with AI assistance (Claude): Q-001..Q-039 for bonus B3, Q-040..Q-045 for B18. <b>Pending Mohamed
 * Zereny's review</b> against the course material.
 * An AI-assisted check against the slides (27/12/2026) found 27 notes supported, 11 partly and 7 (standard
 * knowledge, for example the Scrum Guide) not in them; that check does not replace the review.
 */
public final class CourseNotes {

    /** The course topics, from the list in the Assignment 6 brief. */
    public enum Topic {
        DEVELOPMENT_METHODS("Development methods"),
        REQUIREMENTS("Requirements"),
        REVIEWS("Reviews and inspections"),
        ARCHITECTURE("Architecture and design"),
        TESTING("Testing and QA"),
        MAINTENANCE("Maintenance");

        private final String label;

        Topic(String label) {
            this.label = label;
        }

        /** @return the name shown to players */
        public String label() {
            return label;
        }
    }

    /**
     * @param topic the course topic of the question
     * @param why one or two sentences on why the correct answer is correct
     */
    public record Note(Topic topic, String why) {
    }

    private static final Map<String, Question> WRITTEN_FOR = new HashMap<>();
    private static final Map<String, Note> NOTES = new HashMap<>();

    static {
        CourseQuestions.all().forEach(q -> WRITTEN_FOR.put(q.id(), q));
        note("Q-001", Topic.REQUIREMENTS,
                "The SRS (Software Requirements Specification) states what the system must do (functional "
                        + "requirements) and how well it must do it (non-functional requirements).");
        note("Q-002", Topic.DEVELOPMENT_METHODS,
                "The Product Owner maximizes the value of the product and orders the Product Backlog. The Scrum "
                        + "Master coaches the process; the Developers build the Increment.");
        note("Q-003", Topic.ARCHITECTURE,
                "In MVC the Controller interprets the user's input and calls the Model to update its state; the "
                        + "View only presents the Model's data.");
        note("Q-004", Topic.TESTING,
                "A unit test checks one small unit of code, such as a method, apart from the rest of the system, "
                        + "and is usually automated. Testing by end users is acceptance testing.");
        note("Q-005", Topic.ARCHITECTURE,
                "A class diagram is a static view of the system: its classes, their attributes and operations, "
                        + "and relationships such as association, inheritance and composition.");
        note("Q-006", Topic.DEVELOPMENT_METHODS,
                "The Scrum Guide (2020) makes a Sprint a fixed-length event of one month or less; one to four "
                        + "weeks is the usual range, which gives regular feedback.");
        note("Q-007", Topic.REQUIREMENTS,
                "A non-functional requirement says how well the system works: performance, usability, security. "
                        + "\"Within 5 seconds\" is a performance constraint; the other options are functions.");
        note("Q-008", Topic.TESTING,
                "Quality Assurance is the planned set of activities, such as standards, reviews and testing, that "
                        + "gives confidence the product meets its requirements.");
        note("Q-009", Topic.TESTING,
                "A defect (a software fault), usually called a bug, is a flaw in the code or the design, caused by "
                        + "a human error, that may make the software fail. A patch is the fix, not the defect.");
        note("Q-010", Topic.REQUIREMENTS,
                "A requirements document describes what the system should do and its constraints, not how the "
                        + "code is written.");
        note("Q-011", Topic.REQUIREMENTS,
                "In a use case diagram, actors (stick figures) are the people or external systems that interact "
                        + "with the system; the use cases themselves are ovals.");
        note("Q-012", Topic.DEVELOPMENT_METHODS,
                "Version control, for example Git, records each committed change with its author, time and "
                        + "message, so a team can share code, review changes and return to an earlier committed version.");
        note("Q-013", Topic.ARCHITECTURE,
                "Singleton gives a class exactly one instance and one global point of access to it.");
        note("Q-014", Topic.TESTING,
                "Black-box tests are derived from the specification, inputs and expected outputs, without looking "
                        + "at the code. White-box tests are derived from the structure of the code.");
        note("Q-015", Topic.DEVELOPMENT_METHODS,
                "The Definition of Done is the shared checklist an item must meet, for example coded, reviewed "
                        + "and tested, before it counts as part of the Increment.");
        note("Q-016", Topic.ARCHITECTURE,
                "A sequence diagram shows objects as lifelines and the messages between them in time order, from "
                        + "top to bottom.");
        note("Q-017", Topic.TESTING,
                "Regression testing runs existing tests again after a change, to catch old functionality that the "
                        + "change broke.");
        note("Q-018", Topic.ARCHITECTURE,
                "In Observer, a subject keeps a list of observers and notifies them automatically when its state "
                        + "changes, as Swing listeners are notified of events.");
        note("Q-019", Topic.TESTING,
                "There are three classes: below the range (0 characters), inside it (1 to 12) and above it (13 or "
                        + "more), one valid class and two invalid ones.");
        note("Q-020", Topic.DEVELOPMENT_METHODS,
                "The Daily Scrum is a 15-minute event where the Developers inspect progress toward the Sprint "
                        + "Goal and adapt the Sprint Backlog, adjusting the upcoming planned work.");
        note("Q-021", Topic.REQUIREMENTS,
                "IEEE 830, now replaced by ISO/IEC/IEEE 29148, names the qualities of a good requirement, among them "
                        + "unambiguous, complete, consistent and verifiable: a test or an inspection can check it is met.");
        note("Q-022", Topic.TESTING,
                "Code coverage is the percentage of the code, statements or branches, that the tests execute. "
                        + "Cyclomatic complexity counts independent paths; velocity measures the work a team completes.");
        note("Q-023", Topic.MAINTENANCE,
                "Technical debt is the future rework caused by choosing a quick solution now. Like a loan, it "
                        + "costs extra effort on every later change until it is repaid, for example by refactoring.");
        note("Q-024", Topic.DEVELOPMENT_METHODS,
                "In the Sprint Retrospective the team inspects how it worked, people, process and tools, and "
                        + "plans improvements. The Sprint Review inspects the product instead.");
        note("Q-025", Topic.TESTING,
                "Boundary value analysis tests on and just outside each boundary: 0 and 13 are invalid, 1 and 12 "
                        + "are the valid edges. Off-by-one errors are common at boundaries.");
        note("Q-026", Topic.ARCHITECTURE,
                "Strategy puts each algorithm in its own class behind one interface, so the client can switch "
                        + "algorithms at runtime. Template Method fixes the steps in a superclass instead.");
        note("Q-027", Topic.TESTING,
                "Cyclomatic complexity is edges minus nodes plus 2, which for binary decisions is the number of "
                        + "decisions plus one. A single if-else is one decision, so there are 2 independent paths.");
        note("Q-028", Topic.ARCHITECTURE,
                "The Single Responsibility Principle, the S of SOLID: a class should have one job, so only one "
                        + "kind of change in the requirements should make it change.");
        note("Q-029", Topic.TESTING,
                "Mutation testing makes small deliberate changes to the code and runs the tests. The share of "
                        + "changes the tests detect shows how good the suite is.");
        note("Q-030", Topic.ARCHITECTURE,
                "In the State pattern an object delegates its behaviour to a state object. When its internal "
                        + "state changes it switches to another state object, so its behaviour changes.");
        note("Q-031", Topic.ARCHITECTURE,
                "Composition (filled diamond) is a strong whole-part relation: the parts live and die with the "
                        + "whole. In aggregation (empty diamond) the parts can exist on their own.");
        note("Q-032", Topic.DEVELOPMENT_METHODS,
                "The Scrum Guide defines three artifacts: the Product Backlog, the Sprint Backlog and the "
                        + "Increment. A burndown chart is a common practice, not a Scrum artifact.");
        note("Q-033", Topic.TESTING,
                "Acceptance testing checks the system against the customer's needs and acceptance criteria, "
                        + "usually together with the customer, before delivery.");
        note("Q-034", Topic.ARCHITECTURE,
                "A salt is a random value added to each password before hashing, so equal passwords get different "
                        + "hashes and a precomputed rainbow table becomes impractical: it would be needed for every salt.");
        note("Q-035", Topic.ARCHITECTURE,
                "In Factory Method a superclass declares a creation method and subclasses override it, so each "
                        + "decides which class to create while the caller knows only the abstract type.");
        note("Q-036", Topic.TESTING,
                "Verification checks that the product matches its specification (built right); validation checks "
                        + "that it meets the users' real needs (the right product).");
        note("Q-037", Topic.MAINTENANCE,
                "Corrective maintenance fixes defects found after release. Adaptive maintenance adapts to a new "
                        + "environment, perfective maintenance improves or extends the system, and preventive maintenance "
                        + "reduces future problems.");
        note("Q-038", Topic.MAINTENANCE,
                "Regression testing runs earlier tests again after a modification, to show that what worked "
                        + "before still works. Acceptance testing checks the customer's needs instead.");
        note("Q-039", Topic.REVIEWS,
                "In a formal inspection the moderator, trained in the process, plans and leads the meeting. The "
                        + "reader presents the material, the recorder logs the defects and the author fixes them.");
        note("Q-040", Topic.REVIEWS,
                "An inspection is a formal peer review that looks for defects, so they are found before testing, "
                        + "when they are cheaper to fix. The author fixes them after the meeting.");
        note("Q-041", Topic.REQUIREMENTS,
                "In ethnography the analyst watches people at their real work, and so sees steps they do out of "
                        + "habit, which they would not mention in an interview or find in written rules.");
        note("Q-042", Topic.TESTING,
                "System testing checks the whole system against the software requirements: validation, the right "
                        + "product. The other pairs check each stage against its design: verification.");
        note("Q-043", Topic.ARCHITECTURE,
                "In a layered architecture each layer serves the layer directly above it and uses the layer "
                        + "below, so one layer can change with little effect on the rest.");
        note("Q-044", Topic.REVIEWS,
                "In a walkthrough the author leads the others through their own work. In an inspection someone "
                        + "else presents it, and a trained moderator runs the meeting.");
        note("Q-045", Topic.MAINTENANCE,
                "One reported defect is ordinary corrective maintenance. A drastic design change, a totally new "
                        + "platform or missing documentation can make rewriting cheaper than changing.");
    }

    private CourseNotes() {
    }

    private static void note(String id, Topic topic, String why) {
        NOTES.put(id, new Note(topic, why));
    }

    /**
     * @param question a question as the game is about to show it
     * @return its note, or empty when it is not a course question or was changed since the note was written
     */
    public static Optional<Note> of(Question question) {
        Question original = WRITTEN_FOR.get(question.id());
        if (original == null || !original.text().equals(question.text())
                || !original.answers().equals(question.answers())
                || original.correctIndex() != question.correctIndex()) {
            return Optional.empty();
        }
        return Optional.ofNullable(NOTES.get(question.id()));
    }
}
