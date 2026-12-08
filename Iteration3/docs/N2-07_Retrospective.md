# Iteration 2 retrospective and role hand-over (N2-07)

Team Sharks. Facilitator: Shafeek Saif (Scrum Master, Iteration 2). Task N2-07, [#73](https://github.com/shafeekseef81-svg/Sharks/issues/73).
Status: **03/12/2026, at the release.** Written by the SM from the GitHub record (pull requests, reviews, issues #66, #72 and #75 and the Scrum Report). The figures are as of 03/12: after the last code merge (#123, 02/12), the last documentation merge (#100, 03/12) and the final release ZIP (#118). Later on 03/12: #128, #118 and #127 merged (`ecfbd4d`), and the PO recorded the final acceptance of the four stories on #66. The retrospective meeting was held on 02/12 (section 7).

## 1. What was delivered (state at the release, 03/12)

| Item | Result |
|---|---|
| User stories | US-2.1 to US-2.4: Medium and Hard boards with the special dice, Double Blocks, question and surprise squares with chains, unit tests for every rule and the State pattern. **All the Iteration 2 feature code is merged.** The production code froze on 29/11 at `fb6d66b`, after the `UiKit.setWrapped` fix (#115) and the `TurnState` Javadoc (#116). One defect found after the freeze was release-blocking: the question card cut the text of 25 of the 36 course questions. The PO agreed to the exception, and the fix (#119) merged on 01/12 (`246eaff`). A last, narrower cut was then measured: of the 144 answers, only Q-036 A did not fit its button, and it is the correct answer. The PO named its fix the final exception to the freeze, and #123 merged on 02/12 (`898c81f`). |
| Pull requests | 50 merged into `iteration-2` (#74 to #126); 1 closed without merging (#105, contained in #99). The last one was #100 (system report), merged on 03/12 (`379e7c2`). Open at the release: #118 (release record, approved by Mohamed on 03/12), #127 (the final system report with the release SHA-256) and the update with these release figures (#128). All three merged on 03/12: #128 (`ecbb640`), #118 (`1bedcb9`) and #127 (`ecfbd4d`) |
| Tests | `iteration-2` `898c81f` (02/12, #123, the last code merge): **717/717**, 0 aborted. Only documentation merged after it, so `379e7c2`, from which the release ZIP is built, gives the same **717/717**. T2-14 final check on that code (#124): every timing under 2 s, and every FR from FR-15 to FR-47 has a test |
| Design patterns | All four merged: Strategy (T2-04, #76), State (T2-13, #79), Factory Method (T2-08, #89) and Command (T2-10, #87 and #92). The assembled `iteration2_dp_Sharks` (Word + PDF) merged on 01/12 (#113); the final build (`--final`, on `898c81f`) merged on 02/12 (#125, `b4b2c69`), and #71 was closed on 03/12 |
| PO decisions | Register `Iteration2/docs/T2-15_PO_Decisions.md` (#99, merged 25/11): D2 and D3 decided on 21/11; D4 and D5 answered on 22/11 and ratified by the PO on 28/11 (#75); D1 open (waiting for the course staff on Q7/Q35) |
| PO acceptance (#66) | On 28/11 (`06e2ab2`): US-2.2 **accepted**; US-2.1, US-2.3 and US-2.4 **conditionally accepted**. **Final decision on 03/12** (#66), after the release checks on both computers: **all four accepted** on the existing automated, GUI-driven, performance and release evidence. The PO keeps the remaining internal checks as documented limitations (section 6) |
| CP1 (25/11) | Release run #109 on `1880c58`: 685/685, checks 1–8 PASS on computer 1; Mohamed approved it as the CP1 record. Check 9 (the second computer) was not run on the CP1 file: it was done only on the final shared release ZIP (next row) |
| Final ZIP (N2-06) | Built **once** by Rakan on 03/12 from `379e7c2` (the merge of #100, after the last code merge #123): 717/717, 214 files, SHA-256 `da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`. Checks 1–8 and 10 on Rakan's computer: **PASS** (#118). Check 9 on Mohamed's computer, on a copy of that file whose SHA-256 was checked first: **PASS** (03/12, Windows 11 he-IL, Temurin 17.0.17; 717/717 inside the copy; rows 5–8 driven by a script with real double-clicks and clicks, and both double-click launches then repeated by hand). The first build (#118, 29/11, `fb6d66b`, `3502cc5d…`) was superseded by #119, #120 and #123 |
| Deliverables (06/12) | `iteration2_Sharks` (the ZIP above), `iteration2_scrumReport_Sharks` (N2-03), `iteration2_report_Sharks` (N2-04, #100; the final version with the release SHA-256 merged in #127) and `iteration2_dp_Sharks` (N2-05, #125) |

## 2. The Iteration 1 actions: what happened to them

| # | Action from Iteration 1 | Result in Iteration 2 |
|---|---|---|
| 1 | Protect the iteration branch, one approval per PR | **Done.** `iteration-2` is protected and needs one approval (N2-02, #74). Two gaps remain: stale approvals are not dismissed, and the rule does not apply to admins. |
| 2 | No single PR blocks more than two others | **Not met.** T2-10 was split into two parts (#87, #92), which helped. Still, #79 held #92, #95 and #96 until 22/11, and #92 then held six PRs (#95, #96, #103, #104, #105 and the fix for #99). After #79 merged (22/11), #92 merged the next morning, so the chain cleared before CP1. |
| 3 | Review within 24 hours | **Partly.** 14 of the 25 PRs reviewed so far got their first review within 24 hours. From 17/11 to 21/11 eight PRs waited for the same reviewer; the queue was cleared in one day (21/11): all 12 open PRs were reviewed, each with a test run. |
| 4 | JAR on two computers at the middle checkpoint | **Partly.** The release script (#81) was opened on 16/11 and merged only on 23/11 (9fea81d), two days before CP1; the fix for its review finding went in on the day it was asked for (22/11). CP1 run (#109): checks 1–8 PASS on computer 1, 685/685. Check 9 (the second computer) was done on the final shared ZIP only, one file built once and copied (sections 1 and 4): PASS on 03/12 (Mohamed, #118). |
| 5 | Scrum Report in the repository, updated at every merge | **Done**, once per merge day rather than per merge (#86, #101). |
| 6 | Independent tests together with the code | **Done.** T2-05 (#78), T2-07 (#85) and T2-12 (#95) were written from the SRS while the code PRs were still open. |

## 3. What went well (keep doing)

- **Full-integration runs before merging.** All open PRs were merged together on a scratch branch three times: 664/664 (Rakan, 21/11), 683/683 (Shafeek, 22/11) and 700/700 (Mohamed and Shafeek, 23/11). There were no conflicts.
- **Cross-PR test runs found a real break before it reached the branch.** #99's acceptance tests pass on `iteration-2`, but 5 of 7 fail once #92 is merged (`RESOLVING` refuses the roll). It was found in review, and the fix was proved on #105 before anything merged.
- **Timing tests found a risk early.** T2-14 measured the 30-square Hard move at 1.7 s of the 2 s limit (2.1 s on a cold JVM). #97 lowered the animation budget to 1200 ms before CP1.
- **Decisions were written down with their evidence.** The PO register (D1–D5) records the options, the SRS text and the reason for each decision, so the code and the tests can point to it.
- **Tests were checked against broken code.** Mutation checks were done for the special-square rules (8 of 8 caught, T2-12 #95/#102; the Q81 mutant was missed at first and the test was rewritten), for Double Blocks (16 of 19 tests fail with blocks off, T2-07 #85), for FR-29 passing through a block (#99) and for T2-10 part 2.
- **Running the real game found what the tests could not.** In the real-window run (Mohamed, 23–25/11) the **No Answer** button on the question card was invisible: white on white. All 23 `QuestionDialogTest` tests passed, because they check behaviour, not painted pixels. #111 (Mohamed, merged 25/11) fixed it, with a test that reads the painted pixels. Shafeek checked the fix by hand in the game during the review. Mohamed found that the first focus test passed even with the focus ring off; it was rewritten and mutation-checked before the merge. Two more defects were found the same way: a thin bar before wrapped English text (Shafeek, while checking #111; fixed in #115), and the question card cutting the question text (Shafeek, while retaking a figure for the dp document; #119). The old card tests gave every component its own preferred size, so the cut never showed in them.

## 4. What did not go well (change)

- **The long chain at the end came back.** #79 → #90 → #91 → #92, and then six more PRs on top of #92. Several PRs are stacked on other feature branches (#91, #103, #104, #105), so each merge has to happen in a fixed order.
- **Approved PRs waited to be merged.** #90 has had two Deep approvals since 22/11 14:09, and #91 an approval since 22/11 14:10; on 23/11 neither was merged, and nothing else could move. We had no rule for who merges an approved PR, and by when.
- **Approvals went stale without notice.** New commits after an approval (#90 and #91 on 21/11) left the green tick in place, because the repository does not dismiss stale approvals. We relied on the author pointing it out.
- **No CI.** Tests ran only when someone ran them. Whichever of #92 and #99 merged second would have broken `iteration-2` with nobody notified.
- **The release script came late again.** #81 was opened on 16/11 and merged only on 23/11, two days before CP1.
- **"The same" release gave two different files.** Rakan and Mohamed both built the CP1 ZIP from `1880c58` and got different SHA-256 values (#109). The ZIP stores build times, and the two JDKs produced JARs of different sizes (261,533 and 263,868 bytes). So check 9 on the second computer could not compare a rebuild with the first file. We agreed on 25/11: build the final ZIP once, copy that file, and check its SHA-256 on the second computer before testing.
- **A fix added to an approved PR missed the merge.** #115 was approved and merged at `947f2e9` (29/11 07:37 UTC). The card fix was pushed to the same branch as a second commit at 07:53, so it stayed out of the frozen code, and the final ZIP was built without it. It went into its own PR (#119), which the PO accepted as an exception to the freeze and which merged on 01/12. The cost: the release ZIP has to be built and checked a second time.
- **Our texts grew long.** PR descriptions, reviews and status comments of more than 100 lines became common, so reading them took time that reviewing needed.

## 5. Actions for Iteration 3

| # | Action | Owner |
|---|---|---|
| 1 | Turn on "Dismiss stale pull request approvals when new commits are pushed" for the iteration branch | Shafeek Saif (repository owner) |
| 2 | Add CI: a GitHub Actions workflow runs `test.sh` on every PR into the iteration branch, required before merge | Proposal: Shafeek Saif, in the Iteration 3 setup |
| 3 | The author merges within 24 hours of the last required approval; after that the SM may merge | SM, Iteration 3 |
| 4 | Stack at most one level: a PR may build on one unmerged PR, not on a chain | All |
| 5 | Merge the release script and checklist in the first days of the iteration, before feature code | Developer of the release task |
| 6 | Keep the PO decision register and the full-integration runs from day one | PO and SM, Iteration 3 |
| 7 | Keep PR descriptions and comments short: what changed, how it was tested, what is needed from the reader | All |
| 8 | Build the release ZIP once, record its SHA-256, and copy that file to the second computer; never compare two rebuilds | Developer of the release task |
| 9 | A PR that changes a screen or dialog is opened in the running game before it is approved, and has at least one test that looks at the painted result | Author and reviewer |
| 10 | A change found after a PR is approved goes into a new PR, not as a new commit on the approved one | All |

## 6. Role hand-over to Iteration 3

The course requires the roles to rotate every iteration (SDP table 4).

| Member | Iteration 2 | Iteration 3 |
|---|---|---|
| Rakan Ziyan | Developer | Product Owner + Developer |
| Shafeek Saif | Scrum Master + Developer | Developer |
| Mohamed Zereny | Product Owner + Developer | Scrum Master + Developer |

Handed over:
- **To the new SM (Mohamed):** `CONTRIBUTING.md`, `Iteration2/docs/ITERATION2_PLAN.md` as the model for the Iteration 3 plan, the Scrum Report workbook and how its rows are updated, and the open items below.
- **To the new PO (Rakan):** the SRS (`Assignment3_Prototype/Sharks_SRS.pdf` has the FR table), the decision register `Iteration2/docs/T2-15_PO_Decisions.md`, and the Iteration 3 scope from the SDP (administrator question management, FR-56..FR-61).

Open items carried over (state at the release, 03/12):
- **PO acceptance of US-2.1 to US-2.4 (#66): all four accepted (03/12).** On 28/11 US-2.2 was accepted and the other three conditionally. After the release checks passed on both computers (#118), Mohamed recorded the final decision on #66 on 03/12: all four accepted on the existing evidence. Kept as documented limitations: the human M1/M2 playthroughs of Medium and Hard were not done; "Back to the castle" was tested automatically but not seen on screen; the 30-square stopwatch in natural play is still open; D1 stays open (below). The copy of `T2-15_AcceptanceRecord.md` inside the release ZIP shows the 28/11 decisions, because the ZIP was built before this one.
- **Second-computer check (N2-06, check 9): PASS (03/12).** Run by Mohamed on a copy of the final ZIP, after `Get-FileHash` printed the SHA-256 that Rakan recorded when he built it (`da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`). Rows 5–8 were driven by a script (real Explorer double-clicks and clicks); Mohamed then repeated both double-click launches by hand.
- **Hebrew letters in the path.** On Rakan's computer (en-US Windows, code page 1252), double-clicking the JAR or `run.bat` from a folder with Hebrew letters did not start the game; on Mohamed's (he-IL, code page 1255) both worked; from a folder without Hebrew letters both work on both computers. The README (#120, merged 01/12) tells the graders to unzip into a folder such as `C:\Sharks\` and says the ZIP includes a prebuilt JAR.
- **D1** and the Double Block on a start square (Q7/Q35 against FR-19): open, waiting for the course staff. D4 and D5 were ratified by the PO on 28/11.
- **FR-37 reshuffle:** natural play never uses up a level's questions, so only `QuestionFactoryTest` covers the reshuffle.
- **EXTRA_ROLL on Medium:** the surprise roll uses Regular + UltraBoost on every level (SRS Table 2, Q27), so a Medium move can reach 30 squares (found in #105). The NFR-04 budget caps by distance, so it is covered, and the system report (#100) now says the longest Medium move is 12 "from the level's own dice" (28/11).
- **NFR-02 cold start** on the two release computers with the final ZIP: under 1 s on computer 1 (stopwatch, Rakan) and 0.42–0.48 s over 6 runs on computer 2 (timed by a script, Mohamed; no stopwatch time was recorded there) (T2-14, section 3). The automated timings of the T2-14 final check (02/12, `898c81f`, #124) all pass.
- **NFR-05 end to end (T2-11, #62):** the time from the piece stopping to the question or surprise card on screen is not measured. Building and laying out the cards takes far under 1 s (`QuestionDialogTest`, `SurpriseDialogTest`), and no delay was noticed in GUI play, but the interval is not timed, so it is not claimed as a pass. Carried as a documented limitation (team agreement on #62, 03/12).
- **The thin vertical bar before wrapped texts: fixed.** #115 (merged 29/11, `947f2e9`): `UiKit.setWrapped` adds the left-to-right mark only when the text has right-to-left letters, with 4 tests.
- **The question card cut the question text: fixed.** #119 (2 lines + `QuestionCardTextTest`, 711/711) merged on 01/12 (`246eaff`), after the PO agreed to it as a release-blocking exception to the freeze.
- **Q-036 answer A was wider than its button: fixed.** Of the 144 answers of the 36 questions, only this one didn't fit, and it is the correct answer. The PO took the fix as the final exception to the freeze (#75, 02/12); #123 (an opt-in wrap width on `CustomButton`, 717/717) merged on 02/12 (`898c81f`).
- **A card taller than the window is clipped, not scrolled** (Mohamed, #100): with #123 the answered Q-036 card is 668 px, which fits the default 1280x760 window with 31 px to spare but is clipped by a few pixels below about 756 px. Letting `ModalOverlay` scroll is an Iteration 3 change.
- **`UiKit.ltr()` in plain labels** still adds the mark (a small tick before an English name): Mohamed's call.

## 7. Meeting record

Held on **02/12/2026**, after the last code merge (#123), with all three members: Shafeek Saif (SM, facilitator), Rakan Ziyan and Mohamed Zereny.

The draft of sections 1–6 was written on 23/11/2026 and updated on 25/11, 28/11, 29/11, 01/12 and 02/12 by Shafeek Saif from the GitHub record. At the meeting the team went through it in this order: what was delivered, the Iteration 1 actions, what went well, what to change, the ten actions for Iteration 3 and the role hand-over. Everything went according to plan: the team agreed with sections 1–6 as written, with no changes. Rakan Ziyan and Mohamed Zereny confirm this record in the review of this pull request.
