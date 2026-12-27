# B22: Audio system (Premium Ocean Edition)

Owner: Rakan Ziyan. Branch `feature/rakan/B22-audio`, based on `main` 0db2a7a. Uses Java and Java Sound only, with no new library. (B21 is Shafeek's secondary-screens bonus.)

## What it adds
- **Three channels:** music, ocean ambience and sound effects, mixed into one Java Sound line (44.1 kHz, 16-bit, stereo). Each channel has its own volume, and a master volume and mute sit above them.
- **Scene music:** opening, main menu, player setup, Easy/Medium/Hard game, question card, final stretch, victory, and a quieter Match Replay.
- **Smooth changes:**
  - Tracks fade in, fade out and crossfade with equal power.
  - Loops join on the exact sample.
  - Changing volume or mute never clicks: the change is smoothed over 20 ms.
- **The game's existing sound calls are kept.** The nine `Sfx.play(...)` calls of B8 (dice, steps, landing, capture, answers, surprise, finish, fanfare) are unchanged in the screens, but now play the recorded files. B8's own sound line is gone, and B8's sounds made in code are the fallback when a file is missing.
- **Ten new moments are announced through `VisualEvents`:** button, screen change, new turn, tail strike, dice landing, six, multiplying special die, Double Block, protection square, and lightning (thunder). Each moment gets its own recorded sound.
- **No double playback:**
  - Every effect has exactly one source: `Sfx` for B8's nine sounds, `VisualEvents` for the ten new ones.
  - The same effect asked for again within its minimum gap is recognised as a repeat and not played.
  - Listeners and the button watcher are installed once.
- **Mix rules:**
  - The music dips 4 dB under big effects (capture, finish, fanfare, thunder), then recovers.
  - Pausing lowers the music and ambience by 10 dB.
  - A soft limiter keeps the output below 0.98 of full scale.
- **Sound Settings:** sliders for master, music, ambience and effects, plus the Sound switch. They open from the pause menu and are saved in `data/audio.properties` next to the program. M and the existing Sound switches now mute everything, and the choice is remembered between runs.
- **Never stops the game:**
  - A missing or unreadable file falls back to sound made in code.
  - With no audio device, or after an audio error, the game goes on silently.
  - Sound is off in instant mode (the tests), without a display, and with `-Dsharks.sound=off`.

## Architecture
```
 Screens (B8 moments) ── Sfx.play(sound) ─────────────┐
                                                      ▼
 Controllers / button watcher ── VisualEvents.fire ─► AudioDirector ──► AudioEngine ──► one SourceDataLine
 (new moments)                    (listeners)         (scenes, effects,  (mixing thread)   (Java Sound)
                                                       repeat rule)
 NavigationController / GameController / Main ── scene, game, question, final, pause ──┘
                                                      │
                              AudioLibrary (/audio/... in the JAR, fallbacks)
                              AudioSettings (data/audio.properties)
```

| Class | Role |
|---|---|
| `View.components.Sfx` | B8's API, unchanged for its callers (`play`, `audible`, `isMuted`, `setMuted`, `takeRequested`). Each of its nine sounds plays the `SoundEffect` of the same name. B8's synthesis is the fallback for its sounds. |
| `View.components.VisualEvents` | Moments shown on screen, announced to listeners: `fire`, `listen`, `stopListening`, and `watchButtons` (one global mouse listener: a left click released on an enabled button). A failing listener is skipped. |
| `View.audio.AudioDirector` | The single entry point. Scenes (`opening`, `scene`, `game`, `replay`, `questionOpened`/`questionClosed`, `finalStretch`, `paused`); effects (`effect`, with the repeat rule); and `visual(event)`, which the shared director gets from `VisualEvents`. |
| `View.audio.AudioEngine` | The mixer. Public methods only queue a command, so the Swing thread never waits. `render()` is a plain method that the tests call without a device. A daemon thread writes 10 ms blocks to an 80 ms line buffer. |
| `View.audio.Voice`, `Slot` | `Voice` is one playing sound and its fade curve. A `Slot` is either the music or the ambience: one track is heard while the others fade out, and a held track waits in silence at its position. |
| `View.audio.AudioLibrary` | Loads and caches the WAV files, with generated fallbacks. |
| `View.audio.ImaAdpcm`, `WavFile`, `PcmData`, `AudioData` | The sound data. IMA ADPCM (4:1) is decoded in plain Java while it plays. |
| `View.audio.AudioSettings` | Volumes and mute, saved to and loaded from the data folder. |
| `View.audio.AudioSettingsPanel` | The sliders and the Sound switch, plus `card(director, onBack)` for the pause menu's overlay. |
| `View.audio.SoundEffect` | The 19 effects: file, level, whether it ducks the music, its minimum repeat gap, and a fallback made in code. |

## Who triggers which sound
| Effect | Source | Where |
|---|---|---|
| ROLL, STEP, LAND, CAPTURE, FINISH | `Sfx.play` (B8, unchanged) | `DiceComponent`, `BoardComponent` animations |
| CORRECT, WRONG, SURPRISE | `Sfx.play` (B8, unchanged) | `QuestionDialog`, `SurpriseDialog` |
| VICTORY | `Sfx.play` (B8, unchanged) | `GameResultsView` |
| BUTTON | `VisualEvents.Event.BUTTON_PRESSED` | `VisualEvents.watchButtons()`, installed by `NavigationController` |
| SCREEN | `SCREEN_SHOWN` | `NavigationController.show`, on a real change (not when returning to the results from a replay, as in B17) |
| TURN | `TURN_STARTED` | `GameController.startTurn`, when the player changes ("roll again" is not a new turn) |
| TAIL_SLAP | `TAIL_STRIKE` | `GameController.roll`, as the roll starts |
| DICE_LAND, then SIX or SPECIAL_DIE | `DICE_LANDED`, `SIX_ROLLED`, `SPECIAL_DIE` | `GameController.afterRoll`, where the board shows the roll. At most one reward; a cancelled third 6 gets none. |
| DOUBLE_BLOCK or PROTECTION | `DOUBLE_BLOCK`, `PROTECTION` | `GameController.afterMove`, one of them only |
| THUNDER | `LIGHTNING`, or the director's own timer | The timer plays thunder every 45 to 120 s in a Hard game. Once the board announces lightning, the timer stops for the session. |

**Repeat rule.** Each effect has a minimum gap, from 20 ms (a step may sound 30 times a second) to 8 s (thunder). A request that comes sooner after the same effect is recorded as `effect X repeat` and not played. Different effects never block each other.

**Why it matters for the redesign:** if a redesigned animation announces its own moment (for example the tail strike at the exact frame), the controller's call for that moment should be removed. If both stay for a while, the moment is still heard only once.

## Scenes
| Scene | Music | Ambience | Reported by |
|---|---|---|---|
| Opening | music-opening, once, to its end | amb-underwater, 3 s fade | `Main.launch` |
| Main menu, History, Statistics, How to Play, Admin | music-menu (not restarted between them) | amb-underwater | `NavigationController.show` |
| Player setup | music-setup | amb-underwater | `NavigationController.show` |
| Easy / Medium / Hard game | music-easy / -medium / -hard | amb-easy / -medium / -hard | `NavigationController.show` |
| Question card | music-question; the level's music waits and resumes where it stopped | unchanged | `GameController` question overlay |
| Final stretch (a player has 3 of 4 pieces home) | music-final until the game ends | unchanged | `GameController.afterMove` |
| Results | music-victory once, 0.9 s after the fanfare | amb-underwater | `NavigationController.showResults` |
| Match Replay | the level's music and ambience, 8 dB quieter | | `NavigationController.showReplay` |
| Results again after a replay | none | amb-underwater | `NavigationController.closeReplay` |

- **Fade times:** music 1.2 s, question card 0.8 s, ambience 2 s.
- **Default volumes:** master 85, music 70, ambience 60, effects 80.
- **Gain:** the square of the slider position.

## Files changed outside the audio package
| File (owner) | Change |
|---|---|
| `src/View/components/Sfx.java` (Mohamed, B8) | Same nine sounds and same public methods. `play` now calls `AudioDirector.shared().effect(sound.effect(), B8 fallback)`. The B8 mixing thread and line are removed. Mute is kept in `AudioSettings`. |
| `src/View/components/VisualEvents.java` (new) | The visual moments and the button watcher. |
| `src/Controller/NavigationController.java` | Scene per screen; `SCREEN_SHOWN`; installs the button watcher. |
| `src/Controller/GameController.java` | Pause, question and final-stretch reports; Sound Settings overlay; announces turn, tail strike, dice landing, six, special die, Double Block and protection. |
| `src/Controller/Main.java` | `launch()` starts the opening. |
| `src/View/PauseMenu.java` | Optional "Sound Settings" button (`pause.soundSettings`). |
| `build.sh`, `build.bat` | Copy `resources/` next to the classes, so the tests and the fat JAR find `/audio/...`. `build.bat` also compiles `src\View\audio`. |
| `test.bat` | Also compiles `test\View\components`, which it skipped before, and `test\View\audio`. |

No screen of Mohamed's or Shafeek's (`*View.java`, `BoardComponent`, `DiceComponent`, `QuestionDialog`…) is changed: their `Sfx.play` calls work as they are. `README.md` is unchanged, to avoid conflicts with the open pull requests.

## Assets
- 32 AI-generated originals supplied by Mohamed (OpenAI Sound via ChatGPT, 26/12/2026). The prompts are in `resources/audio/PROVENANCE.txt`.
- **Conversion:** `tools/audio/ConvertAssets.java` checks each file against the asset manifest (section 6). It encodes music (stereo) and ambience (mono) to IMA ADPCM in pure Java, and copies the effects as PCM. 83.6 MB in, 21.9 MB out. Run it with:
  `java -cp build/classes tools/audio/ConvertAssets.java <assets> resources/audio [report]`
- **The originals are preserved:**
  - The tool only reads them.
  - `resources/audio/ASSETS.tsv` records, for each file, the SHA-256 of the original and of the converted file, with frames, peak, loop seam and SNR.
  - `AudioQualityTest` checks the converted files against those values on every run.
  - If the environment variable `SHARKS_AUDIO_ORIGINALS` points at the originals folder, the test also checks that each original's SHA-256 is unchanged.

**Acceptance check, 26/12/2026:**
- All 32 files pass: 44.1 kHz, 16-bit, channels as specified, effects within their maximum length, peaks at or below −1 dBFS.
- Findings to listen to:
  - **Short loops:** `music-menu`, `music-setup`, `music-medium`, `music-question` and `music-final` are shorter than the manifest's 60 or 30 s (56.25, 57, 57.5, 26.25 and 58 s). Each is a whole number of bars at its tempo, so it still loops on the beat.
  - **`music-question` loop join:** the jump at the join is 10× the usual step, in the original file too. It needs a listen, and may need a new loop from Mohamed.
  - **`music-easy`:** SNR is 31.6 dB after compression, and its peak drops 0.83 dB. The other music stays within 0.15 dB.
  - **Ambience hiss:** `amb-easy`, `amb-medium` and `amb-hard` keep about 30 dB SNR. Listen for hiss in quiet passages. If it is audible, store them as PCM instead (about +6 MB).

## Tests
66 new JUnit tests:

| Test | Count | What it checks |
|---|---|---|
| `ImaAdpcmTest` | 6 | Codec quality, exact length, block starts, WAV files |
| `AudioEngineTest` | 11 | Fades, equal-power crossfade, sample-exact loop, channels, mute, limiter, ducking, pause, held tracks, the opening playing to its end |
| `AudioDirectorTest` | 18 | Scenes and their tracks; question resume; final stretch; replay at −8 dB; opening → menu; victory once; thunder; effects. Also: each visual moment's sound; Sfx and visual moments never share a sound and together use all 19; the repeat rule (a moment reported twice plays once, steps still 30 a second); lightning takes over the thunder; the shared director hears each moment once. |
| `AudioSettingsTest` | 5 | Save and load, clamping, a damaged file, test runs write no file |
| `AudioAssetsTest` | 7 | The 32 files against the manifest, provenance, fallbacks |
| `AudioQualityTest` | 5 | The manifest's SHA-256 values; peaks; exact length; SNR ≥ 28 dB; decoded loop seam no worse than the original; the originals unchanged, when `SHARKS_AUDIO_ORIGINALS` is set |
| `AudioControlsTest` | 1 | Sliders and Sound switch |
| `AudioPlaybackTest` | 2 | Decoding and mixing are at least 10 times faster than real time (no device needed). The real sound device at master 0: real time (±8 %, median of three 2-second windows, so a momentary pause of a shared CI server does not decide it), a loop keeps playing, an effect starts and ends, no fallback. The device check skips itself without a device. |
| `VisualEventsTest` | 4 | Listeners hear each moment once and in order; a failing listener is skipped; button presses; the watcher is installed once |
| `SfxRecordedTest` | 3 | Each B8 sound reaches the audio system once, as the recorded effect of the same name; `Sfx` has no sound line of its own; mute is shared |
| `GameAudioTest` | 4 | The real screens: music per screen; a whole Medium game (each announced moment reaches the audio system exactly once, at most one reward per roll, B8's fanfare once); pause and Sound Settings; replay and back, silently |

**Results, 26/12/2026:**
- `./test.sh`: 1176 found, 1175 successful, 1 skipped, 0 failed.
- `test.bat` (run by its full path): the same counts.
- The baseline on `main` is 1111 tests.
- `build.sh` builds a 20.6 MB `EducationalLudo.jar`. It ran alone from a clean folder for 12 s, sound muted through its settings file, with no error output.

**After merging `main` (B21 #199 and #201), 27/12/2026:**
- `./test.sh` and `test.bat`: 1190 found, 1188 successful, 1 skipped, 0 failed.
- With the sturdier device test (27/12): 1191 found, 1190 successful, 1 skipped, 0 failed, with `SHARKS_AUDIO_ORIGINALS` set. Without it, the originals check aborts as intended (1189 successful, 1 aborted).
- `build.sh` builds a 21.7 MB `EducationalLudo.jar` with the 59 sound files and B21's 8 pictures.
- Rakan played the game from the branch's JAR on 26/12: every scene and sound worked and sounded right.

## Limits
- I can't judge by ear whether the mix and the loop joins sound right. The listening checklist below is for a person.
- The opening plays to its end (8 s). A screen chosen during those seconds gets its music when the opening ends.
- On Windows, the DirectSound line drains slowly for about the first second after it opens, then runs at real time. The first second of the opening may start late.
- **Development settings file:** tests that switch the Sound off and on outside instant mode (B8's `SfxTest`) save the default settings to `build/classes/data/audio.properties`, next to the other development data. Every build deletes that folder. The JAR's own `data/` is never touched by the tests.
- **ZIP size:** the release ZIP (`tools/make_iteration3_zip.py`) holds the sources with `resources/` (about 22 MB of sounds) and the JAR (21.7 MB, sounds and B21's pictures included). Measured after merging main on 27/12: 54.7 MB (the A6 submission was 17.5 MB). The Moodle upload limit has not been checked.
- **Thunder:** the board can bring thunder with `VisualEvents.fire(VisualEvents.Event.LIGHTNING)` once Mohamed draws lightning on the Hard board. This needs agreeing with him.

## For teammates
- **A new visual moment:** add a value to `VisualEvents.Event`, give it a `SoundEffect` in `AudioDirector.soundOf` (the compiler insists), and fire it where the moment is shown.
- **An existing B8 moment:** keep calling `Sfx.play(...)`. Do not also fire a visual event for it; `AudioDirectorTest.noSoundHasTwoSources` fails if the two lists overlap.
- **Another screen:** call `AudioDirector.shared().scene(AudioDirector.Scene.MENU)`, or `SETUP` and so on. Repeating the scene that is already playing changes nothing.
- **A settings screen:** `new AudioSettingsPanel(AudioDirector.shared())` drops the sliders into any dark panel.

## Listening checklist
- [ ] Opening, then the menu music, with no gap
- [ ] Setup music
- [ ] Easy, Medium and Hard music and ambience
- [ ] Question card in and out, with the level's music resuming where it stopped
- [ ] Final stretch music
- [ ] Victory music after the fanfare
- [ ] Replay is quieter; coming back is silent
- [ ] Pause: music and ambience quieter
- [ ] Sound Settings sliders, the M key, settings kept after a restart
- [ ] Button tick, screen whoosh, turn signal, tail slap and dice landing in time with the screen
- [ ] No sound twice: one dice landing per roll, one tick per click
- [ ] No click at any loop join, especially `music-question`
- [ ] Hiss in the quiet parts of the Easy, Medium and Hard ambiences
- [ ] Missing-file fallback: rename one file in `build/classes/audio` and run from `build/classes`
