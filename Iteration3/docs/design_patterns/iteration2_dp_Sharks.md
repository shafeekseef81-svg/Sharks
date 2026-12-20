# iteration2_dp_Sharks: design patterns of Iteration 2 (Team Sharks)

Assembly file of task **N2-05** ([#71](https://github.com/shafeekseef81-svg/Sharks/issues/71)), assembled by Shafeek Saif from the sections the pattern owners write. The deliverable is the Word or PDF file `iteration2_dp_Sharks` (Assignment 5, deliverable 4), due with the submission on 06/12/2026 23:59 (internal deadline 05/12).

**Status 25/11 (after #96 and #104 merged).** All four sections have headings 1–6. All four sections are merged into `iteration-2` (Strategy #88, State #96, Factory Method #98, Command #104), and so is all the code of the four patterns. Next: the assembly (section 4). See the table in section 2.

## 1. What the assignment asks for
- Each student implements one design pattern. Singleton and MVC do not count. A pattern that was not taught in the course needs the TA's approval several days before the deadline.
- For each pattern the document says **which pattern** it is, **which problem** it solves in our game, and **where it is in the code**. Screenshots are allowed.
- Observer (`GameListener`) and the board factory exist since Iteration 1 and are not counted as Iteration 2 patterns (plan, section 4).
- Open point from N2-01: the TA's answer on three or four patterns for a team of three. The team has four, because Shafeek has two (Strategy and Command).

## 2. The four patterns

Order in the document: the order in which a turn uses them (dice → turn phases → question → effects).

| # | Pattern (GoF) | Problem it solves | Task | Owner | Section file | Status 25/11 |
|---|---|---|---|---|---|---|
| 1 | Strategy (behavioural) | A different die and movement formula per level (FR-16, FR-17) | T2-04 [#55](https://github.com/shafeekseef81-svg/Sharks/issues/55) | Shafeek Saif | `Strategy_Shafeek.md` | merged (#88, 22/11) |
| 2 | State (behavioural) | What the player may do in each phase of a turn (D3, NFR-09) | T2-13 [#64](https://github.com/shafeekseef81-svg/Sharks/issues/64) | Rakan Ziyan | `State_Rakan.md` | merged with #79 (22/11); the `ResolvingState` update and the trade-offs merged with #96 (23/11) |
| 3 | Factory Method (creational) | A question of the square's own level, without a `switch` on the level (FR-34..FR-37) | T2-08 [#59](https://github.com/shafeekseef81-svg/Sharks/issues/59) | Mohamed Zereny | `FactoryMethod_Mohamed.md` (moved here from `Iteration2/docs/T2-08_FactoryMethod.md` in #98) | merged: code #89, section #98 (23/11) |
| 4 | Command (behavioural) | Question and surprise effects run in order, with the game rules and a chain guard (FR-41, FR-42) | T2-10 [#61](https://github.com/shafeekseef81-svg/Sharks/issues/61) | Shafeek Saif | `Command_Shafeek.md` | code merged: part 1 #87, part 2 #92 (23/11); the trade-offs (section 6) merged with #104 (25/11) |

## 3. One structure for every section

Each section uses the same headings, so the document reads as one text:

1. **The pattern:** its GoF name and category, in two or three sentences.
2. **The problem it solves:** in our game, with the FR numbers.
3. **Structure:** the roles of the pattern and the class that plays each one, with a small diagram.
4. **Where it is in the code:** a table of files, plus the screenshots listed at the end of the section.
5. **How it was tested:** the test classes and what they show.
6. **Trade-offs:** why this pattern and not a simpler solution, and what it costs.

| Section | 1–5 | 6 | Screenshot list | To do |
|---|---|---|---|---|
| Strategy | yes | "Trade-offs" | yes | done (#88) |
| State | yes | "Trade-offs" | yes | done (#96) |
| Factory Method | yes | "Trade-offs" | yes | done (#98). At assembly: keep only the last row of the section 5 measurement table, and shorten the "Open/Closed" paragraph and the "Scope" list in section 6 |
| Command | yes | "Trade-offs" | yes | done (#104) |

## 4. Assembly steps (by 05/12)
1. Every section is merged into `iteration-2` with its pattern task.
2. Each owner checks their own section against section 3 above.
3. The class names, file names and test counts in each section match the final code.
4. The screenshots are taken from the final code, as each section lists them.
5. Shafeek puts the document together: a title page (team, members and roles, Iteration 2, date), this section 2 as the overview, the four sections in the order of section 2, then Word or PDF `iteration2_dp_Sharks`.
   - **Draft 25/11:** `iteration2_dp_Sharks.docx` and `.pdf` at the repository root, built by `tools/make_dp_docx.js` from the four section files and the code at `071cf90`. The screenshots of code are code excerpts with line numbers; the script checks each excerpt against the code and stops if the code moved. The Factory Method changes agreed in section 3 (one row of the measurement table, the shorter "Open/Closed" paragraph and "Scope" list) are made by the script, not in the section file.
   - **Rebuilt 28/11** on `06e2ab2` (705/705), after Mohamed's review of #113: the Factory Method table shows this baseline, and the "Open/Closed" paragraph names the new `Difficulty` constant that a fourth question level needs. Figure 4.1 (the question card) is retaken after the `UiKit.setWrapped` fix merges.
   - **Rebuilt 01/12** on `246eaff` (711/711), after the `UiKit.setWrapped` fix (#115) and the question-card fix (#119) merged: Figure 4.1 is retaken from that code, with the player names Shafeek and Rakan, and the question text is shown in full. The pattern test counts are unchanged (Strategy 10, State 9, Factory Method 18, Command 21).
   - **Final build 02/12** with `--final` on `898c81f` (717/717), the merge of #123, the last code merge. Built from a checkout of `898c81f` itself: the script reads the code from the working folder, and the 01/12 build had read it from the #113 branch, which did not have #116, so excerpt 3.1 now shows the `TurnState` role list with `ResolvingState`. Figure 4.1 is unchanged: it shows Q-025, and #123 changes only the Q-036 card. The pattern test counts are unchanged.
6. Review by Rakan and Mohamed (N2-05), then the file goes into the submission ZIP (N2-06).
