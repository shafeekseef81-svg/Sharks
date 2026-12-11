package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * The course questions the game asks: 39 multiple-choice questions, 13 of each level (SRS FR-34).
 * Task T2-08 (Q-001..Q-036) and T3-08 (Q-037..Q-039), owner: Mohamed Zereny.
 *
 * <p>These are the questions the team wrote and submitted with the Assignment 3 prototype, in its
 * {@code data} package, carried over unchanged through the reuse gate (SDP 6.1): same texts, same answers,
 * same correct answers, same levels. Only the surrounding code is new. The prototype kept them in a class
 * that also held demo players and a demo history, which this iteration does not use and does not copy, so
 * only the questions themselves came across.
 *
 * <p>The SRS asks for at least 30 questions over the three levels (section 2.5, dependency 2); there are
 * 39 here. In Iteration 3 this list is the <b>seed</b> of the question database (T3-01): an empty database
 * starts with it, and from then on the administrator adds, edits and deletes questions there (FR-56..FR-61).
 * A database that already has questions is never re-seeded, so questions added here later reach only new
 * databases; an existing one keeps the administrator's edits and deletions.
 */
public final class CourseQuestions {

    private CourseQuestions() {
    }

    /**
     * @return a new list of every course question, in a fixed order; the order a game asks them in is
     *         decided by {@link QuestionDeck}
     */
    public static List<Question> all() {
        List<Question> list = new ArrayList<>();
        // Easy (12 questions)
        list.add(new Question("Q-001", Difficulty.EASY,
                "What does the abbreviation SRS stand for?", 0,
                "Software Requirements Specification", "System Release Schedule",
                "Software Review Summary", "Source Revision System"));
        list.add(new Question("Q-002", Difficulty.EASY,
                "Which Scrum role is responsible for maximizing the value of the product "
                        + "and ordering the Product Backlog?", 1,
                "Scrum Master", "Product Owner",
                "Developers", "Project Sponsor"));
        list.add(new Question("Q-003", Difficulty.EASY,
                "In the MVC pattern, which part handles user input and updates the model?", 2,
                "Model", "View",
                "Controller", "Repository"));
        list.add(new Question("Q-004", Difficulty.EASY,
                "What is a unit test?", 1,
                "A test of the whole system by end users", "An automatic test of one small part of the code",
                "A test of the system under heavy load", "A review meeting about the requirements"));
        list.add(new Question("Q-005", Difficulty.EASY,
                "Which UML diagram shows the classes of a system and the relationships between them?", 1,
                "Sequence diagram", "Class diagram",
                "Activity diagram", "Deployment diagram"));
        list.add(new Question("Q-006", Difficulty.EASY,
                "What is the usual length of a Sprint in Scrum?", 1,
                "One day", "One to four weeks",
                "Six months", "One year"));
        list.add(new Question("Q-007", Difficulty.EASY,
                "Which of these is a non-functional requirement?", 2,
                "The player can roll the dice", "The system saves completed games",
                "The main menu appears within 5 seconds", "The administrator can add questions"));
        list.add(new Question("Q-008", Difficulty.EASY,
                "What does QA stand for in software engineering?", 1,
                "Quick Analysis", "Quality Assurance",
                "Query Automation", "Quantitative Architecture"));
        list.add(new Question("Q-009", Difficulty.EASY,
                "What is a defect in the software usually called?", 0,
                "A bug", "A feature",
                "A sprint", "A patch"));
        list.add(new Question("Q-010", Difficulty.EASY,
                "A requirements document mainly describes...", 0,
                "What the system should do", "How the code is written line by line",
                "Which bugs were fixed", "The salaries of the team"));
        list.add(new Question("Q-011", Difficulty.EASY,
                "In a UML use case diagram, an external user of the system is drawn as...", 0,
                "An actor (stick figure)", "A class box",
                "A lifeline", "A swimlane"));
        list.add(new Question("Q-012", Difficulty.EASY,
                "Which practice keeps the code in a shared repository with a full history of changes?", 0,
                "Version control", "Code obfuscation",
                "Load balancing", "Pair programming"));

        // Medium (12 questions)
        list.add(new Question("Q-013", Difficulty.MEDIUM,
                "Which design pattern ensures that a class has only one instance?", 2,
                "Factory Method", "Observer",
                "Singleton", "Adapter"));
        list.add(new Question("Q-014", Difficulty.MEDIUM,
                "Which testing technique designs tests from the specification without looking at the code?", 1,
                "White-box testing", "Black-box testing",
                "Code inspection", "Static analysis"));
        list.add(new Question("Q-015", Difficulty.MEDIUM,
                "What does the Definition of Done describe in Scrum?", 1,
                "The release date of the product", "The conditions an item must meet to be considered complete",
                "The list of team roles", "The budget of the Sprint"));
        list.add(new Question("Q-016", Difficulty.MEDIUM,
                "Which UML diagram best shows the order of messages between objects over time?", 1,
                "Class diagram", "Sequence diagram",
                "Component diagram", "State diagram"));
        list.add(new Question("Q-017", Difficulty.MEDIUM,
                "Why is regression testing performed?", 1,
                "To test new hardware", "To check that changes did not break existing functionality",
                "To measure user satisfaction", "To write the requirements"));
        list.add(new Question("Q-018", Difficulty.MEDIUM,
                "Which design pattern notifies dependent objects automatically when an object changes state?", 0,
                "Observer", "Singleton",
                "Builder", "Facade"));
        list.add(new Question("Q-019", Difficulty.MEDIUM,
                "A name field accepts 1 to 12 characters. How many equivalence classes are there for the length?", 2,
                "1", "2",
                "3", "12"));
        list.add(new Question("Q-020", Difficulty.MEDIUM,
                "What is the main purpose of the Daily Scrum?", 1,
                "To demonstrate the product to customers",
                "To inspect progress toward the Sprint Goal and adapt the plan",
                "To find who caused a delay", "To write documentation"));
        list.add(new Question("Q-021", Difficulty.MEDIUM,
                "According to IEEE 830, a good requirement must be...", 1,
                "Ambiguous, so developers can choose", "Verifiable",
                "Written as source code", "Hidden from the customer"));
        list.add(new Question("Q-022", Difficulty.MEDIUM,
                "Which metric measures the percentage of code executed by the tests?", 1,
                "Cyclomatic complexity", "Code coverage",
                "Velocity", "Lines of code"));
        list.add(new Question("Q-023", Difficulty.MEDIUM,
                "What is technical debt?", 1,
                "Money the team owes to a vendor", "Future rework caused by choosing a quick solution now",
                "The cost of new hardware", "Unpaid overtime of developers"));
        list.add(new Question("Q-024", Difficulty.MEDIUM,
                "Which Scrum event is used to improve the way the team works?", 1,
                "Sprint Review", "Sprint Retrospective",
                "Sprint Planning", "Backlog Refinement"));

        // Hard (12 questions)
        list.add(new Question("Q-025", Difficulty.HARD,
                "Boundary value analysis for a field that accepts 1-12 characters. Which lengths should be tested?", 0,
                "0, 1, 12 and 13", "1, 6 and 12",
                "5, 6 and 7", "-1, 50 and 100"));
        list.add(new Question("Q-026", Difficulty.HARD,
                "Which pattern defines a family of algorithms and makes them interchangeable at runtime?", 0,
                "Strategy", "Template Method",
                "Composite", "Proxy"));
        list.add(new Question("Q-027", Difficulty.HARD,
                "What is the cyclomatic complexity of a function with a single if-else and no loops?", 1,
                "1", "2",
                "3", "4"));
        list.add(new Question("Q-028", Difficulty.HARD,
                "Which principle states that a class should have only one reason to change?", 2,
                "Open/Closed", "Liskov Substitution",
                "Single Responsibility", "Dependency Inversion"));
        list.add(new Question("Q-029", Difficulty.HARD,
                "What is the main purpose of mutation testing?", 0,
                "To evaluate how good a test suite is", "To generate requirements automatically",
                "To measure network latency", "To refactor code automatically"));
        list.add(new Question("Q-030", Difficulty.HARD,
                "In the State design pattern, the behavior of an object changes when...", 0,
                "Its internal state changes", "A new subclass is compiled",
                "The window is resized", "A singleton is created"));
        list.add(new Question("Q-031", Difficulty.HARD,
                "Which UML relationship is a strong whole-part relation where the parts "
                        + "cannot exist without the whole?", 2,
                "Association", "Aggregation",
                "Composition", "Dependency"));
        list.add(new Question("Q-032", Difficulty.HARD,
                "Which of these is NOT one of the three Scrum artifacts?", 3,
                "Product Backlog", "Sprint Backlog",
                "Increment", "Burndown Chart"));
        list.add(new Question("Q-033", Difficulty.HARD,
                "A test that checks the system against the customer's needs before delivery is called...", 2,
                "Unit test", "Integration test",
                "Acceptance test", "Smoke test"));
        list.add(new Question("Q-034", Difficulty.HARD,
                "Salting passwords before hashing mainly protects against...", 0,
                "Precomputed rainbow-table attacks", "Network packet loss",
                "SQL syntax errors", "Memory leaks"));
        list.add(new Question("Q-035", Difficulty.HARD,
                "In the Factory Method pattern, the decision of which class to instantiate is made by...", 0,
                "Subclasses that override the factory method", "A global variable",
                "The garbage collector", "The database"));
        list.add(new Question("Q-036", Difficulty.HARD,
                "Which statement about verification and validation is correct?", 0,
                "Verification: are we building the product right? Validation: are we building the right product?",
                "They mean exactly the same thing",
                "Validation is done only by developers", "Verification happens only after release"));

        // T3-08 (Iteration 3): one question per level by Mohamed Zereny, drafted with AI assistance (Claude) and
        // reviewed by him against Lecture03-Reviews.pdf (slides 5, 26; 27; 65). Every level now has 13.
        list.add(new Question("Q-037", Difficulty.EASY,
                "A software system has already been released. Users discover a bug, and the development team "
                        + "fixes it. Which type of maintenance is this?", 0,
                "Corrective maintenance", "Adaptive maintenance",
                "Perfective maintenance", "Preventive maintenance"));
        list.add(new Question("Q-038", Difficulty.MEDIUM,
                "After modifying an existing software system, the development team wants to verify that "
                        + "functionality which worked before the modification still works correctly. "
                        + "Which type of testing should they perform?", 2,
                "Acceptance testing", "Modification testing", "Regression testing", "Rapid prototyping"));
        list.add(new Question("Q-039", Difficulty.HARD,
                "During a formal software inspection, which participant is responsible for leading the "
                        + "inspection meeting and is trained in the inspection process?", 3,
                "Author", "Reader", "Recorder", "Moderator"));
        return withNotes(list);
    }

    /**
     * Bonus B3 (Learning Loop): the course topic of every question and a short explanation of its correct
     * answer, shown on the question card after answering. Drafted with AI assistance (Claude) against standard
     * references (Scrum Guide 2020, IEEE 830, Sommerville, GoF, ISTQB, Fagan) and the course slides where
     * available; <b>pending Mohamed Zereny's review</b> for course accuracy. The questions themselves are
     * unchanged.
     */
    private static List<Question> withNotes(List<Question> questions) {
        java.util.Map<String, Question> notes = new java.util.HashMap<>();
        for (Question q : questions) {
            notes.put(q.id(), q);
        }
        note(notes, "Q-001", CourseTopic.REQUIREMENTS,
                "The SRS (Software Requirements Specification) states what the system must do (functional requirements) and how well it must do it (non-functional requirements).");
        note(notes, "Q-002", CourseTopic.DEVELOPMENT_METHODS,
                "The Product Owner maximizes the value of the product and orders the Product Backlog. The Scrum Master coaches the process; the Developers build the Increment.");
        note(notes, "Q-003", CourseTopic.ARCHITECTURE,
                "In MVC the Controller interprets the user's input and calls the Model to update its state. The View presents the Model's data; in many toolkits it also passes user events on to the Controller.");
        note(notes, "Q-004", CourseTopic.TESTING,
                "A unit test checks one small unit of code, such as a method or a class, separately from the rest of the system, and is usually automated. Testing by end users is acceptance testing; testing under heavy load is load testing.");
        note(notes, "Q-005", CourseTopic.ARCHITECTURE,
                "A class diagram is a static view of the system: its classes, their attributes and operations, and relationships such as association, inheritance and composition.");
        note(notes, "Q-006", CourseTopic.DEVELOPMENT_METHODS,
                "The Scrum Guide (2020) makes a Sprint a fixed-length event of one month or less; one to four weeks is the usual range, which gives regular feedback.");
        note(notes, "Q-007", CourseTopic.REQUIREMENTS,
                "A non-functional requirement says how well the system works: performance, usability, security. \"Within 5 seconds\" is a performance constraint; the other options are functions.");
        note(notes, "Q-008", CourseTopic.TESTING,
                "Quality Assurance is the planned set of activities, such as standards, reviews and testing, that gives confidence the product meets its requirements.");
        note(notes, "Q-009", CourseTopic.TESTING,
                "A defect, usually called a bug, is a flaw in the code or the design that can make the software fail. A patch is the fix, not the defect.");
        note(notes, "Q-010", CourseTopic.REQUIREMENTS,
                "A requirements document describes what the system should do and its constraints, not how the code is written.");
        note(notes, "Q-011", CourseTopic.REQUIREMENTS,
                "In a use case diagram, actors (stick figures) are the people or external systems that interact with the system; the use cases themselves are ovals.");
        note(notes, "Q-012", CourseTopic.DEVELOPMENT_METHODS,
                "Version control, for example Git, records each committed change with its author, time and message, so a team can share code, review changes and return to an earlier committed version.");
        note(notes, "Q-013", CourseTopic.ARCHITECTURE,
                "Singleton gives a class exactly one instance and one global point of access to it.");
        note(notes, "Q-014", CourseTopic.TESTING,
                "Black-box tests are derived from the specification - inputs and expected outputs - without looking at the code. White-box tests are derived from the structure of the code.");
        note(notes, "Q-015", CourseTopic.DEVELOPMENT_METHODS,
                "The Definition of Done is the shared checklist an item must meet, for example coded, reviewed and tested, before it counts as part of the Increment.");
        note(notes, "Q-016", CourseTopic.ARCHITECTURE,
                "A sequence diagram shows objects as lifelines and the messages between them in time order, from top to bottom.");
        note(notes, "Q-017", CourseTopic.TESTING,
                "Regression testing runs existing tests again after a change, to catch old functionality that the change broke.");
        note(notes, "Q-018", CourseTopic.ARCHITECTURE,
                "In Observer, a subject keeps a list of observers and notifies them automatically when its state changes, as Swing listeners are notified of events.");
        note(notes, "Q-019", CourseTopic.TESTING,
                "There are three classes: below the range (0 characters), inside it (1 to 12) and above it (13 or more) - one valid class and two invalid ones.");
        note(notes, "Q-020", CourseTopic.DEVELOPMENT_METHODS,
                "The Daily Scrum is a 15-minute event where the Developers inspect progress toward the Sprint Goal and adapt the Sprint Backlog, adjusting the upcoming planned work.");
        note(notes, "Q-021", CourseTopic.REQUIREMENTS,
                "IEEE 830 lists the qualities of a good requirement, among them unambiguous, complete, consistent and verifiable. Verifiable means a test or an inspection can check that the system meets it.");
        note(notes, "Q-022", CourseTopic.TESTING,
                "Code coverage is the percentage of the code - statements or branches - that the tests execute. Cyclomatic complexity counts independent paths; velocity measures the work a team completes.");
        note(notes, "Q-023", CourseTopic.MAINTENANCE,
                "Technical debt is the future rework caused by choosing a quick solution now instead of a better one. Like a loan, it tends to cost extra effort (interest) on every later change until it is repaid, for example by refactoring.");
        note(notes, "Q-024", CourseTopic.DEVELOPMENT_METHODS,
                "In the Sprint Retrospective the team inspects how it worked - people, process and tools - and plans improvements. The Sprint Review inspects the product instead.");
        note(notes, "Q-025", CourseTopic.TESTING,
                "Boundary value analysis tests on and just outside each boundary: 0 and 13 are invalid, 1 and 12 are the valid edges. Off-by-one errors are common at boundaries.");
        note(notes, "Q-026", CourseTopic.ARCHITECTURE,
                "Strategy puts each algorithm in its own class behind one interface, so the client can switch algorithms at runtime. Template Method fixes the steps in a superclass instead.");
        note(notes, "Q-027", CourseTopic.TESTING,
                "For code with binary decisions, cyclomatic complexity is the number of decisions plus one. A single if-else is one decision, so there are 2 independent paths: the true branch and the false branch.");
        note(notes, "Q-028", CourseTopic.ARCHITECTURE,
                "The Single Responsibility Principle, the S of SOLID: a class should have one job, so only one kind of change in the requirements should make it change.");
        note(notes, "Q-029", CourseTopic.TESTING,
                "Mutation testing makes small deliberate changes (mutants) to the code and runs the tests. The share of mutants the tests detect indicates how effective the suite is; a surviving mutant points to a missing test or to a change with no effect.");
        note(notes, "Q-030", CourseTopic.ARCHITECTURE,
                "In the State pattern an object delegates its behaviour to a state object. When its internal state changes it switches to another state object, so its behaviour changes.");
        note(notes, "Q-031", CourseTopic.ARCHITECTURE,
                "Composition (filled diamond) is a strong whole-part relation: the parts live and die with the whole. In aggregation (empty diamond) the parts can exist on their own.");
        note(notes, "Q-032", CourseTopic.DEVELOPMENT_METHODS,
                "The Scrum Guide defines three artifacts: the Product Backlog, the Sprint Backlog and the Increment. A burndown chart is a common practice, not a Scrum artifact.");
        note(notes, "Q-033", CourseTopic.TESTING,
                "Acceptance testing checks the system against the customer's needs and acceptance criteria, usually together with the customer, before delivery.");
        note(notes, "Q-034", CourseTopic.ARCHITECTURE,
                "A salt is a random value added to each password before hashing, so equal passwords get different hashes and a precomputed rainbow table becomes impractical: it would be needed for every salt.");
        note(notes, "Q-035", CourseTopic.ARCHITECTURE,
                "In Factory Method a superclass declares a creation method and lets subclasses override it, so each subclass decides which concrete class to create while the calling code depends only on the abstract type.");
        note(notes, "Q-036", CourseTopic.TESTING,
                "Verification checks that the product matches its specification (built right); validation checks that it meets the users' real needs (the right product).");
        note(notes, "Q-037", CourseTopic.MAINTENANCE,
                "Corrective maintenance fixes defects found after release. Adaptive maintenance adapts to a new environment, perfective maintenance improves or extends the system, and preventive maintenance reduces future problems.");
        note(notes, "Q-038", CourseTopic.MAINTENANCE,
                "Regression testing runs earlier tests again after a modification, to show that what worked before still works. Acceptance testing checks the customer's needs instead.");
        note(notes, "Q-039", CourseTopic.REVIEWS,
                "In a formal inspection the moderator, trained in the process, plans and leads the meeting. The reader presents the material, the recorder logs the defects and the author fixes them.");
        List<Question> noted = new ArrayList<>();
        for (Question q : questions) {
            noted.add(notes.get(q.id()));
        }
        return noted;
    }

    private static void note(java.util.Map<String, Question> notes, String id, CourseTopic topic, String why) {
        Question q = notes.get(id);
        if (q == null) {
            throw new IllegalStateException("No course question " + id);
        }
        notes.put(id, q.withNotes(topic, why));
    }
}
