# Libraries in `lib/`

Both files come unchanged from Maven Central. No internet connection is needed to build or test.

| File | Used for | Packed into `EducationalLudo.jar` | Source | SHA-1 | SHA-256 |
|---|---|---|---|---|---|
| `junit-platform-console-standalone-1.10.2.jar` | JUnit 5 tests only (`test.*`) | No | [Maven Central](https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.10.2/) | `552303cce67dc3485ded393d744c0f6b5cae355b` | |
| `h2-2.5.252.jar` | The question database (T3-01, NFR-18) | **Yes** (fat JAR, T3-07) | [Maven Central](https://repo1.maven.org/maven2/com/h2database/h2/2.5.252/) | `993ba74eafa574df15f4809f8082a12f67cad34b` | `90b11dc413da82070ef15fc943282c1408e6ffd34fa68998335fea8603b5ff20` |

The H2 SHA-1 equals the `.sha1` file published next to it on Maven Central (checked 11/12/2026) and the value in Mohamed's feasibility test on #138.

## How the fat JAR is built (`build.bat` / `build.sh`, T3-07)

1. The game is compiled with `--release 17` against `h2-2.5.252.jar`.
2. The H2 JAR is unpacked into `build/h2/`. Its own manifest is removed (H2 is not signed; signature files would be removed too).
   `META-INF/services/java.sql.Driver` stays, so `DriverManager` finds H2 without `Class.forName`.
3. `EducationalLudo.jar` is packed from `build/classes/` and `build/h2/` with our manifest:
   `Main-Class: Controller.Main` and `Multi-Release: true` (kept from H2's manifest).

`test/Architecture/FatJarTest` checks the result: the manifest, the contents, Java 17 class files for the game, and that a copy
of the JAR alone in a new folder opens an H2 database.

To change the H2 version, replace the file, update `H2=` in `build.bat`, `build.sh`, `test.bat` and `test.sh`, and update this table.

## Licenses

- H2 is dual-licensed under the Mozilla Public License 2.0 or the Eclipse Public License 1.0: <https://h2database.com/html/license.html>. It is used unchanged.
- JUnit 5 is under the Eclipse Public License 2.0. It is not distributed in the game JAR.
