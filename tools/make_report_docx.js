#!/usr/bin/env node
/*
 * Builds iteration2_report_Sharks.docx, deliverable 3 of Assignment 5 (task N2-04, #70).
 *
 * It continues iteration1_report_Sharks: the same eight numbered sections, the same title page and page
 * footer, with Iteration 2 as the new iteration. The text is the finished content of
 * Iteration2/docs/N2-04_SystemReport.md, cut down to what a grader needs: the required structure
 * 3(a)-3(e), the measured evidence and the genuine screenshots, without the pull-request history.
 *
 * The figures are the files in Iteration2/docs/evidence/, which are screenshots of the real application
 * taken on a real Windows display.
 *
 * Run from the repository root (Node.js 18 or later):
 *   npm install --prefix <folder> docx@9.5.1
 *   NODE_PATH=<folder>/node_modules node tools/make_report_docx.js [--final] [--date dd/mm/yyyy]
 *
 *   --final  the submitted version, without the draft banner on the title page.
 *            Only pass it once the release verification (N2-06, both computers, one ZIP checked
 *            by SHA-256) is complete. Section 7 then states the limitations that remain; it never
 *            reports an open item as closed.
 */
'use strict';

const fs = require('fs');
const path = require('path');
const {
    Document, Packer, Paragraph, TextRun, HeadingLevel, Table, TableRow, TableCell, WidthType,
    ShadingType, BorderStyle, AlignmentType, Footer, PageNumber, ImageRun, TableOfContents,
    convertInchesToTwip,
} = require('docx');

const argv = process.argv.slice(2);
const FINAL = argv.includes('--final');
const dateArg = argv.indexOf('--date');
const today = new Date();
const DATE = dateArg >= 0 ? argv[dateArg + 1]
    : `${String(today.getDate()).padStart(2, '0')}/${String(today.getMonth() + 1).padStart(2, '0')}/${today.getFullYear()}`;
const ROOT = path.resolve(__dirname, '..');
const EVIDENCE = path.join(ROOT, 'Iteration2', 'docs', 'evidence');
const OUT = path.join(ROOT, 'iteration2_report_Sharks.docx');

const BASELINE = '9ada921';
const RELEASE = '379e7c2';
const ZIP_SHA = 'da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb';
const SUITE = '717';

// ------------------------------------------------------------------ small builders
const FONT = 'Calibri';
const ACCENT = '1F3864';

function p(text, opts = {}) {
    const runs = Array.isArray(text) ? text : [text];
    return new Paragraph({
        alignment: opts.align,
        bidirectional: false,
        keepNext: opts.keepNext === true,
        spacing: { after: opts.after === undefined ? 120 : opts.after, line: 276 },
        indent: opts.indent,
        children: runs.map((r) => (typeof r === 'string'
            ? new TextRun({ text: r, font: FONT, size: opts.size || 22 })
            : new TextRun({ font: FONT, size: opts.size || 22, ...r }))),
    });
}

function h(text, level, opts = {}) {
    return new Paragraph({
        heading: level,
        bidirectional: false,
        pageBreakBefore: opts.pageBreakBefore === true,
        spacing: { before: level === HeadingLevel.HEADING_1 ? 320 : 240, after: 120 },
        children: [new TextRun({ text, font: FONT, bold: true, color: ACCENT,
            size: level === HeadingLevel.HEADING_1 ? 30 : 25 })],
    });
}

function bullet(text, level = 0) {
    const runs = Array.isArray(text) ? text : [text];
    return new Paragraph({
        bullet: { level },
        bidirectional: false,
        spacing: { after: 80, line: 276 },
        children: runs.map((r) => (typeof r === 'string'
            ? new TextRun({ text: r, font: FONT, size: 22 })
            : new TextRun({ font: FONT, size: 22, ...r }))),
    });
}

function mono(text) {
    return new Paragraph({
        bidirectional: false,
        spacing: { after: 120 },
        shading: { type: ShadingType.CLEAR, fill: 'F2F2F2' },
        children: text.split('\n').flatMap((line, i) => (i === 0
            ? [new TextRun({ text: line, font: 'Consolas', size: 18 })]
            : [new TextRun({ text: line, font: 'Consolas', size: 18, break: 1 })])),
    });
}

function cell(text, { bold = false, fill, width, keepNext = false } = {}) {
    const runs = Array.isArray(text) ? text : [text];
    return new TableCell({
        width: width ? { size: width, type: WidthType.PERCENTAGE } : undefined,
        shading: fill ? { type: ShadingType.CLEAR, fill } : undefined,
        margins: { top: 60, bottom: 60, left: 90, right: 90 },
        children: [new Paragraph({
            bidirectional: false,
            keepNext,
            spacing: { after: 0, line: 240 },
            children: runs.map((r) => (typeof r === 'string'
                ? new TextRun({ text: r, font: FONT, size: 19, bold })
                : new TextRun({ font: FONT, size: 19, bold, ...r }))),
        })],
    });
}

/** rows[0] is the header. widths is an optional array of percentages.
 *  opts.keepTogether stops every row breaking across a page, so a short table is
 *  carried whole to the next page instead of leaving a stub behind. */
function table(rows, widths, opts = {}) {
    const border = { style: BorderStyle.SINGLE, size: 2, color: 'BFBFBF' };
    return new Table({
        visuallyRightToLeft: false,
        width: { size: 100, type: WidthType.PERCENTAGE },
        borders: { top: border, bottom: border, left: border, right: border,
            insideHorizontal: border, insideVertical: border },
        rows: rows.map((r, i) => new TableRow({
            tableHeader: i === 0,
            cantSplit: opts.keepTogether === true,
            children: r.map((c, j) => cell(c, {
                bold: i === 0,
                fill: i === 0 ? 'DEE6F1' : undefined,
                width: widths ? widths[j] : undefined,
                // keepNext on every row but the last pulls the whole table onto one page
                keepNext: opts.keepTogether === true && i < rows.length - 1,
            })),
        })),
    });
}

let figureNo = 0;
/** A screenshot with its numbered caption. heightIn is optional; the aspect ratio is kept. */
function figure(file, caption, widthIn = 5.75) {
    const full = path.join(EVIDENCE, file);
    const buf = fs.readFileSync(full);
    const w = buf.readUInt32BE(16);
    const hgt = buf.readUInt32BE(20);
    figureNo += 1;
    const width = Math.round(widthIn * 96);
    return [
        new Paragraph({
            alignment: AlignmentType.CENTER,
            bidirectional: false,
            spacing: { before: 160, after: 60 },
            children: [new ImageRun({
                type: 'png',
                data: buf,
                transformation: { width, height: Math.round(width * (hgt / w)) },
                altText: { title: `Figure ${figureNo}`, description: caption, name: file },
            })],
        }),
        new Paragraph({
            alignment: AlignmentType.CENTER,
            bidirectional: false,
            spacing: { after: 220 },
            children: [new TextRun({ text: `Figure ${figureNo} \u2013 ${caption}`, font: FONT, size: 18, italics: true, color: '595959' })],
        }),
    ];
}

// ------------------------------------------------------------------ title page
const title = [
    new Paragraph({ bidirectional: false, spacing: { before: 1800, after: 0 }, alignment: AlignmentType.CENTER,
        children: [new TextRun({ text: 'Educational Ludo', font: FONT, bold: true, size: 56, color: ACCENT })] }),
    new Paragraph({ bidirectional: false, spacing: { before: 240, after: 600 }, alignment: AlignmentType.CENTER,
        children: [new TextRun({ text: 'System Report \u2013 Iteration 2', font: FONT, size: 40, color: ACCENT })] }),
    p('Team Sharks', { align: AlignmentType.CENTER, size: 28, after: 240 }),
    p('Shafeek Saif \u00b7 Rakan Ziyan \u00b7 Mohamed Zereny', { align: AlignmentType.CENTER, size: 24, after: 120 }),
    p('Product Owner: Mohamed Zereny \u00b7 Scrum Master: Shafeek Saif \u00b7 all three are developers',
        { align: AlignmentType.CENTER, size: 20, after: 600 }),
    p('Software Engineering and Software Quality Assurance in Information Systems',
        { align: AlignmentType.CENTER, size: 22, after: 120 }),
    p(`Assignment 5 \u00b7 Iteration 2 \u00b7 ${DATE}`, { align: AlignmentType.CENTER, size: 22, after: 120 }),
    p('https://github.com/shafeekseef81-svg/Sharks', { align: AlignmentType.CENTER, size: 20, after: 400 }),
];
if (!FINAL) {
    title.push(new Paragraph({
        alignment: AlignmentType.CENTER,
        bidirectional: false,
        spacing: { before: 400, after: 0 },
        shading: { type: ShadingType.CLEAR, fill: 'FFF2CC' },
        children: [
            new TextRun({ text: 'DRAFT', font: FONT, size: 24, bold: true, color: 'C00000' }),
            new TextRun({
                text: ` – ${DATE}, for the team's review. Not the submitted version: section 7 lists what is still to be verified.`,
                font: FONT, size: 20, italics: true,
            }),
        ],
    }));
}

// ------------------------------------------------------------------ contents
const contents = [
    new Paragraph({
        bidirectional: false,
        pageBreakBefore: true,
        spacing: { before: 0, after: 120 },
        children: [new TextRun({ text: 'Contents', font: FONT, bold: true, color: ACCENT, size: 30 })],
    }),
    new TableOfContents('Contents', { hyperlink: true, headingStyleRange: '1-2' }),
    p(''),
    p([{ text: 'Where the required structure is. ', bold: true },
       { text: 'The assignment asks for five things, 3(a) to 3(e). This report continues the numbering of the Iteration 1 report, so they are in sections 2 to 6:' }],
      { after: 120, keepNext: true }),
    table([
        ['Required', 'Section here'],
        ['3(a) How to run the system, with libraries and versions', '2. How to run the system'],
        ['3(b) Inputs', '3. Inputs'],
        ['3(c) Expected results in the different scenarios', '5. Expected results in the different scenarios'],
        ['3(d) What the player can do (the screens)', '4. What the player can do'],
        ['3(e) How we tested it, and the evidence', '6. How we tested the system'],
    ], [55, 45], { keepTogether: true }),
];

// ------------------------------------------------------------------ 1. About this iteration
const s1 = [
    h('1. About this iteration', HeadingLevel.HEADING_1, { pageBreakBefore: true }),
    p('Iteration 2 adds the two larger levels and every special rule that goes with them, on top of the playable Easy game delivered in Iteration 1 (SDP 5.2.2, user stories US-2.1 to US-2.4). The architecture is unchanged: a Java 17 Swing desktop program in the MVC packages Model, View and Controller.'),
    p([{ text: 'What is new in Iteration 2:', bold: true }], { after: 80 }),
    bullet('the Medium (17x17) and Hard (19x19) boards, with their outer rings, extra special squares and legends;'),
    bullet('the special dice \u2013 Boost on Medium and UltraBoost on Hard \u2013 and the movement formula Regular \u00d7 (special \u2212 1);'),
    bullet('Double Blocks: two pieces of one colour on one square, which an opponent can neither land on nor pass;'),
    bullet('question squares, which ask a question of the square\u2019s own level and move the piece forward or back by that level;'),
    bullet('surprise squares, with six outcomes, including moving an opponent\u2019s piece chosen by the active player;'),
    bullet('chained effects, where a question or surprise movement activates the square it lands on, with a guard against an endless chain.'),
    p([{ text: 'Four design patterns ', bold: true }, { text: 'were implemented in the Model this iteration \u2013 Strategy (the dice), State (the turn phases), Factory Method (the questions) and Command (the effects). They have their own deliverable, ' }, { text: 'iteration2_dp_Sharks', font: 'Consolas' }, { text: '.' }]),
    p([{ text: 'What comes in Iteration 3 (by the SDP plan):', bold: true }], { after: 80 }),
    bullet('the game history saved to the course CSV file, the Game History screen, administrator login and question management (FR-56 to FR-64).'),
    p([{ text: 'State of the code. ', bold: true },
       { text: `All Iteration 2 code is merged into the branch ` },
       { text: 'iteration-2', font: 'Consolas' },
       { text: `, at commit ` },
       { text: BASELINE, font: 'Consolas' },
       { text: `, in 49 reviewed pull requests (#74-#126, all merged through review). The whole automated suite is ` },
       { text: `${SUITE} tests, all passing`, bold: true },
       { text: ' (0 failed, 0 skipped, 0 aborted).' }]),
    p([{ text: 'The submitted release. ', bold: true },
       { text: 'iteration2_Sharks.zip was built once from commit ' },
       { text: RELEASE, font: 'Consolas' },
       { text: ', which differs from the commit above only in documentation, and checked on two computers: 214 files, 717/717 inside the unzipped copy, SHA-256 ' },
       { text: ZIP_SHA, font: 'Consolas', size: 16 },
       { text: ' (section 6.7).' }]),
];

// ------------------------------------------------------------------ 2. How to run  [3(a)]
const s2 = [
    h('2. How to run the system', HeadingLevel.HEADING_1),
    p([{ text: 'This section is the required part 3(a).', italics: true }], { after: 160 }),
    h('2.1 Requirements', HeadingLevel.HEADING_2),
    table([
        ['', 'Version', 'Verified'],
        ['Java (JDK or JRE) to run', '17 or later', 'yes \u2013 built and run on Temurin 17.0.17+10'],
        ['JDK to build', '17 or later; compiled with javac --release 17', 'yes \u2013 javac 17.0.17'],
        ['Operating system', 'Windows 10/11, macOS or Linux', 'Windows 11 Pro on both release computers: the submitted ZIP verified on 03/12 on computer 1 (en-US) and computer 2 (he-IL, 10.0.26300) – section 6.7'],
        ['Internet connection', 'not needed, to build or to run', 'yes \u2013 the build uses no network'],
    ], [26, 30, 44]),
    p(''),
    h('2.2 Libraries and versions', HeadingLevel.HEADING_2),
    table([
        ['Library', 'Version', 'Used for', 'In the game JAR?'],
        ['Java Standard Library, Swing (javax.swing) and AWT 2D', 'part of the JDK (17)', 'the whole user interface and all drawing', 'n/a \u2013 part of Java'],
        ['junit-platform-console-standalone', '1.10.2, SHA-1 552303cce67dc3485ded393d744c0f6b5cae355b, from Maven Central, in Iteration2/lib/', 'running the JUnit 5 tests only', 'no'],
    ], [22, 34, 26, 18]),
    p(''),
    p([{ text: 'There is no other third-party library.', bold: true },
       { text: ' No build tool (no Maven or Gradle), no external service and no database. The game is plain Java and Swing, built by a shell script and a batch file.' }]),
    h('2.3 Running and building', HeadingLevel.HEADING_2),
    p([{ text: 'The submitted folder is ' }, { text: 'iteration2_Sharks', font: 'Consolas' }, { text: '. From inside it:' }]),
    table([
        ['Action', 'Windows', 'macOS / Linux / Git Bash'],
        ['Start the game', 'double-click run.bat', './run.sh'],
        ['Build EducationalLudo.jar', 'build.bat', './build.sh'],
        ['Build and run every test', 'test.bat', './test.sh'],
    ], [34, 33, 33]),
    p(''),
    bullet([{ text: 'Start the game by double-clicking run.bat. ', bold: true },
            { text: 'The assignment requires a run file that works on a double-click.' }]),
    bullet([{ text: 'Unzip into a folder whose path has no Hebrew letters. ', bold: true },
            { text: 'This is the one instruction that works on every machine we tested. On Windows the Java launcher converts the path through the system ANSI code page: on a machine whose code page has no Hebrew letters (en-US, code page 1252) a Hebrew-letter path makes java -jar fail with ' },
            { text: 'Unable to access jarfile', italics: true },
            { text: ', and the run.bat double-click was unreliable from such a folder too. On a machine whose code page does have them (he-IL, code page 1255) both work. The program is not involved. See section 6.7.1.' }]),
    bullet([{ text: 'A double-click on EducationalLudo.jar also works', bold: true },
            { text: ' and is checked separately in the release procedure, from a folder whose path has no Hebrew letters. From a Hebrew-letter path it works only on a machine with a Hebrew ANSI code page.' }]),
    bullet([{ text: 'EducationalLudo.jar and build/ are not stored in Git', bold: true },
            { text: '; build.bat recreates them. Verified from a clean tree: Main-Class: Controller.Main, all class files Java 17.' }]),
    p([{ text: 'Running the tests prints a JUnit summary. On the submitted code it reads:' }]),
    mono(`[       ${SUITE} tests found           ]\n[         0 tests skipped         ]\n[         0 tests aborted         ]\n[       ${SUITE} tests successful      ]\n[         0 tests failed          ]`),
];

// ------------------------------------------------------------------ 3. Inputs  [3(b)]
const s3 = [
    h('3. Inputs', HeadingLevel.HEADING_1),
    p([{ text: 'This section is the required part 3(b).', italics: true }], { after: 160 }),
    p('All input is by mouse and keyboard through the Swing interface. There is no file, command-line or network input. The settings are entered on the New Game screen; the game itself is played with mouse clicks, and the dialogs can also be used from the keyboard.'),
    table([
        ['Screen', 'Input', 'Values accepted', 'Verified by'],
        ['Main menu', 'click', 'New game, exit (history and administration are Iteration 3)', 'MainMenuViewTest, ScreenNavigationTest'],
        ['Game setup', 'level', 'Easy, Medium, Hard \u2013 all three selectable since T2-01 (FR-05)', 'GameSetupViewTest, acceptance tests'],
        ['Game setup', 'number of players', '2, 3 or 4', 'SetupAcceptanceTest, SettingsValidationTest'],
        ['Game setup', 'player names and colours', 'non-blank, 1\u201312 characters, unique; each colour once', 'SetupInputIndependentTest'],
        ['Game board', 'roll', 'a click on the dice', 'GameControllerTest'],
        ['Game board', 'choose a piece', 'a click on one of the highlighted pieces', 'LegalMoveHighlightTest, GameControllerTest'],
        ['Game board', 'leave the game', 'a click, then a confirmation', 'ScreenNavigationTest'],
        ['Question dialog', 'one of four answers, or No Answer', '0\u20133, or an explicit no-answer which counts as wrong (decision D3)', 'QuestionDialogTest (23 tests)'],
        ['Surprise dialog', 'which opponent piece to move', 'one of the offered pieces, chosen by the active player and never auto-selected (FR-40)', 'SurpriseDialogTest (16 tests)'],
    ], [15, 18, 39, 28]),
    p(''),
    p('While any setup field is invalid the game does not start, and a line at the bottom says how many fields must be fixed. The settings cannot be changed once the game has started.'),
];

// ------------------------------------------------------------------ 4. What the player can do  [3(d)]
const s4 = [
    h('4. What the player can do', HeadingLevel.HEADING_1),
    p([{ text: 'This section is the required part 3(d). ', italics: true },
       { text: 'The screenshots are of the real application running on Windows 11 at 1600\u00d7950, started from the release ZIP. They are also in the repository, under ' },
       { text: 'Iteration2/docs/evidence/', font: 'Consolas' },
       { text: '.' }], { after: 160 }),
    table([
        ['The player can', 'State'],
        ['Start a new game and choose Easy, Medium or Hard', 'works (FR-05)'],
        ['Choose 2, 3 or 4 players and name them', 'works'],
        ['Roll the dice, and see both dice on Medium and Hard', 'works (FR-16)'],
        ['See which pieces may legally move, highlighted after a roll', 'works (FR-24)'],
        ['Choose a piece and watch it move square by square', 'works (FR-20, NFR-04)'],
        ['Bring a piece out of its castle with a Regular 6, and roll again', 'works (FR-19, FR-21)'],
        ['Capture an opponent\u2019s piece on an unprotected square', 'works (FR-26)'],
        ['Be stopped by, and form, a Double Block', 'works (FR-28 to FR-30)'],
        ['Bring pieces up the home path and finish them exactly', 'works (FR-18, FR-31)'],
        ['Answer a question on a question square, or decline with No Answer', 'works (FR-34 to FR-38, decision D3)'],
        ['Receive a surprise, and choose which opponent piece to move', 'works (FR-39 to FR-42, decision D2)'],
        ['See one effect set off another, as a chain', 'works (FR-41, FR-42)'],
        ['See the game clock, and the ranking and duration at the end', 'works (FR-43 to FR-47)'],
        ['See the history, or manage questions as an administrator', 'not in Iteration 2 \u2013 Iteration 3 (FR-56 to FR-64)'],
    ], [62, 38]),
    p(''),
    h('4.1 The main menu and the boards', HeadingLevel.HEADING_2),
    ...figure('01_launch_main_menu.png', 'The main menu, with the game started from the release ZIP'),
    p('The two new boards are the visible heart of this iteration. The left panel names the level and prints the track arithmetic and the count of every kind of special square; those counts are the ones in section 5, read from the running game rather than from the code.'),
    ...figure('02_medium_board.png', 'The Medium board: 17\u00d717, one outer ring, 52 + 64 = 116 track squares, 6 question and 2 surprise squares'),
    ...figure('03_hard_board.png', 'The Hard board: 19\u00d719, two outer rings, 52 + 64 + 72 = 188 track squares, 9 question and 3 surprise squares. The dice panel shows Regular \u00d7 (UltraBoost \u2212 1)'),
    h('4.2 Question squares', HeadingLevel.HEADING_2),
    p([{ text: 'A piece that stops on a question square shows all players a question ' },
       { text: 'of that square\u2019s level, not the board\u2019s', bold: true },
       { text: ' (FR-34), with four answers. A correct answer moves the piece forward 1, 2 or 3 steps by the level of the question and a wrong answer moves it back the same number; the card then says whether it was right and names the correct answer (FR-35, FR-36). No question repeats until its level\u2019s deck is used up (FR-37).' }]),
    ...figure('04_question_card_level.png', 'FR-34 on screen: an Easy question, with the Easy badge and \u201c1 steps at stake\u201d, on a Medium board. The level follows the square, not the board'),
    ...figure('05_answer_feedback.png', 'FR-35 and FR-36: the card names the correct answer and says how far the piece moves'),
    h('4.3 The No Answer button', HeadingLevel.HEADING_2),
    p([{ text: 'Product Owner decision D3 gives the player an explicit way to answer nothing, which counts as a wrong answer (FR-35). ' },
       { text: 'Testing the real application found that this button was invisible', bold: true },
       { text: ' \u2013 it was laid out and it worked, but it was painted white on the white card, so a player using the mouse could not reach it at all. It is fixed, and the fix is covered by tests that read the painted pixels; section 6.6 has the detail.' }]),
    ...figure('06_noanswer_visible_after_fix.png', 'The question card with the No Answer button visible'),
    ...figure('07_noanswer_focus_ring.png', 'The same button holding keyboard focus, with its focus ring'),
    h('4.4 Surprise squares', HeadingLevel.HEADING_2),
    p([{ text: 'Landing on a surprise square triggers exactly one of six outcomes (FR-39). Two of them act on the turn rather than on a piece; for “move an opponent” the active player chooses which piece moves, and nothing is auto-selected (FR-40).' }]),
    ...figure('10_surprise_card_skip_turn.png', 'A surprise square on the Hard board. One card shows three rules at once: exactly one outcome is drawn and named (FR-39); the badge says whose turn it falls on, and it is the active player’s (decision D2); and the text states that an extra roll from a 6 is cancelled, which is the rule ratified as decision D5'),
    ...figure('14_surprise_push_opponent.png', '“Push an opponent back” (FR-40): the card states that the active player chooses which opponent piece moves, and shows the half-rounded-up arithmetic – a regular die of 4 moves the chosen piece back 2 squares'),
    h('4.5 The end of the game', HeadingLevel.HEADING_2),
    p([{ text: 'A player who brings all four pieces to the finish leaves the turn order. The game ends when only one player is left; the results screen shows the ranking in finishing order with each player’s colour, the difficulty and the duration (FR-43 to FR-47).' }]),
    ...figure('12_results_screen_hard.png', 'The results screen of a complete Hard game played through the real interface'),
    h('4.6 Choosing which opponent piece to push back, and a chain', HeadingLevel.HEADING_2),
    p([{ text: 'When a surprise moves an opponent, the active player chooses which piece – nothing is auto-selected (FR-40). The card below offered five opponent pieces belonging to three different opponents, and the “Push it back” button stayed disabled until a choice was made. Measured on the running application, the button’s colour was RGB 148,157,183 (grey) before any choice and RGB 251,143,68 (orange) after one.' }]),
    ...figure('18_fr40_choice_offered.png', 'FR-40: five opponent pieces offered, and “Push it back” greyed out because nothing is selected yet'),
    p([{ text: 'Pushing the chosen piece back one square landed it on another surprise square, which opened a second card at once – a chained effect (FR-41, FR-42). The second card also shows decision D2 at work: the square was reached by Mohamed’s piece, but the skipped turn falls on Shafeek, the active player, and the card says so.' }]),
    ...figure('20_chain_and_D2_crossplayer.png', 'A chain, and decision D2: “This square was reached by Mohamed’s piece during Shafeek’s turn”'),
];

// ------------------------------------------------------------------ 5. Expected results  [3(c)]
const s5 = [
    h('5. Expected results in the different scenarios', HeadingLevel.HEADING_1),
    p([{ text: 'This section is the required part 3(c).', italics: true }], { after: 160 }),
    h('5.1 The three levels', HeadingLevel.HEADING_2),
    p([{ text: 'Read from ' }, { text: 'Model.LevelConfig', font: 'Consolas' },
       { text: ', and confirmed on screen in figures 2 and 3:' }]),
    table([
        ['', 'Easy', 'Medium', 'Hard'],
        ['Grid', '15×15', '17×17', '19×19'],
        ['Outer rings', '0', '1', '2'],
        ['Track squares', '52', '52 + 64 = 116', '52 + 64 + 72 = 188'],
        ['Home path', '6', '6', '6'],
        ['Start squares', '4', '4', '4'],
        ['Protection squares', '4', '8', '12'],
        ['Arrows', '4', '8', '12'],
        ['Question squares', '0', '6 (2 of each level)', '9 (3 of each level)'],
        ['Surprise squares', '0', '2', '3'],
        ['Dice rolled', 'Regular (1–6)', 'Regular + Boost (1–3)', 'Regular + UltraBoost (1–6)'],
        ['Movement', 'the Regular value', 'Regular × (Boost − 1)', 'Regular × (UltraBoost − 1)'],
        ['Steps a question moves', '1', '2', '3'],
    ], [25, 20, 27, 28]),
    p(''),
    h('5.2 Scenario by scenario', HeadingLevel.HEADING_2),
    table([
        ['#', 'Scenario', 'Expected result'],
        ['1', 'A complete Easy game', 'Unchanged from Iteration 1 and still passing.'],
        ['2\u20133', 'A complete Medium or Hard game', 'The chosen board appears with exactly the counts in 5.1, the special squares placed at random, and a legend. Each roll shows both dice and the movement is Regular \u00d7 (special \u2212 1).'],
        ['4', 'A special die showing 1', 'The movement is 0 and nothing moves. On Medium this happens on about a third of rolls and on Hard about a sixth. This is what the SRS formula gives; it is written here because a player will notice it.'],
        ['5', 'The longest movement', 'From the level\u2019s own dice: 12 on Medium and 30 on Hard. On Medium that is not the overall bound \u2013 the extra-roll surprise rolls Regular + UltraBoost on every level (SRS Table 2), so a Medium move can also reach 30. The longest Medium surprise roll actually measured is 24.'],
        ['6', 'A Regular 6', 'Brings a piece out of its castle onto its start square and grants an extra roll; three in a row cancel the third (FR-19, FR-21, FR-22).'],
        ['7', 'Landing on a single opponent piece on an unprotected square', 'The opponent piece is captured and returns to its castle. Start, protection and surprise squares are protected; question squares are not (FR-26, FR-27).'],
        ['8', 'Double Blocks', 'Two or more pieces of one colour on one track square form a block. An opponent cannot land on it or pass it; if that is the only possible move, the piece stops on the square before. The block ends as soon as one piece moves away (FR-28 to FR-30).'],
        ['9', 'A question square', 'A question of the square\u2019s level with four answers; right moves forward and wrong moves back by 1, 2 or 3 steps; the card names the correct answer. No repeat until the level\u2019s deck is used up (FR-34 to FR-37). A capture on the square happens before the question (FR-38).'],
        ['10', 'A surprise square', 'Exactly one of six outcomes (FR-39). For \u201cmove an opponent\u201d the active player chooses which piece, and nothing is auto-selected (FR-40).'],
        ['11', 'A chained effect', 'A question or surprise movement activates any special square it lands on, obeying the ordinary movement and blocking rules, with a guard against an endless chain (FR-41, FR-42). A backward movement stops at the piece\u2019s own start square (FR-32).'],
        ['12', 'An illegal action in a turn', 'Moving before rolling, rolling twice without moving, or rolling while a special square is still waiting, are all refused (NFR-09).'],
        ['13', 'The end of the game', 'The game ends when all but one player have all four pieces home; the results screen shows the ranking in finishing order and the duration (FR-43 to FR-47).'],
    ], [5, 24, 71]),
    p(''),
    h('5.3 Product Owner decisions', HeadingLevel.HEADING_2),
    p([{ text: 'Where the SRS left a rule open, the Product Owner decided it and the decision was written down with its evidence, in ' },
       { text: 'Iteration2/docs/T2-15_PO_Decisions.md', font: 'Consolas' }, { text: '.' }]),
    table([
        ['#', 'Question', 'State'],
        ['D1', 'An opponent Double Block standing on a player\u2019s start square keeps that player\u2019s pieces in the castle, even on a Regular 6.', 'OPEN. This is what FR-19 specifies \u2013 it states the exception itself, \u201cunless an opponent Double Block occupies that square\u201d. What is open is narrower: whether two pieces on a start square form a Double Block there at all. The course answers Q7/Q35 are cited by the SRS but not reproduced in it, so this needs the staff, not the Product Owner. The implemented rule follows FR-19 meanwhile.'],
        ['D2', 'When an effect chain started by an opponent\u2019s piece gives a skip-turn or an extra roll, who gets it?', 'DECIDED: the active player, never the owner of the piece that landed on the square.'],
        ['D3', 'May a player decline to answer a question?', 'DECIDED: yes, by an explicit No Answer button, and it counts as a wrong answer.'],
        ['D4', 'Where does a backward movement stop?', 'RATIFIED 28/11/2026: at the moving piece’s own starting square, never crossing it (FR-32). No gameplay change was needed – this is the behaviour already implemented, merged and independently tested.'],
        ['D5', 'How do a surprise extra roll and a pending roll from a 6 interact?', 'RATIFIED 28/11/2026: the surprise extra roll is taken first; a later skip-turn also cancels the pending roll from the 6, and the player misses exactly one turn (Q27, Q56). No gameplay change was needed – and the running game states this rule on the surprise card itself.'],
    ], [6, 30, 64]),
];

// ------------------------------------------------------------------ 6. Testing  [3(e)]
const s6 = [
    h('6. How we tested the system', HeadingLevel.HEADING_1),
    p([{ text: 'This section is the required part 3(e).', italics: true }], { after: 160 }),
    h('6.1 Automated tests', HeadingLevel.HEADING_2),
    p([{ text: `The project has ` }, { text: `${SUITE} automated JUnit 5 tests`, bold: true },
       { text: `; on the submitted code all of them pass (${SUITE} found, ${SUITE} successful, 0 failed, 0 skipped, 0 aborted), run with test.bat or test.sh on Temurin 17.0.17+10. Iteration 1 finished with 380.` }]),
    table([
        ['Package', 'Tests', 'What they check'],
        ['Model', '542', 'The three levels and their dice, the movement formula, routes and board geometry, capture and protection, Double Blocks, the home path and exact finish, questions, surprises and chained effects, the turn phases, ranking and the game clock, and complete games played end to end.'],
        ['View', '154', 'The menu and setup screens, the three boards and their legends, legal-move highlighting, the square-by-square animation and its timing, and the question and surprise cards \u2013 including what is actually painted, and the wrapped-label rendering fixed in #115.'],
        ['Controller', '17', 'Navigation between screens, and the GameController with the real screens and model.'],
        ['Architecture', '4', 'The MVC dependency rules: the Model has no Swing, View or Controller imports.'],
    ], [14, 10, 76]),
    p(''),
    p([{ text: '615 of the 717 test names', bold: true },
       { text: ' name the requirement, decision or course answer they verify (matching FR-nn, NFR-nn, Qnn, Dn, US-n or Table 2), so the test output is itself a large part of the traceability evidence. The other 102 are the ones with no single requirement to name: argument validation, helper classes and checks on the structure of a design pattern. Counted on the merged baseline, where each of the 717 tests carries exactly one display name.' }]),
    h('6.2 Our testing method', HeadingLevel.HEADING_2),
    bullet([{ text: 'Unit tests by the author ', bold: true }, { text: 'for every class (Definition of Done, SDP 5.3.4).' }]),
    bullet([{ text: 'Independent tests: ', bold: true },
            { text: 'every game rule is tested again by a member who did not write it. Expected values are written out by hand from the SRS \u2013 cells from the board\u2019s paths, step counts, the Table 2 shares \u2013 and never read from the code under test.' }]),
    bullet([{ text: 'Acceptance tests ', bold: true },
            { text: 'play complete games through the GameModel facade with the real dice, the real random boards and all the real rule classes \u2013 no stubs \u2013 with fixed seeds, so any failure reproduces exactly.' }]),
    bullet([{ text: 'View tests ', bold: true },
            { text: 'lay a component out and paint it into an image, so the drawing and the animation are tested without a visible window.' }]),
    bullet([{ text: 'Fault seeding (mutation checking): ', bold: true },
            { text: 'each rule was broken on purpose in a copy of the code, one at a time, to prove the tests catch it.' }]),
    bullet([{ text: 'Code review on GitHub: ', bold: true },
            { text: 'every change went through a pull request and was reviewed before merging; the rule classes had a deep review by both other members.' }]),
    bullet([{ text: 'Testing the real application: ', bold: true },
            { text: 'the game was driven on a real Windows display with real mouse clicks and key presses, which is how the No Answer defect was found (section 6.6).' }]),
    h('6.3 Requirements traceability', HeadingLevel.HEADING_2),
    p([{ text: 'Checked with the team\u2019s own tool, ' }, { text: 'Iteration2/tools/rtm_coverage.py', font: 'Consolas' },
       { text: ', against the SRS text, for the Iteration 2 range FR-15 to FR-47:' }]),
    mono('pdftotext -layout Assignment3_Prototype/Sharks_SRS.pdf srs.txt\ncd Iteration2 && python tools/rtm_coverage.py ../srs.txt test 15 47\n...\nGAPS: none'),
    p([{ text: 'Every requirement in the range is named by at least one test.', bold: true },
       { text: ' The thinnest are FR-47, the end-of-game summary screen, with 2 tests, and FR-38, a capture on a question square, with 3; both are also on the manual checklist.' }]),
    p([{ text: 'Re-run on the submitted code (#124, 02/12): FR-15 to FR-47, GAPS: none. ', bold: true },
       { text: 'The counts are an upper bound by construction – a whole-game test whose name covers a range counts once for each requirement in it – and the tool and its limits are stated in Iteration2/docs/T2-14_RTM_Coverage.md, which also carries the snapshots of 19/11, 23/11, 25/11 and 01/12 so the growth can be followed. The only change since 01/12 is FR-34, 13 tests to 14, from the answer-button check added by #123.' }]),
    h('6.4 Independent tests and mutation checking', HeadingLevel.HEADING_2),
    p('SDP 5.3.4 asks that rules be tested by someone other than their author. Three test classes exist only for that:'),
    table([
        ['Rules', 'Test class', 'Tests', 'Code author', 'Tests written by'],
        ['Dice distribution, movement formula, routes (FR-16, FR-17, FR-25, NFR-13)', 'DiceRouteIndependentTest', '15', 'Shafeek Saif', 'Rakan Ziyan'],
        ['Double Blocks (FR-19, FR-28 to FR-30)', 'DoubleBlockIndependentTest', '19', 'Rakan Ziyan', 'Shafeek Saif'],
        ['Questions, surprises, chains (FR-32, FR-34 to FR-42, Table 2)', 'EffectChainIndependentTest', '25', 'Mohamed Zereny, Shafeek Saif', 'Rakan Ziyan'],
    ], [32, 22, 8, 19, 19]),
    p(''),
    p([{ text: 'A test that passes on its first run proves little', bold: true },
       { text: ', so each rule was broken on purpose in a copy of the code and the suite run against the broken copy. All eight seeded faults in the special-square rules were caught, among them: a backward movement not stopped at the start square; effects ignoring Double Blocks; only the first square of a chain being activated; and a turn surprise falling on the owner of the piece instead of the active player (decision D2), which exactly one test in the suite catches. ' },
       { text: 'One test was rewritten because of this check', bold: true },
       { text: ' \u2013 the first version did not catch its broken copy, because another guard hid the fault. Switching Double Blocks off makes 16 of the 19 independent block tests fail.' }]),
    h('6.5 Timing (NFR-02 and NFR-04)', HeadingLevel.HEADING_2),
    p([{ text: 'NFR-02, the board appearing: ', bold: true },
       { text: 'worst 78 ms over 21 random Hard boards, against a 2000 ms limit. ' },
       { text: 'From a double-click on the submitted JAR to the first game window: ', bold: true },
       { text: 'under 1 second on computer 1, by stopwatch (Rakan Ziyan); 0.42\u20130.48 s to the first painted window on computer 2 over six double-clicks, timed by script from the moment the double-click was sent (Mohamed Zereny\u2019s machine). The operating system\u2019s file cache was not flushed, so these are first launches of a session, not launches after a reboot. Mohamed Zereny also repeated both double-click launches by hand on the submitted ZIP: the game opened almost immediately, but no stopwatch time was recorded.' }]),
    p([{ text: 'NFR-04, the longest movement, is the one requirement where a test found a real problem.', bold: true },
       { text: ' The 30-square Hard move passed when timed on its own, but with nine test suites running in parallel on another member\u2019s computer the same move took 2140 ms \u2013 over the limit. The finding was not that the game is slow, but that the Iteration 1 animation budget of 1600 ms left too little headroom, because the measured time is the budget plus the Swing timer\u2019s latency and the final repaints. The budget was lowered to 1200 ms.' }]),
    table([
        ['Measurement', 'Result', 'Limit'],
        ['30 squares, off-screen, budget 1600 ms (before)', '1649 ms, and 1992\u20132043 ms on a cold JVM on a slower computer \u2013 2 of 3 runs failed', '2000 ms'],
        ['30 squares, off-screen, budget 1200 ms (after)', '1278 ms', '2000 ms'],
        ['30 squares, in a real visible window, running the real board component', '1296\u20131313 ms over 5 runs, mean about 1305 ms, measured after the final frame is painted', '2000 ms'],
        ['Inside a complete running game, measured from outside the process (earlier run)', '16 measurements, all under 2000 ms; the longest 1578 ms for a 10-step move, which is already at the 1200 ms cap', '2000 ms'],
        ['Inside a complete running game, the longest move measured on screen: 24 steps', 'RAW 2018 ms as measured. The span includes about 220 ms of the measuring script’s own click pacing, which starts the clock before the mouse-up that starts the move; subtracting it gives about 1.80 s. The raw figure is given first because it is what was measured, and the correction is stated rather than silently applied', '2000 ms'],
        ['The same run, all 39 valid in-game measurements', 'median 1439 ms raw, about 1.22 s adjusted; 15 further measurements hit the harness poll cap and are discarded rather than counted', '2000 ms'],
    ], [34, 50, 16]),
    p(''),
    ...figure('09_nfr04_harness.png', 'The timing harness: the real board component in a real window, mid-move', 3.6),
    p([{ text: 'The final timing check, on the submitted code (#124, 02/12). ', bold: true },
       { text: 'TimingTest was run once more on the merged branch itself after the last production merge (#123, 898c81f), both inside the full suite (a warm JVM) and on its own (a cold JVM, where the 30-square test runs first and also pays for loading the board and animation classes):' }]),
    table([
        ['Requirement', 'What is measured', 'Full suite', 'Alone, cold JVM', 'Limit'],
        ['NFR-02', 'Hard, 4 players, 21 random boards: game started, screen laid out and painted', 'worst 47 ms', 'worst 50-61 ms over 5 runs', '2000 ms'],
        ['NFR-02', 'The same for Easy and Medium, 10 boards each', 'Easy worst 166 ms (the first boards pay the class loading); Medium worst 58 ms', 'first Easy board 338-359 ms', '2000 ms'],
        ['NFR-04', 'The longest move: Regular 6 × (UltraBoost 6 − 1) = 30 squares, animated square by square', '1262 ms', '1606-1640 ms over 5 runs', '2000 ms'],
        ['NFR-04', 'The surprise jumps to the castle and to the finish', '957 / 835 ms', '943-955 / 829-834 ms', '2000 ms'],
    ], [10, 40, 18, 22, 10]),
    p(''),
    p([{ text: 'Every timing passes on the merged branch itself, and the 30-square case is measured directly. ', bold: true },
       { text: 'The cold 30-square move keeps 360-394 ms of margin. That margin is what #97 bought: with the old 1600 ms animation cap the cold runs of 23/11 failed 2 times out of 3 (1992, 2008, 2043 ms). Note what this row is and is not: it is the 30-square move measured by an automated timing test, which is why NFR-04 is satisfied. It is still not the same thing as a 30-square move arising in natural play and timed on screen with a stopwatch, which stays open in section 7.' }]),
    p([{ text: 'The NFR-02 rise seen on 01/12 was the machine, and the final run confirms it. ', bold: true },
       { text: 'On 01/12 the worst Hard board took 113 ms in the suite against 67 ms on 25/11, and running the two code versions alternately on the same machine in the same hour gave the same times. On 02/12, with more code than on either day, the same test takes 47 ms in the suite and 50-61 ms alone. Even the slowest start of all the checks is under 9% of the 2 s limit.' }]),
    p([{ text: 'Why the 24-step row matters more than its number. ', bold: true },
       { text: 'The animation budget is max(260, min(1200, steps × 120)), which saturates at ten steps, so a 24-step move and a 30-step move are given exactly the same 1200 ms budget. The in-game evidence previously reached only 10 steps; it now reaches 24, at the same cap as the longest move in the game. That is strong evidence, but it is not the same thing as a measured 30-step in-game pass, and this report does not treat it as one.' }]),
    p([{ text: 'What is still open on NFR-04: ', bold: true },
       { text: 'a 30-square move arising inside a full game, timed on screen, with a human stopwatch beside it. Every figure above either comes from a harness rather than a played game, or from a move shorter than 30 squares. The adjusted 1.80 s is an estimate with a stated correction, not a conclusive proof of a 30-step in-game pass.' }]),
    h('6.6 Testing the real application on screen', HeadingLevel.HEADING_2),
    p('The game was driven on a real Windows display with real mouse clicks and key presses, and every screenshot was captured from the game window only. This is where the automated tests and the running program were checked against each other.'),
    p([{ text: 'Confirmed on screen: ', bold: true },
       { text: 'both new boards with the counts of section 5.1; the dice panels and the movement formula; legal-move highlighting; the turn order and the game clock; a roll of 1 correctly passing the turn with all pieces in the castle; name validation; the leave-game confirmation; a question carrying the square\u2019s level on both boards (FR-34); and a right answer, a wrong answer and a No Answer each moving the piece the specified number of squares and naming the correct answer (FR-35, FR-36).' }]),
    p([{ text: 'One defect was found, and no automated test could have found it.', bold: true },
       { text: ' On the question card the No Answer button was ' },
       { text: 'completely invisible', bold: true },
       { text: ': the region below the answers was a single uniform white across 80,400 sampled pixels. The button was laid out, it held keyboard focus and the keyboard could press it, but nothing was painted \u2013 so a player using the mouse could not reach decision D3\u2019s \u201canswer nothing\u201d route at all. The cause was a button style built for dark backgrounds being used on the white card: no fill, a white border, a white label and a white focus ring.' }]),
    p([{ text: 'Why 23 existing tests missed it: ', bold: true },
       { text: 'they all assert behaviour \u2013 the label text, visibility, a simulated click, the key binding, the result submitted \u2013 and every one of those passed while the button was invisible, because none of them looks at a painted pixel. The fix is one word, the button style; the regression test renders the real card and measures the pixels. Against the old code 3 of its 5 tests fail; with only the focus ring disabled, the 2 focus tests fail and the label test correctly still passes.' }]),
    p([{ text: 'The lesson is written into the Iteration 3 actions: ', italics: true },
       { text: 'a pull request that changes a screen or a dialog is opened in the running game before it is approved, and has at least one test that looks at the painted result.', italics: true }]),
    p([{ text: 'A complete Hard game was also played through the interface (figure 10), ending on the real results screen. Four surprise cards were drawn and read, covering “Skip your next turn” (twice), “Extra roll!” and “Push an opponent back”, each printing its probability. Between them they confirm, in the running game, that exactly one outcome is drawn (FR-39), that a turn outcome falls on the active player (decision D2), that a skip cancels a pending roll from a 6 (decision D5), and that the extra roll uses the Regular and UltraBoost dice without counting for the rule of 6 (SRS Table 2).' }]),
    p([{ text: 'FR-40 and chained effects have since been exercised on screen and are no longer open. ', bold: true },
       { text: 'Section 4.6 shows the player’s choice between candidate opponent pieces actually being offered and made (figure 11), and the chained effect that followed it (figure 12), which also shows the cross-player half of decision D2. An earlier run could not exercise the choice, because when “Push an opponent back” was drawn no opponent piece was on the shared track and the card correctly did nothing; that is no longer the state of the evidence.' }]),
    p([{ text: 'Two honest limits remain. ', bold: true },
       { text: 'The moves were chosen by a script, so these runs are automation-driven gameplay and not a human play-test. And one of the six surprise outcomes – “Back to the castle”, a 10% draw – has been drawn in the automated model runs but has never been read on a screen. The other five have; see 6.6.1.' }]),
    h('6.6.1 A complete Medium game, and a fifth surprise outcome (29/11)', HeadingLevel.HEADING_2),
    p([{ text: 'A complete two-player Medium game was played to the results screen on 29/11, started from the release-verification ZIP itself. This closes the item that had been open since 28/11: until then no complete Medium game had been played on screen at all.' }]),
    table([
        ['What the results screen showed', ''],
        ['Heading', 'Game Completed!'],
        ['Difficulty', 'Medium'],
        ['Players', '2'],
        ['Duration shown (FR-46)', '00:49:23'],
        ['Ranking (FR-44, FR-45, FR-47)', '1st Mohamed - Red; 2nd Rakan - Yellow'],
    ], [38, 62]),
    p(''),
    ...figure('25_results_screen_medium.png', 'A complete Medium game on the real results screen, started from the release-verification ZIP'),
    p([{ text: 'Two players, not four, and the reason is measured. ', bold: true },
       { text: 'Over 40 seeded games through the model, a two-player Medium game takes 224 to 409 rolls (median 320) against 673 to 1284 for four players. That is why the four-player attempt of 28/11 ran out of its bound at turn 420. The level was never the problem; the player count was.' }]),
    p([{ text: 'The 00:49:23 is a session time, not playing time. ', bold: true },
       { text: 'It includes several minutes during which the game sat untouched on an open card while the driving script was broken (below). It is reported exactly as the screen shows it, and should not be read as "a Medium game takes 49 minutes".' }]),
    ...figure('22_surprise_jump_to_finish_medium.png', 'A fifth surprise outcome read on screen for the first time: "Jump to the finish!", 10% chance, naming the active player'),
    p([{ text: 'Five of the six surprise outcomes have now been read on screen. ', bold: true },
       { text: 'This run added "Jump to the finish!" and saw "Push an opponent back", "Extra roll!" and "Skip your next turn" again - the last two on a Medium board, where "Extra roll!" names the Regular and UltraBoost dice even though Medium’s own special die is Boost, which is the Q27 and Table 2 rule. The one outcome still never seen on a screen is "Back to the castle" (10%); all six are drawn in the automated model runs.' }]),
    ...figure('24_fr40_choice_medium.png', 'FR-40 again, on the Medium board: the opponent piece offered, and "Push it back" greyed out until it is chosen'),
    ...figure('23_medium_question_noanswer_visible.png', 'The No Answer button visible on a Medium question card during the 29/11 run - the #111 fix holding in the running game. This card was taken BEFORE #119 and also shows the question-text cut of 6.6.4 (“…How many equival”). The same question on the submitted code is figure 19'),
    h('6.6.2 Two defects in the test harness, recorded rather than hidden', HeadingLevel.HEADING_2),
    p([{ text: 'The first attempt at that Medium game did not finish it, and the fault was in the driving script, not in the game. ', bold: true },
       { text: 'At game clock 00:44:12, with both players on 3 of 4 pieces home, the script stopped being able to dismiss question cards and spent the rest of its turn budget pressing Escape at a card that was waiting for a click. The cause: the script locates the card panel inside a fixed search window, and a question card showing the four answers, the No Answer button and the answer feedback at once is taller than that window, so the card merged with the dimmed board behind it and no buttons were found inside. The game was drawing a perfectly good, enabled Continue button throughout. The fix finds the primary action by its accent colour - every enabled primary button on these cards is the same orange, a disabled one is grey - instead of by geometry, which depends on the card’s height. The same live game was then resumed from where it jammed and ran to the results screen.' }]),
    p([{ text: 'A second defect in the same run: the script could not tell that the game had ended. ', bold: true },
       { text: 'Its results-screen test asked whether the board area was dark and no modal was dimming it - but that modal test only measures how dark the same area is, and the results screen’s dark background satisfies it exactly as a card does. The game had finished correctly; the script reported an unreadable card. Completion was confirmed by capturing the window directly. The test now asks for a dark board and the absence of a white card panel, which separates the two states properly.' }]),
    p([{ text: 'Neither is a defect of the game, and neither is reported as one. ', italics: true },
       { text: 'They are recorded because this section argues that driving the real application finds what unit tests miss - and a harness that silently stops driving the game would have made that argument on false evidence.', italics: true }]),
    h('6.6.3 A second rendering defect, found the same way (#115)', HeadingLevel.HEADING_2),
    p([{ text: 'The No Answer button is not an isolated case, and that is what makes the argument of this section more than an anecdote. While checking #111 by hand in the running game on 25/11, Shafeek Saif saw a ' },
       { text: 'thin vertical bar drawn before wrapped English text', bold: true },
       { text: ' on the cards.' }]),
    p([{ text: 'Cause: ', bold: true },
       { text: 'UiKit.setWrapped always prefixed a wrapped label with the left-to-right mark (U+200E), which is there so a Hebrew player name keeps its left-to-right order. Swing’s HTML renderer paints that mark as a thin vertical bar when the text has no right-to-left letters, so every English label carried a stray bar.' }]),
    p([{ text: 'Fix (PR #115, merged 29/11): ', bold: true },
       { text: 'add the mark only when the text really needs bidi handling, using java.text.Bidi.requiresBidi. One line of View/components/UiKit.java; no Model, no Controller and no gameplay rule is touched.' }]),
    table([
        ['Regression test (UiKitWrapTest, 4 tests)', 'What it pins'],
        ['English text gets no left-to-right mark', 'the defect itself cannot come back'],
        ['Text starting with a Hebrew player name keeps the mark', 'the fix did not break the reason the mark was there'],
        ['An English sentence with a Hebrew name inside keeps the mark', 'the mixed case, which is the realistic one'],
        ['The mark is not doubled; empty and null text give an empty label', 'the guard and the boundary cases'],
    ], [55, 45]),
    p(''),
    p([{ text: 'These are the last four of the ' }, { text: `${SUITE}`, bold: true }, { text: ' tests. Like the No Answer defect, this one was invisible to every behavioural test – the label’s getText() was correct throughout – and it was found by a person looking at the running program. Two independent defects of the same kind in one iteration are the evidence behind the Iteration 3 action above.' }]),
    h('6.6.4 A third rendering defect, found the same way and now fixed (#119)', HeadingLevel.HEADING_2),
    p([{ text: 'The most visible of the three, and the only one found after the code freeze. ', bold: true },
       { text: 'On the frozen code the question card cut the end of the question text. Shafeek Saif found it on 30/11 by looking at the running game. It was taken as a release-blocking exception to the freeze and merged as #119 on 01/12.' }]),
    p([{ text: 'Cause. ', bold: true },
       { text: 'The card is a fixed-width BoxLayout column. The question text is a left-aligned wrapped label; the answer grid was a centred row. BoxLayout aligns children to one another, so a centred row beside a left-aligned one shifts the label right by half the difference. The card does not grow, so the surplus was never painted.' }]),
    p([{ text: 'Measured on the frozen code, laying the card out exactly as the overlay does:' }]),
    mono('Q-036  card=560x455  question.text width=294  preferred=500  CUT      (before #119)'),
    mono('Q-036  card=560x455  question.text width=502  preferred=500  FITS     (after  #119)'),
    p([{ text: 'The label was given 294 px where its text wraps at 500 px, so about two fifths of every line was lost.' }]),
    table([
        ['How far it reached', 'Measured'],
        ['Questions whose text was cut, reported by Shafeek Saif', '25 of the 36 course questions; 8 of the “The correct answer is” lines'],
        ['The same two tests run on the Product Owner’s machine', 'all 36 questions and all 36 correct-answer lines – the cut is font-metric and display dependent, so it could be worse on a grader’s machine than on the machine that found it'],
        ['Where a player met it', 'every question card, so every Medium and Hard game'],
    ], [30, 70]),
    p(''),
    ...figure('29_question_cut_in_running_game.png', 'BEFORE #119, in the running game: a Hard question reads “In the State design pattern, the behavior of an object when…” and stops'),
    ...figure('30_question_card_fixed_merged.png', 'AFTER #119, on the merged submitted code: the same kind of Medium question now reads in full and starts at the same left edge as the answers', 4.2),
    p([{ text: 'Why no test caught it. ', bold: true },
       { text: 'The same reason as the other two: the existing card tests give every component its own preferred size, which is exactly the condition under which this defect cannot appear. The card only misbehaves when it is given a fixed width and left to lay itself out, which is what the overlay does in the running game.' }]),
    p([{ text: 'The fix and its evidence. ', bold: true },
       { text: '#119 sets the answer grid and the No Answer row to the same left alignment as the question text – two lines of View/QuestionDialog.java – and adds QuestionCardTextTest. Verified independently before it merged: the suite went from 709/709 to 711/711, and with only the two production lines reverted exactly the two new tests failed and nothing else. It is in the code this report describes.' }]),
    h('6.6.5 A fourth, narrower cut: the answer button, now fixed (#123)', HeadingLevel.HEADING_2),
    p([{ text: 'One answer in the whole question bank did not fit its button, and it was the correct one. ', bold: true },
       { text: 'Measured across all 144 answers of the 36 questions, laid out as the overlay does: exactly one overflowed – answer A of Q-036, which needed 671 px of width in 462 px of room. Because it is the correct answer, a player who read it saw “…Validation: are we” and had to guess the rest. It was taken as a second focused exception to the code freeze and merged as #123 on 02/12.' }]),
    ...figure('32_q036_answer_cut_merged.png', 'BEFORE #123: the question reads in full after #119, but answer A still runs past the right edge of its button', 4.2),
    ...figure('33_q036_answer_fixed_merged.png', 'AFTER #123, on the submitted code: answer A breaks onto a second line and the correct answer reads in full; No Answer, the feedback and Continue are unchanged', 4.2),
    p([{ text: 'The fix. ', bold: true },
       { text: 'CustomButton gains an optional wrap width, so a long label breaks at spaces into lines and the button grows in height rather than width. The default is 0, which keeps the label on one line, so every button outside the answer grid takes the same code as before. QuestionDialog sets the wrap width on the four answer buttons only.' }]),
    table([
        ['Verified independently on the merged code', 'Result'],
        ['Full Java 17 suite', '717 / 717, 0 failed, 0 skipped, 0 aborted (61 containers)'],
        ['Answers measured / still overflowing', '144 / 0 (was 144 / 1)'],
        ['Questions with cut text, or a cut correct-answer line', '0 / 0'],
        ['Only the one call site reverted, the component kept', '716 passed, exactly 1 failed, naming exactly “Q-036 A”'],
        ['QuestionDialogTest, NoAnswerVisibilityTest, UiKitWrapTest', '23, 5, 4 – all unchanged'],
        ['Architecture.MvcDependencyTest', '4 / 4 – no MVC regression'],
    ], [52, 48]),
    p(''),
    p([{ text: 'One caution that survives the fix, and is kept on purpose. ', bold: true },
       { text: 'ModalOverlay clamps a card to the window height rather than scrolling it, and the taller card grows the worst case from 590 px to 668 px. Measured against the real window: at the default 1280x760 it fits with 31 px to spare, at 1280x728 it would be clipped by 1 px and at 1280x720 by 9 px. Only Q-036 reaches that height; no other answered card exceeds 667 px. So all 144 answers fit at the verified default window size, and on a screen short enough to shrink the window below about 756 px the one Q-036 card could lose its lower edge. Letting the overlay scroll a card that does not fit is an Iteration 3 change, not a freeze one.' }]),
    h('6.6.6 What the rendering defects have in common', HeadingLevel.HEADING_2),
    p([{ text: 'Four rendering defects in one iteration – an invisible button (#111), a stray bar before wrapped text (#115), a cut question (#119) and a cut answer (#123) – were all invisible to the automated suite and all found by a person looking at the running program. In each case the tests asserted behaviour, or sized each component on its own, and in each case the defect lives in what the layout actually paints. All four are fixed in the submitted code, each with a regression test that fails on the old code. That is the evidence behind the Iteration 3 action in 6.6, and it is a stronger argument than any one of them alone.' }]),
    h('6.7 Release checks', HeadingLevel.HEADING_2),
    p([{ text: 'The submission ZIP is built only by ' }, { text: 'tools/make_iteration2_zip.py', font: 'Consolas' },
       { text: '. It exports the versioned files, builds the JAR with --release 17, checks the manifest and that every class file is Java 17, runs the whole suite, and writes the ZIP with forward slashes under one top folder, printing the file count, the test count and the SHA-256. ' },
       { text: 'The script stops if any test failed or was aborted, or if no test ran at all', bold: true },
       { text: ' \u2013 that last case was found in review, because the JUnit launcher exits 0 on an empty run.' }]),
    p([{ text: 'The submitted archive. ', bold: true },
       { text: 'iteration2_Sharks.zip was built once, on 03/12/2026, by Rakan Ziyan from commit ' },
       { text: RELEASE, font: 'Consolas' },
       { text: ' \u2013 the merge of the last documentation pull request; no file under Iteration2/ outside docs/ has changed since the last production merge ' },
       { text: '898c81f', font: 'Consolas' },
       { text: ' (#123). That one file was copied to the second computer and checked with Get-FileHash before it was opened. It was not rebuilt there.' }]),
    table([
        ['', 'The submitted ZIP'],
        ['SHA-256', ZIP_SHA],
        ['Size and contents', '10,134,194 bytes; 214 files under the single top folder iteration2_Sharks/, no backslash in any entry, no build/ directory'],
        ['JAR', 'EducationalLudo.jar, 262,869 bytes, Main-Class: Controller.Main, all 152 class files at major version 61 (Java 17)'],
        ['Suite inside the unzipped copy', '717 / 717 on both computers, 0 failed, 0 skipped, 0 aborted'],
    ], [28, 72]),
    p(''),
    table([
        ['N2-06 check', 'Computer 1 \u2013 Rakan Ziyan (en-US, code page 1252)', 'Computer 2 \u2013 Mohamed Zereny (he-IL, code page 1255)'],
        ['SHA-256 before opening', 'recorded at the build', 'matches, on the received file and on the working copy'],
        ['1\u20133  Structure, manifest, suite', 'PASS \u2013 214 files, Java 17, 717/717', 'PASS \u2013 214 files, Java 17, 717/717 (Temurin 17.0.17+10)'],
        ['4  java -jar from a Hebrew-letter path', 'PASS', 'PASS \u2013 window opened, nothing on stderr'],
        ['5  Double-click run.bat', 'PASS, by hand, from a path without Hebrew letters', 'PASS \u2013 real File Explorer double-click, driven by script, from a plain path and from a Hebrew-letter path; repeated by hand by Mohamed Zereny'],
        ['6  Double-click EducationalLudo.jar', 'PASS, by hand, from a path without Hebrew letters', 'PASS \u2013 the same, both paths; repeated by hand by Mohamed Zereny'],
        ['7  Easy, Medium and Hard start and accept a roll', 'PASS, by hand', 'PASS, driven by script \u2013 every die result valid for its level'],
        ['8  A full game reaches the results screen', 'PASS, by hand', 'PASS, driven by script – a 2-player Medium game reached the results screen (25:27 of game time). All 12 cards met rendered in full: Easy, Medium and Hard questions, including Q-036 with its correct answer on two lines, and two surprises'],
        ['First game window after a double-click on the JAR (NFR-02)', 'under 1 s, stopwatch', '0.42\u20130.48 s over 6 runs, timed by script; by hand: almost immediate, not timed'],
    ], [28, 32, 40]),
    p(''),
    p([{ text: 'Who did what. ', bold: true },
       { text: 'On computer 1 the hand checks on the submitted file are Rakan Ziyan\u2019s. On computer 2 Mohamed Zereny repeated both double-click launches by hand, and the game opened almost immediately each time. Every check on computer 2 was also run by automation: genuine mouse and keyboard input on a real File Explorer window and the real game window, but with the clicks chosen by a script, not by a person. The copy of this report inside the ZIP reads TODO for the ZIP\u2019s own SHA-256 on purpose: an archive cannot contain its own checksum, so the value is given here, outside the ZIP.' }]),
    p([{ text: 'The release checks before the final build. ', bold: true },
       { text: 'The table below is the release verification run on the frozen production baseline ' },
       { text: 'fb6d66b', font: 'Consolas' },
       { text: ' on 29/11/2026, using that script. It is a ' },
       { text: 'verification artifact, not the submission file', bold: true },
       { text: ' – see the note after the table.' }]),
    table([
        ['Check', 'Result on the 29/11 verification build (fb6d66b)'],
        ['ZIP structure: one top folder, no backslash in any entry, no build/ directory', 'PASS – 176 files, all under iteration2_Sharks/, 0 entries containing a backslash, 0 build/ entries'],
        ['JAR manifest and Java 17 class files', 'PASS – Main-Class: Controller.Main, Created-By 17.0.17 (Eclipse Adoptium), all 155 class files at major version 61 (Java 17); JAR 263,954 bytes'],
        ['The whole suite inside the staged copy', 'PASS – 709/709, 0 failed, 0 skipped, 0 aborted'],
        ['java -jar by full path from a folder with Hebrew letters', 'PASS on the PRODUCT OWNER’S machine only (system locale he-IL, ANSI code page 1255) – extracted to a folder whose name is written entirely in Hebrew letters and started from there; the window opened and nothing was written to stderr. See the Hebrew-path note below: this does NOT hold on an en-US machine'],
        ['Double-click run.bat opens the game, with no console left behind', 'PASS on the PRODUCT OWNER’S machine by a REAL double-click: a File Explorer window was opened at the folder, run.bat located in its Items View through UI Automation, and double-clicked with the actual mouse. run.bat started javaw -jar EducationalLudo.jar and exited; 0 console processes belonging to the game were left behind. On the RELEASE MANAGER’S machine (en-US, cp1252) the first attempt from a Hebrew-letter folder opened nothing (#118 row 5)'],
        ['Double-click EducationalLudo.jar opens the game', 'PASS on the PRODUCT OWNER’S machine by a REAL double-click in the same way, on the full Hebrew-letter path (figure 18). FAILS on the RELEASE MANAGER’S machine from a Hebrew-letter path with “Unable to access jarfile” (#118 row 6); both pass there from a path with no Hebrew letters'],
        ['The corrected No Answer button renders', 'PASS – regression-tested (NoAnswerVisibilityTest, 5 tests) and confirmed on screen (figures 6 and 7)'],
        ['The corrected UiKit wrapped-label rendering', 'PASS – regression-tested (UiKitWrapTest, 4 tests) inside this build'],
        ['SHA-256 of the ZIP', 'b947c24f15380cd52245347ce14fe9a05e770f6edbe7d867e2d459b9ada16788 (3,077,774 bytes)'],
        ['Medium starts from this build and accepts rolls', 'PASS - a Medium game was started from this very ZIP on 29/11 and played on screen to the results screen'],
        ['Easy and Hard each start and accept a roll', 'PASS, but on the EARLIER CP1 artifact, by hand, on the Product Owner’s machine - not re-checked on this build'],
        ['A full game reaches the results screen', 'PASS on the earlier CP1 artifact, by hand; and on screen in the Hard run of 28/11 and the Medium run of 29/11'],
        ['A double-click by a PERSON rather than by UI Automation', 'Not done on this build. Done since on the SUBMITTED ZIP, by Rakan Ziyan on computer 1 and by Mohamed Zereny on computer 2 \u2013 see the tables above'],
        ['The whole checklist on a second physical computer', 'Not done on this build. Done since on the SUBMITTED ZIP \u2013 see the tables above'],
    ], [48, 52]),
    p(''),
    p([{ text: 'This is release verification, not the submission artifact. ', bold: true },
       { text: 'The script exports Iteration2, and Iteration2/docs/ is inside the ZIP, so a documentation merge changes the archive and its SHA-256. The hash above proves the code is releasable; it is not the hash of the file that will be submitted.' }]),
    p([{ text: 'The previous candidate is superseded twice over. ', bold: true },
       { text: 'The release manager built a candidate once from the code freeze (#118): SHA-256 3502cc5d…7e654b, 176 files, JAR 261,618 bytes, 709/709, with rows 1-8 passed on his machine. Two production merges have happened since – #119 and #123 – so that archive carries both the question-text cut and the answer-button cut, and its test count is 709 against the 717 of the submitted code. ' },
       { text: 'It must not be submitted.', bold: true },
       { text: ' The submitted archive is the 03/12 build from ' },
       { text: RELEASE, font: 'Consolas' },
       { text: ', described at the start of this section.' }]),
    p([{ text: 'Two builds of the same commit are two different files. ', bold: true },
       { text: 'The release manager’s JAR is 261,618 bytes and the Product Owner’s is 263,954 bytes from identical source, because the two machines used different JDK builds, and the ZIP also stores build timestamps. That is why the archive is built once by one person and copied, and never rebuilt to match a hash.' }]),
    ...figure('26_jar_dblclick_hebrew_path.png', 'The game running after a real mouse double-click on EducationalLudo.jar in a File Explorer window, from a folder whose path contains Hebrew letters'),
    h('6.7.1 Hebrew letters in the path: it depends on the machine, not on the game', HeadingLevel.HEADING_2),
    p([{ text: 'Two of us tested the same check and got opposite results, and the difference is worth stating precisely because it decides what a grader is told.' }]),
    table([
        ['', 'Product Owner’s machine', 'Release manager’s machine (#118)'],
        ['Windows', 'Windows 11 Pro 10.0.26200', 'Windows 11'],
        ['System locale', 'he-IL (Hebrew)', 'en-US'],
        ['ANSI code page', '1255 (Hebrew)', '1252 (Western European)'],
        ['java -jar, full path, Hebrew-letter folder', 'PASS – window opens, nothing on stderr', 'PASS (row 4, on 29/11 and on the submitted ZIP on 03/12)'],
        ['Double-click run.bat, Hebrew-letter folder', 'PASS', 'first attempt opened nothing'],
        ['Double-click EducationalLudo.jar, Hebrew-letter folder', 'PASS', 'FAIL – “Unable to access jarfile …???…”'],
        ['Both double-clicks, path with no Hebrew letters', 'PASS', 'PASS'],
    ], [30, 35, 35]),
    p(''),
    p([{ text: 'The cause is the system ANSI code page, not the game. ', bold: true },
       { text: 'The Windows Java launcher converts the path it is handed through the system ANSI code page. Code page 1255 contains the Hebrew letters, so the path survives and the JAR is found; code page 1252 does not, so the letters become question marks and the launcher reports a file it cannot open. Nothing in the program is involved – the same JAR, in the same ZIP, behaves differently on the two machines.' }]),
    p([{ text: 'What this means for the submission. ', bold: true },
       { text: 'The Iteration 1 sentence “start it with run.bat, because java -jar can fail from a Hebrew-letter path” is not enough, because on an en-US machine the run.bat double-click was unreliable from such a folder too. The honest instruction is the one added to the Iteration 2 README: ' },
       { text: 'unzip into a folder whose path contains no Hebrew letters', bold: true },
       { text: ', and then both run.bat and the JAR work on both machines. A grader’s machine is far more likely to be en-US than he-IL, so this note is not a footnote – it is the difference between the program starting and not starting.' }]),
    p([{ text: 'Which machines these results come from. ', bold: true },
       { text: 'The rows above are the Product Owner’s machine unless they name the release manager’s. These rows compare the two machines on earlier builds. The two-computer verification of the submitted file itself – the same file, checked by hash, on both – is the table at the start of section 6.7.' }]),
    p([{ text: 'One finding worth recording: a release ZIP cannot be rebuilt byte for byte.', bold: true },
       { text: ' Two of us built the ZIP from the same commit with the same script and got different SHA-256 values, for two independent reasons: the ZIP stores build timestamps, and the two JDKs produced JARs of different sizes (261,533 and 263,868 bytes) from identical source. So the final artifact is built ' },
       { text: 'once', bold: true },
       { text: ', its SHA-256 is recorded, and ' },
       { text: 'that same file', bold: true },
       { text: ' is copied to the second computer and checked with Get-FileHash before it is tested. Two rebuilds would be two different files, and the recorded hash would verify neither.' }]),
];

// ------------------------------------------------------------------ 7. Limitations
const s7 = [
    h('7. Known limitations and what is still to be verified', HeadingLevel.HEADING_1),
    p([{ text: 'Everything in sections 4 to 6 is measured. This section is what an examiner should treat as ' },
       { text: 'not', italics: true }, { text: ' yet evidenced, so that nothing above is read as more than it is.' }]),
    table([
        ['#', 'Open item', 'State'],
        ['0', 'Rendering defects found by looking at the running game', 'ALL FOUR ARE NOW FIXED in the submitted code, and this row is kept only so the sequence is visible. The invisible No Answer button (#111), the stray bar before wrapped English text (#115), the question-text cut that affected every question card (#119, a PO-approved exception to the freeze) and the answer-button cut of Q-036, the correct answer, 1 of 144 (#123, a second approved exception). Each has a regression test that fails on the old code. The one caution that survives is in 6.6.5: the taller Q-036 card fits the default 1280x760 window with 31 px to spare, and could lose its lower edge on a window below about 756 px.'],
        ['1', 'A complete Medium and Hard game played BY A PERSON, from the menu to the results screen, following the acceptance script', 'PARTLY CLOSED. A complete HARD game reached the results screen on 28/11, and a complete MEDIUM game reached it on 29/11, so both levels have now been played end to end on screen and the gap that said no Medium game had ever been completed is closed. But both chose their moves by script - automation-driven gameplay, real clicks on the real window, not a person judging the board. Rakan Ziyan played a full game by hand on computer 1 as part of the release checks, which is his evidence and is recorded under his name. The scripted M1/M2 human run of both levels is STILL TO BE DONE.'],
        ['2', 'The release checks on a second physical computer (N2-06 row 9)', 'DONE on 03/12 on a byte-identical copy of the submitted ZIP, checked by SHA-256 before it was opened: rows 1–8 PASS on computer 2 (section 6.7). On computer 2 the checks were run by automation – real mouse and keyboard input, clicks chosen by a script. Mohamed Zereny then repeated both double-click launches by hand on computer 2; the game opened almost immediately (not timed). The hand checks on computer 1, including both double-clicks and a full game, are Rakan Ziyan’s.'],
        ['3', 'A 30-square movement arising in a full game, timed on screen', 'STILL OPEN, but much better covered. The longest move measured inside a real game is now 24 steps at 2018 ms raw, about 1.80 s after subtracting roughly 220 ms of the measuring script\u2019s own click pacing; the median of 39 valid in-game measurements is 1439 ms raw. Because the animation budget saturates at ten steps, a 24-step and a 30-step move share exactly the same 1200 ms budget, so this is strong evidence - but it is an estimate with a stated correction, not a measured 30-step in-game pass, and it is not treated as one. A real-window harness measures a true 30-square move at about 1305 ms. What is open is the combination: 30 squares, in natural play, timed on screen, with a human stopwatch.'],
        ['4', 'The remaining surprise outcomes on screen', 'FIVE of the six have now been read on screen: Skip your next turn, Extra roll!, Push an opponent back, Three steps back, and Jump to the finish! (new on 29/11). The ONE still never seen on a screen is “Back to the castle”, a 10% draw. All six are drawn in the automated model runs, so this is a gap in on-screen evidence, not in coverage.'],
        ['5', 'Decision D1', 'OPEN, and not closable by the Product Owner alone: it needs the course staff’s answer on Q7/Q35, which the SRS cites by number without reproducing, and which nobody on this team has seen. On 29/11/2026 the Product Owner accepted the implemented rule FOR ITERATION 2 as it stands, measured against the written SRS: the code implements FR-19 including its unless clause, and no gameplay change is to be made for D1 this iteration. That acceptance is conditional and is NOT a closure of D1, and it is not a claim that the staff confirmed anything. D2 and D3 were decided on 21/11 and D4 and D5 ratified on 28/11, so D1 remains the only decision still open.'],
        ['6', 'A complete game played by a person rather than by a script', 'DONE BY RAKAN ZIYAN, by hand, on computer 1: N2-06 row 8 passed on the CP1 artifact, on 29/11 and on the submitted ZIP on 03/12. Every complete game on the Product Owner’s machine – the Hard game of 28/11, the Medium game of 29/11 and the row 8 game on the submitted ZIP – chose its moves by script. What is still not done is item 1: the written M1/M2 acceptance scripts, followed by a person on both Medium and Hard. CLOSED EARLIER: the FR-40 piece selection and a chained effect, shown in section 4.6 (figures 11 and 12).'],
    ], [5, 30, 65]),
    p(''),
    p([{ text: 'Carried over from Iteration 1, and now understood: ', bold: true },
       { text: 'on Windows, starting the JAR from a folder whose path contains Hebrew letters fails on a machine whose system ANSI code page has no Hebrew letters - an en-US machine, code page 1252 - and works on one that does, such as a he-IL machine on code page 1255. It is the Java launcher’s path conversion, not the program. The Iteration 1 advice “use run.bat” is NOT sufficient: on the en-US machine the run.bat double-click from such a folder was unreliable too. The instruction that holds on both machines, and the one in the Iteration 2 README, is to unzip into a folder whose path contains no Hebrew letters. See 6.7.1.' }]),
    p([{ text: 'The game history, the Game History screen and the administrator functions are Iteration 3 (FR-56 to FR-64).' }]),
];

// ------------------------------------------------------------------ 8. Repository
const s8 = [
    h('8. GitHub repository', HeadingLevel.HEADING_1),
    p('Repository: https://github.com/shafeekseef81-svg/Sharks'),
    p([{ text: 'The repository name carries the team name. The Iteration 2 code is in the folder ' },
       { text: 'Iteration2', font: 'Consolas' }, { text: ' on the branch ' },
       { text: 'iteration-2', font: 'Consolas' }, { text: ', at commit ' },
       { text: BASELINE, font: 'Consolas' },
       { text: '; the submitted ZIP was built from ' },
       { text: RELEASE, font: 'Consolas' },
       { text: ', the merge of the last documentation pull request. Every change was made on a feature branch and merged through a reviewed pull request; the branch is protected and requires an approval.' }]),
    p([{ text: 'The documents behind this report, all in ' }, { text: 'Iteration2/docs/', font: 'Consolas' }, { text: ':' }]),
    table([
        ['File', 'What it is'],
        ['N2-04_SystemReport.md', 'the full working source of this report, with the measurements in more detail'],
        ['T2-15_PO_Decisions.md', 'the Product Owner decision register, D1 to D5'],
        ['T2-15_AcceptancePlan.md, T2-15_ManualChecklist_CP1.md', 'the acceptance and manual test scripts'],
        ['N2-06_Release.md', 'the release checklist, including the two double-click checks and the second computer'],
        ['T2-14_RTM_Coverage.md', 'the requirements traceability snapshot'],
        ['evidence/', 'the screenshots used as figures in this report'],
    ], [38, 62]),
];

// ------------------------------------------------------------------ assemble
const doc = new Document({
    creator: 'Team Sharks',
    title: 'Educational Ludo \u2013 System Report \u2013 Iteration 2',
    description: 'Assignment 5, Iteration 2 system report, Team Sharks',
    styles: {
        default: {
            document: { run: { font: FONT, size: 22 } },
            heading1: { run: { font: FONT, size: 30, bold: true, color: ACCENT } },
            heading2: { run: { font: FONT, size: 25, bold: true, color: ACCENT } },
        },
    },
    sections: [{
        properties: {
            page: { margin: { top: convertInchesToTwip(0.9), bottom: convertInchesToTwip(0.9),
                left: convertInchesToTwip(1), right: convertInchesToTwip(1) } },
        },
        footers: {
            default: new Footer({
                children: [new Paragraph({
                    alignment: AlignmentType.CENTER,
                    bidirectional: false,
                    children: [new TextRun({
                        text: 'Team Sharks \u00b7 Iteration 2 System Report \u00b7 page ', font: FONT, size: 16, color: '808080',
                    }), new TextRun({ children: [PageNumber.CURRENT], font: FONT, size: 16, color: '808080' })],
                })],
            }),
        },
        children: [
            ...title, ...contents, ...s1, ...s2, ...s3, ...s4, ...s5, ...s6, ...s7, ...s8,
        ],
    }],
});

Packer.toBuffer(doc).then((buf) => {
    fs.writeFileSync(OUT, buf);
    console.log(`wrote ${OUT} (${buf.length} bytes), ${figureNo} figures, ${FINAL ? 'FINAL' : 'DRAFT'}`);
});
