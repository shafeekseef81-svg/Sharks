# SHARKS Premium Ocean Edition: release candidate 1

27/12/2026. Branch `local/premium-ocean-rc1` (local only). AI assistance (academic disclosure): the integration,
its fixes and this report were produced with Claude Code (Anthropic) for Mohamed Zereny, who reviews them.
Each member's branch keeps its own commits and authorship. The pictures and audio files are AI-generated.

## 1. What is inside

`main` (`440eb34`, which holds B21 from PR #199 and Shafeek's Linux fix from PR #201) plus, as merge commits in this order: B16 (#198), B21,
B19, B20 (contains B19), B18, Premium Ocean, B22.

| Step | Conflicts | Tests after the step (failures 0) |
|---|---|---|
| B16 | none | 1119 passed, 1 skipped |
| B21 | none | 1131 passed, 1 skipped |
| B19 | none | 1137 passed, 1 skipped |
| B20 | none | 1143 passed, 1 skipped |
| B18 | none | 1157 passed, 1 skipped |
| Premium Ocean | `build.sh` | 1167 passed, 1 skipped |
| B22 | `build.bat`, `build.sh`, `test.bat`, `VisualEvents` | 1231 passed, 1 skipped (Bug Hunter test not yet written) |

`build.bat` passed after every step. Then `main` was merged twice, without conflicts: after #199 (nothing new in
the files) and after #201 (`OceanTable`, `QuestionManagementView` and their test). The candidate commit is
`bb81f38`.

### Changes made by the integration (review these)

| Change | File and owner |
|---|---|
| Build scripts keep every step of B21, Premium Ocean and B22 | `build.*`, `test.bat` (Rakan) |
| One `VisualEvents`: B22's API unchanged; animation moments observed with `observe()`, not heard by audio | Rakan and Mohamed |
| Bug Hunter connected: `resultsView.setMatch(game.matchRecord())`, with a test on a real match | `NavigationController` (Rakan) |
| One picture decoder: `OceanArtwork` calls `Assets.packed` | `OceanArtwork` (Shafeek) |
| Lightning thunders: the board announces each flash once, not under a card or pause menu; flashes 24 s apart, were 9 s | `BoardComponent`, `OceanWeather` |
| "188 squares" no longer cut off on the Hard screen | `GameBoardView` |

Sound has one source per effect: `Sfx` for the nine older sounds, `VisualEvents` for the ten new ones (B22's test
`noSoundHasTwoSources`). `B22_Audio.md` still says lightning is not yet connected: it now is.

## 2. Test results

Final results are in `TEST_RESULTS.txt` beside this report.

Covered by automated tests: the three levels, game history, statistics, question management, replay, pause,
victory, reduced motion, audio scenes, mute, volumes and saved settings, and the packed pictures.

Looked at off-screen at 1010x603: the three boards with Hebrew and 12-letter names, pause menu, history,
statistics, administrator login and results. At 100% scaling nothing was cut after the fix above.

### CI on the pushed branch

**Candidate `bb81f38`: all three platforms passed** (run 52020158625, `workflow_dispatch`, 27/12/2026). 1237 tests
on each, 0 failed.

| Platform | Passed | Skipped | Aborted | Aborted checks |
|---|---|---|---|---|
| Ubuntu | 1234 | 1 | 2 | real audio device (runner has none); original audio files |
| Windows | 1234 | 1 | 2 | the same two |
| macOS | 1230 | 1 | 6 | keyboard focus (5: B11 R5, three overlay focus returns, T2-15 D3); original audio files |

Skipped everywhere: the administrator password check (needs `SHARKS_ADMIN_PASSWORD`). An aborted check states an
assumption the machine does not meet; it neither passed nor failed. So macOS keyboard focus and sound output on a
real device are **not** verified by CI. The first macOS job was cancelled because GitHub assigned no runner; only
that job was run again. The original audio files were checked on the development PC (all 32 hashes match).

History: run 52017564992 on `0aed4df` failed 2 layout tests on Ubuntu (Q-038's answered card 582 px of 576; a
12-letter name 156 px of 142). `ec33407` fixed both; no test was changed.

### Audio loops, measured from the originals

- No dropout or gap at any music or ambience join. The ambiences stay within their normal swell there.
- `music-question`: loudness goes from about -22 to -13 dB as the loop restarts, over its phrase. The sample jump
  at the join (251) is below many ordinary steps in the same file (552), so a click is unlikely. Needs an ear.
- `music-hard` is about 6 dB louder than the other music (-13 against -19 to -21 dB RMS). Rakan listened and keeps it (#200).

## 3. Remaining limitations

- **Audio listening:** Rakan ran RC1 and listened to the B22 sounds on 27/12 (issue #200): all fine, and the louder Hard music stays. A device and checklist were not recorded.
- **The game window was not opened**, to avoid taking over the computer. No mouse or keyboard input was sent.
- **Linux and macOS:** automated tests only; nobody has played the game there.
- Display scaling: faithful off-screen renders at 125% and 150% of the Hard board, pause, history, statistics and
  login showed nothing cut. The clipping seen earlier came from the renderer. A real screen is still worth a look.
- Shafeek's seven pictures and Premium Ocean's have the same names and different files; both are packed (about 1 MB).
- Thunder has its own test only for flash timing, not for the board's announcement.
- AI-drafted explanations in `CourseNotes` (B18) still need review against the course slides.
- Moodle accepts up to 7 GB in 20 files (checked by Mohamed), so the 62 MB ZIP is no problem.

## 4. Manual acceptance checklist

**Start**
- [ ] Extract `SHARKS-RC1-test.zip` to a new folder and double-click `run.bat` (no network)
- [ ] Opening music, then menu music

**Once on each level**
- [ ] 2, 3 and 4 players to the results screen; Play Again; Main Menu
- [ ] Capture, Double Block, protected square, a 6, special die, each surprise
- [ ] Question right, wrong and "No Answer": the whole card stays visible, with the explanation
- [ ] Results show the Bug Hunter and topics (Medium, Hard); Replay with The Tide, then back

**Sound**
- [ ] Each moment sounds once, never twice; on Hard, thunder follows the lightning
- [ ] Pause lowers the music; Sound Settings sliders work; M mutes; settings survive a restart
- [ ] Listen to every loop join

**Screens and access**
- [ ] History, filters, Statistics, Export to Excel; How to Play
- [ ] Administrator login; add, edit, delete a question; change password
- [ ] Keyboard only: Tab, Shift+Tab, Space, Enter, Esc
- [ ] Reduced motion chosen on the setup screen
- [ ] Display scaling 100%, 125%, 150%; a second computer; a machine with no audio device

**Before submitting**
- [x] Branch pushed; CI green on Windows and macOS
- [x] Moodle upload limit checked
- [x] CI green on Ubuntu, on `bb81f38`
- [ ] Team reviews the integration changes in section 1
- [ ] AI assistance and AI-generated assets declared; each member can explain their code

## 5. Bonus evidence matrix

No bonus points are guaranteed.

| Bonus | Owner | User benefit | Type | Evidence | Limitation |
|---|---|---|---|---|---|
| B12 How to Play, B13 pause, B14 statistics, B15 Excel export | Rakan | Learn, pause, review, share | Additional | their tests (in `main`) | |
| B16 QA: mutation testing and coverage | Rakan | Trust in the rules | Extra QA | `docs/B16_QA_Report.md` | Measured before this integration |
| B17 match replay | Mohamed | Review the match | Additional | `ReplayScreenTest` | |
| B18 answer card and Bug Hunter | Mohamed | Learn from each answer | Additional | `LearningCardTest`, `BugHunterTest`, `ReplayScreenTest` | Explanations need review |
| B19 Sharks Lab | Mohamed | Rules checked over many games | Extra QA | `docs/SHARKS_LAB.md`, `RulesSoakTest` | |
| B20 The Tide | Mohamed | Who was likely to win, move by move | Additional | `WinForecastTest` | A simulation estimate |
| B21 secondary screens | Shafeek | One visual identity | UI quality (NFR-23, NFR-24) | `SecondaryScreensLookTest`, `docs/B21_SecondaryScreens.md` | |
| Premium Ocean: levels, sharks, effects, reduced motion | Mohamed | The level and the moves are easy to read | Additional and UI quality | `LayoutFitTest`, `AnimationEventsTest`, renders | Effects judged by eye |
| B22 audio | Rakan | Feedback by ear, own volume control | Additional | 67 tests, `docs/B22_Audio.md` | Listened to by Rakan (informal, #200) |
