# B22: Audio system (Premium Ocean Edition)

Owner: Rakan Ziyan. Branch `feature/rakan/B22-audio`, based on `main` 0db2a7a. Uses Java and Java Sound only, with no new library. (B21 is Shafeek's secondary-screens bonus.)

## Status: independent infrastructure, not wired in yet
This branch adds only new files: the `View.audio` package, the sound files, a converter tool and tests. **No shared view, controller or build script is changed**, so Mohamed's and Shafeek's redesign work cannot conflict with it.

Until the hooks below are applied, the game runs exactly as on `main` and stays silent apart from B8's `Sfx`.

The hooks were tried out in full and are saved as one patch, [`docs/B22_integration.patch`](B22_integration.patch). Apply it once the redesign of those files has settled. See [Integration hooks](#integration-hooks).

## What it provides
- **Three channels:** music, ocean ambience and sound effects. They are mixed into one Java Sound line (44.1 kHz, 16-bit, stereo). Each channel has its own volume, and a master volume and mute sit above them.
- **Scene music:** opening, main menu, player setup, Easy/Medium/Hard game, question card, final stretch, victory, and a quieter Match Replay.
- **Smooth changes:**
  - Tracks fade in, fade out and crossfade with equal power.
  - Loops join on the exact sample.
  - Changing volume or mute never clicks: the change is smoothed over 20 ms.
- **19 recorded effects:**
  - The 9 sounds of B8.
  - 10 new moments: button, screen change, new turn, tail slap, dice landing, six, multiplying special die, Double Block, protection square, and thunder in Hard games.
- **Mix rules:**
  - The music dips 4 dB under big effects (capture, finish, fanfare, thunder), then recovers.
  - Pausing lowers the music and ambience by 10 dB.
  - A soft limiter keeps the output below 0.98 of full scale.
- **Sound Settings:** sliders for master, music, ambience and effects, and a Sound switch. They are saved in `data/audio.properties`, which goes through `Model.DataFolder`.
- **Never stops the game:**
  - A missing or unreadable file falls back to sound made in code.
  - With no audio device, or after an audio error, the game goes on silently.
  - Sound is off in instant mode (the tests), without a display, and with `-Dsharks.sound=off`.

## Architecture
```
 Screens / GameController ──► AudioDirector ──► AudioEngine ──► one SourceDataLine
  (where the player is)       (which tracks)    (mixing thread)    (Java Sound)
            │                       │                 ▲
            └──► Sfx.play(sound) ───┼─────────────────┘  effects channel
                 (after the hook)   ▼
                       AudioLibrary (/audio/... on the classpath, fallbacks)
                       AudioSettings (data/audio.properties)
```

All classes are in the package `View.audio`. The package imports nothing from `Controller`, so `MvcDependencyTest` holds.

| Class | Role |
|---|---|
| `AudioEngine` | The mixer. Public methods only queue a command, so the Swing thread never waits. `render()` is a plain method that the tests call directly, without a sound device. A daemon thread writes 10 ms blocks to an 80 ms line buffer. |
| `Voice`, `Slot` | `Voice` is one playing sound and its fade curve. A `Slot` is either the music or the ambience: one track is heard while the others fade out. A *held* track waits in silence at its position. |
| `AudioDirector` | The single entry point for screens: `opening`, `scene`, `game`, `replay`, `questionOpened`/`questionClosed`, `finalStretch`, `paused`, `thunder`, `effect`. |
| `AudioLibrary` | Loads and caches the WAV files, with generated fallbacks. |
| `ImaAdpcm`, `WavFile`, `PcmData`, `AudioData` | The sound data. IMA ADPCM (4:1) is decoded in plain Java while it plays. Every block starts from an exact sample, so a loop jump adds no error. |
| `AudioSettings` | Volumes and mute, saved to and loaded from the data folder. |
| `AudioSettingsPanel` | The sliders and the Sound switch, plus `card(director, onBack)` for an overlay. |
| `ButtonSounds` | One global mouse listener that ticks for every enabled button, with no screen edited. Not installed until the hook. |
| `SoundEffect` | The 19 effects: file, level, whether it ducks the music, and a fallback made in code. |

## Scenes
| Scene | Music | Ambience | Reported by (after the hook) |
|---|---|---|---|
| Opening | music-opening, once, to its end | amb-underwater, 3 s fade | `Main.launch` |
| Main menu, History, Statistics, How to Play, Admin | music-menu (not restarted between them) | amb-underwater | `NavigationController.show` |
| Player setup | music-setup | amb-underwater | `NavigationController.show` |
| Easy / Medium / Hard game | music-easy / -medium / -hard | amb-easy / -medium / -hard | `NavigationController.show` |
| Question card | music-question; the level's music waits and resumes where it stopped | unchanged | `GameController` question overlay |
| Final stretch (a player has 3 of 4 pieces home) | music-final until the game ends | unchanged | `GameController.afterMove` |
| Results | music-victory once, 0.9 s after the fanfare | amb-underwater | `NavigationController.show(RESULTS)` |
| Match Replay | the level's music and ambience, 8 dB quieter | | `NavigationController.show(REPLAY)` |
| Results again after a replay | none | amb-underwater | `NavigationController.closeReplay` |

- **Fade times:** music 1.2 s, question card 0.8 s, ambience 2 s.
- **Default volumes:** master 85, music 70, ambience 60, effects 80.
- **Gain:** the square of the slider position.

## Integration hooks
`docs/B22_integration.patch` holds every change below. To apply it, run `git apply Iteration3/docs/B22_integration.patch` from the repository root. `docs/.gitattributes` keeps the patch's bytes exact. If a copy of the patch has gained Windows line endings anyway, add `--ignore-whitespace`. On 26/12 it applied cleanly to `main` 0db2a7a, giving 9 files, +436 −92.

| File (owner) | Change |
|---|---|
| `src/View/components/Sfx.java` (Mohamed, B8) | The public API is kept (`play`, `audible`, `isMuted`, `setMuted`, `takeRequested`, `synthesise`). `Sound` gains the 10 new values. `play` sends `SoundEffect.valueOf(sound.name())` to `AudioDirector.shared().effect(...)`. Mute moves into `AudioSettings`, so M and the existing Sound switches mute everything. B8's synthesis stays for its 9 sounds. Callers (`BoardComponent`, `DiceComponent`, `QuestionDialog`, `GameResultsView`…) do not change. |
| `src/Controller/NavigationController.java` | Installs `ButtonSounds` in the constructor. `show(name)` plays `Sfx.Sound.SCREEN` on a screen change, then picks the scene: SETUP, GAME by `lastSettings.difficulty()`, RESULTS or VICTORY, REPLAY, and anything else as MENU. Results reached after a replay make no screen sound (as `ReplayScreenTest` expects). |
| `src/Controller/GameController.java` | Calls `paused(true/false)` in `pause`/`resume`/`open`/`stop`, and adds a **Sound Settings** overlay from the pause menu. `startTurn` plays TURN. `roll` plays TAIL_SLAP. After the roll it plays DICE_LAND, then SPECIAL_DIE (×3 or more) or SIX. `afterMove` plays DOUBLE_BLOCK or PROTECTION and checks for the final stretch. `questionOpened`/`questionClosed` wrap the question overlay. |
| `src/Controller/Main.java` | `launch()` calls `AudioDirector.shared().opening()` before the window opens. |
| `src/View/PauseMenu.java` | Adds an optional "Sound Settings" button (`pause.soundSettings`), shown when `setSoundSettingsAction(...)` is given an action. |
| `build.sh`, `build.bat` | Copy `resources/` into `build/classes`, so the tests and the fat JAR find `/audio/...`. `build.bat` also compiles `src\View\audio`. |
| `test.bat` | Also compiles `test\View\components`, which it skipped before, and `test\View\audio`. |
| `test/Controller/GameAudioTest.java` (new) | 4 tests on the real screens: menu, setup, game and results music; a whole Medium game (seed 11, 3 players); pause and Sound Settings; replay and back. |

**Trial result, 26/12/2026, with the patch applied:**
- `./test.sh`: 1165 found, 1164 successful, 1 skipped, 0 failed.
- `test.bat` (run by its full path): the same counts.

**On this branch without the patch:**
- `./test.sh` compiles everything under `src` and `test`, so it runs the 50 audio tests: 1161 found, 1160 successful, 1 skipped (26/12/2026).
- `test.bat` lists packages by name, so it does not see `View\audio` until the hook adds it.

**If the redesign moves these files,** re-apply the same changes by hand. Every change is a few lines at a named method, and `GameAudioTest` checks them all.

**Optional:** add `*.wav binary` to the shared `.gitattributes`. Git already treats the WAVs as binary because they contain NUL bytes.

## Assets
- 32 AI-generated originals supplied by Mohamed (OpenAI Sound via ChatGPT, 26/12/2026). The prompts are in `resources/audio/PROVENANCE.txt`.
- **Conversion:** `tools/audio/ConvertAssets.java` checks each file against the asset manifest (section 6). It encodes music (stereo) and ambience (mono) to IMA ADPCM in pure Java, and copies the effects as PCM. 83.6 MB in, 21.9 MB out. Run it with:
  `java -cp build/classes tools/audio/ConvertAssets.java <assets> resources/audio [report]`
- **The originals are preserved:**
  - The tool only reads them.
  - `resources/audio/ASSETS.tsv` records, for each file, the SHA-256 of the original and of the converted file, with frames, peak, loop seam and SNR.
  - `AudioQualityTest` checks the converted files against those values on every run.
  - If the environment variable `SHARKS_AUDIO_ORIGINALS` points at the originals folder, the test also checks that each original's SHA-256 is unchanged and recomputes its SNR.

**Acceptance check, 26/12/2026:**
- All 32 files pass: 44.1 kHz, 16-bit, channels as specified, effects within their maximum length, peaks at or below −1 dBFS.
- Findings to listen to:
  - **Short loops:** `music-menu`, `music-setup`, `music-medium`, `music-question` and `music-final` are shorter than the manifest's 60 or 30 s (56.25, 57, 57.5, 26.25 and 58 s). Each is a whole number of bars at its tempo, so it still loops on the beat.
  - **`music-question` loop join:** the jump at the join is 10× the usual step, in the original file too. It needs a listen, and may need a new loop from Mohamed.
  - **`music-easy`:** SNR is 31.6 dB after compression, and its peak drops 0.83 dB. The other music stays within 0.15 dB.
  - **Ambience hiss:** `amb-easy`, `amb-medium` and `amb-hard` keep about 30 dB SNR. Listen for hiss in quiet passages. If it is audible, store them as PCM instead (about +6 MB).

## Tests
50 new JUnit tests in `test/View/audio` (plus the 4 in the patch):

| Test | Count | What it checks |
|---|---|---|
| `ImaAdpcmTest` | 6 | Codec quality, exact length, block starts, WAV files |
| `AudioEngineTest` | 11 | Fades, equal-power crossfade, sample-exact loop, channels, mute, limiter, ducking, pause, held tracks, the opening playing to its end |
| `AudioDirectorTest` | 13 | Each scene and its tracks, the question resume, final stretch, replay at −8 dB, opening → menu, victory once, thunder, effects |
| `AudioSettingsTest` | 5 | Save and load, clamping, a damaged file, test runs write no file |
| `AudioAssetsTest` | 7 | The 32 files against the manifest, provenance, fallbacks |
| `AudioQualityTest` | 5 | The manifest's SHA-256 values; peaks; exact length; SNR ≥ 28 dB; decoded loop seam no worse than the original; the originals unchanged, when `SHARKS_AUDIO_ORIGINALS` is set |
| `AudioControlsTest` | 2 | Button tick, sliders and switch |
| `AudioPlaybackTest` | 1 | The real sound device at master 0: playback keeps real time (±8 %) over 2 s, a loop keeps playing, an effect starts and ends, no fallback is used. It skips itself when there is no device. |

## Limits
- I can't judge by ear whether the mix and the loop joins sound right. The listening checklist below is for a person.
- The opening plays to its end (8 s). A screen chosen during those seconds gets its music when the opening ends.
- On Windows, the DirectSound line drains slowly for about the first second after it opens, then runs at real time. The opening's first second may start late; `AudioPlaybackTest` therefore warms up for 1.5 s.
- The release ZIP (`tools/make_iteration3_zip.py`) takes the whole `Iteration3` folder, so after the hook it holds `resources/` (about 22 MB) and the JAR (about 21 MB): about 43 MB. The Moodle upload limit has not been checked.
- Thunder: the director plays a rare thunder in Hard games (every 45 to 120 s). If Mohamed draws lightning on the Hard board, the board should call `AudioDirector.shared().thunder()` and that timer can go. This needs agreeing with him.

## For teammates
- **Another screen:** call `AudioDirector.shared().scene(AudioDirector.Scene.MENU)`, or `SETUP` and so on. Repeating the scene that is already playing changes nothing.
- **A settings screen:** `new AudioSettingsPanel(AudioDirector.shared())` drops the sliders into any dark panel.
- **A new effect:** add a value to `SoundEffect` (and to `Sfx.Sound` after the hook), put the WAV in `resources/audio/sfx/`, and give it a fallback in `SoundEffect.synthesise`.

## Listening checklist (after the hook)
- [ ] Opening, then the menu music, with no gap
- [ ] Setup music
- [ ] Easy, Medium and Hard music and ambience
- [ ] Question card in and out, with the level's music resuming where it stopped
- [ ] Final stretch music
- [ ] Victory music after the fanfare
- [ ] Replay is quieter; coming back is silent
- [ ] Pause: music and ambience quieter
- [ ] Sound Settings sliders, the M key, settings kept after a restart
- [ ] No click at any loop join, especially `music-question`
- [ ] Hiss in the quiet parts of the Easy, Medium and Hard ambiences
- [ ] Missing-file fallback: rename one file in `build/classes/audio` and run from `build/classes`
