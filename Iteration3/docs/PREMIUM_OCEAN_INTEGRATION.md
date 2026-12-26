# Premium Ocean: integration, audio, evidence and release checks

State on 2026-12-26. AI assistance: Claude Code wrote this code, its tests and this document for Mohamed, who
reviews them.

## 1. Branches and pull requests

| Branch | PR | Base | State |
|---|---|---|---|
| `feature/rakan/B16-qa` | #198 | current `main` | mergeable, checks pass |
| `feature/shafeek/B21-secondary-screens` | #199 | current `main` | mergeable, **Ubuntu check fails**, **breaks `build.bat`** |
| `feature/mohamed/B19-sharks-lab` | none | 12 behind | contained in B20 |
| `feature/mohamed/B20-tide` | none | 12 behind | merges cleanly |
| `feature/mohamed/B18-answer-card` | none | 12 behind | merges cleanly |
| `feature/mohamed/premium-ocean` | none | current `main` | uncommitted |
| `feature/mohamed/B3`, `B5` | drafts #162, #164 | old | not part of this plan; #162 conflicts |

Rakan has no audio branch on the remote yet. `B8-reef-sound` is old and already in `main`.

### Two blockers in B21 (owner: Shafeek, with Rakan for the build script)

1. `build.bat` lists its source folders by hand, so the new `View\ocean` package is missing and the Windows build
   fails (reproduced on B21 alone). Fix: add `src\View\ocean\*.java` to the `javac` line.
2. Ubuntu test failure: at the 1006 px window `questions.stats` needs 955 px and has 926 (wider Linux fonts).

### Order

1. #198 (B16).
2. #199 (B21), after both fixes.
3. B20 (includes B19). Then open B18.
4. B18.
5. Premium Ocean last, because it shares files with B18.
6. Rakan's audio.

### Conflict analysis

Trial on a temporary detached worktree from `main`: B16, B21, B20, B18 and Premium Ocean were applied in that
order as three-way patches. No textual conflict. `./test.sh`: **1163 passed, 1 skipped, 0 failed**. With the
`build.bat` fix, the JAR builds, also from a clean copy. No branch was changed.

Shared files between Premium Ocean and B18: `QuestionDialog`, `GameResultsView`, `CustomButton`, `Theme`. They
merge, but **look at the answered question card with B18's learning text** at both window sizes.
B18's Bug Hunter still needs its `NavigationController` hookup (Rakan's file).

## 2. Audio instructions (Rakan)

**One sound, one trigger.** `Sfx.play(...)` calls already exist for the moments below and tests check them through
`Sfx.takeRequested()`. Do not play these from `VisualEvents` as well, or each will sound twice. Replace the sound
*inside* `Sfx` (same enum, recorded samples with the generated sound as fallback).

| Existing `Sfx.Sound` | Called from | Matching event: do not also play |
|---|---|---|
| `ROLL` | `DiceComponent.roll` | `DICE_ROLL_STARTED` |
| `STEP` | `BoardComponent.animateAlong` | `SHARK_STEP` |
| `LAND` | `BoardComponent`, after steps and jumps | `SHARK_LANDED` |
| `CAPTURE` | `BoardComponent.animateJump` | `SHARK_CAPTURED` |
| `FINISH` | `BoardComponent.animateJump` | `SHARK_FINISHED` |
| `SURPRISE` | `SurpriseDialog` | `SURPRISE_OPENED` |
| `CORRECT`, `WRONG` | `QuestionDialog` | `ANSWER_CORRECT`, `ANSWER_WRONG` |
| `VICTORY` | `GameResultsView` | `MATCH_WON` |

Use `VisualEvents` only for moments that have no sound today: `DICE_LANDED`, `SIX_ROLLED`, `SHARK_LAUNCHED`,
`SHARK_PROTECTED`, `TURN_CHANGED`.

- Register the listener **once**, at program start. A listener added in a view's constructor is added again for
  every new view, which multiplies sounds and keeps old screens in memory.
- Events arrive on the Swing thread: hand the work to the mixer thread; never load a file there.
- Every new channel must obey `Sfx.isMuted()`; the `M` key, the board switch and the pause menu use it.
- The Replay board fires the same events. `SHARK_STEP` fires at every replay speed, `Sfx.STEP` does not.
- Music and ambience need screen changes, which no event reports: hook them in `NavigationController`.
- Test: one captured piece must request exactly one `CAPTURE`.

## 3. Bonus evidence matrix

No bonus points are guaranteed. "Requirement" means the SRS already asks for it, so it is unlikely to count.

| Feature | User benefit | Type | Files | Tests | Picture | Limitations |
|---|---|---|---|---|---|---|
| Three level environments | The level is felt at once | Additional | `OceanWeather`, `OceanBoard` | board render tests (no weather test) | `board-*.png`, `medium.gif` | Weather moves only in the home harbours |
| Swimming sharks, wake, splash, yacht rocking | Moves are easy to follow | Additional; movement itself is NFR-04 | `BoardComponent`, `OceanBoard` | `MovementAnimationTest`, `TimingTest` | `event-swimming.png`, `event-capture.png` | Effects themselves are checked by eye |
| Double Block chain ring | A blocking rule becomes visible | Additional; the rule is FR-28 to FR-30 | `BoardComponent` | none for the ring | `event-double-block.png` | Shared route only |
| Protection shield | Explains why a piece is safe | Additional; the rule is FR-27 | `BoardComponent` | `VisualEventsTest` (event) | `event-protected.png` (before the contrast fix) | Shield lasts under a second |
| Race lanes on player cards | Who is ahead, at a glance | Additional | `GameBoardView` | `LayoutFitTest` (layout) | `board-*.png` | Average of four sharks |
| Visual event hooks | Audio without touching game code | Engineering | `VisualEvents` | `VisualEventsTest` | none | No consumer yet |
| Rendering speed-up | Board stays responsive | NFR quality | `OceanBoard`, `OceanBackground` | measurements only | report | Measured on one PC at 125% |
| Question card shows all of itself | Verdict and question both visible | Bug fix | `ModalOverlay`, `QuestionDialog` | `LayoutFitTest` | none | Was in `main`: 113 px hidden |
| Reduced motion and RTL names | Accessibility | NFR-24, B9 extension | `Theme`, `BoardComponent` | `LayoutFitTest`, `VisualEventsTest` | `hebrew-*.png`, `reduced-motion.png` | Not tried with a screen reader |

Pictures are in `C:\Ludo\SHARKS-DESIGN\screenshots\` (outside the repository): copy those you use into the bonus
document. The artwork in `res/images` is AI-generated and must be declared.

## 4. Release acceptance checklist

Dates: code to the other group **29/12 23:59**; Assignment 7 **01/01 23:59**; talk 04/01.

**Build and package**
- [ ] `build.bat` and `build.sh` both succeed from a freshly extracted ZIP (not from the working folder)
- [ ] `run.bat` and `run.sh` start the game with no network
- [x] Premium tree alone: JAR 6.7 MB
- [x] Combined trial tree: JAR 6.8 MB; ZIP with sources, assets, libraries and JAR 25.9 MB
- [ ] ZIP is under the Moodle upload limit (limit not known yet)
- [ ] B21's `assets/images` decided: packed into the JAR or shipped beside it

**Platforms**
- [ ] CI green on Windows, macOS and Ubuntu (B21 currently fails Ubuntu; Premium has not run in CI)
- [ ] Check long names on Linux: font widths differ, and `LayoutFitTest` measures them
- [ ] A second computer; display scaling 100%, 125% and 150%
- [ ] Project in a folder whose path has Hebrew letters and spaces

**Full game by hand, once per level**
- [ ] 2, 3 and 4 players, to the results screen; Play Again; Main Menu
- [ ] Capture, Double Block, protected square, each question level, each surprise
- [ ] Question answered right, wrong and "No Answer"; the card shows everything afterwards
- [ ] Pause, resume, leave a game, Replay, History, export
- [ ] Keyboard only: Tab, Shift+Tab, Space, Enter, Esc, M
- [ ] Reduced motion chosen on the setup screen
- [ ] With sound, muted, and with no audio device

**Submission**
- [ ] Source and launcher, closure presentation, bonus document
- [ ] AI assistance and AI-generated artwork declared
- [ ] Each member can explain their own code
- [ ] `git log` shows the right authors
