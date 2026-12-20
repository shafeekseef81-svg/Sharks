#!/usr/bin/env python3
"""
Builds iteration3_tests_Sharks.docx, deliverable 4 of Assignment 6 (task N3-04, #147).

The content is each member's own test design, unchanged in substance:
  - Mohamed:  Iteration3/docs/T3-03_TestDesign.md   (WB-M-*, BB-M-*, JUnit on AdminAuthenticator)
  - Rakan:    Iteration3/docs/N3-04_Tests_Rakan.md  (WB-R*, BB-R*, JUnit on HistoryStore)
  - Shafeek:  Iteration3/docs/T3-05_TestDesign.md   (WB-S-*, BB-S-*, JUnit on GameHistoryQuery)
The script groups them as the brief asks (section 6): all White Box tests, then all Black Box tests,
then the JUnit tables, with a summary of the counts first. A member's text is copied as written; the
script only converts the Markdown to Word. Nothing is invented: the summary counts the tests found.

White Box control-flow graphs are pictures, never Mermaid source: a ```mermaid block is left out, and each
White Box test shows its graph as a picture. The picture is the one the member's document places after the
block; if it has none, the script uses Iteration3/docs/images/<test ID>_*.png (Mohamed's graphs, drawn by
Iteration3/docs/images/draw_wb_graphs_t303.py). A test without any picture is reported.
--final writes nothing, and exits with an error, if the report would be incomplete: fewer than 8 WB or 8 BB tests,
a member with fewer than 2 WB, 2 BB or 10 JUnit tests, a missing graph or figure, or designs read with --docs
(the final report is built only from the merged designs).
Every picture is 15 cm wide at most and never taller than the text area of the page.

Run from the repository root (Python 3.10+, python-docx, Pillow):
    python tools/make_tests_docx.py [--final] [--date dd/mm/yyyy] [--run "text of the last full run"]
                                    [--docs folder] [--out file]
--docs reads the three designs (and their images/) from another folder, for example a copy taken from the
PR branches before they are merged; the default is Iteration3/docs.
"""
import argparse
import datetime
import re
import sys
from pathlib import Path

from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
DOCS = ROOT / "Iteration3" / "docs"
OUT = ROOT / "iteration3_tests_Sharks.docx"
ACCENT = RGBColor(0x1F, 0x38, 0x64)
GRAPHS = DOCS / "images"          # fallback White Box graphs, named <test ID>_*.png
PICTURE_WIDTH_CM = 15.0
PICTURE_MAX_HEIGHT_CM = 21.0      # 2.54 cm top and bottom margins: 22.9 cm of text height on Letter, 24.6 cm on A4

MEMBERS = [
    ("Mohamed Zereny", "T3-03_TestDesign.md", "AdminAuthenticator"),
    ("Rakan Ziyan", "N3-04_Tests_Rakan.md", "HistoryStore"),
    ("Shafeek Saif", "T3-05_TestDesign.md", "GameHistoryQuery"),
]
MISSING = []                      # White Box tests left without a graph picture
PARTS = [("White Box", r"white box"), ("Black Box", r"black box"), ("JUnit", r"junit")]


# ------------------------------------------------------------------ Markdown parsing
def sections(md):
    """Splits a document on its level-2 headings: {heading: lines}. Text before the first one is 'intro'."""
    out, name = {"intro": []}, "intro"
    for line in md.splitlines():
        if line.startswith("## "):
            name = line[3:].strip()
            out[name] = []
        else:
            out[name].append(line)
    return out


def part_of(secs, pattern):
    for name, lines in secs.items():
        if re.match(pattern, name, re.I):
            return name, lines
    return None, []


# Without w:rtl, Word lays out a space between two Hebrew words left to right, so "משחק שרקים" reads reversed.
HEBREW = re.compile(r"([\u0590-\u05FF]+(?: +[\u0590-\u05FF]+)*)")
INLINE = re.compile(r"(\*\*[^*]+\*\*|`[^`]+`|\[[^\]]+\]\([^)]+\))")


def add_runs(par, text, size=10.5, bold=False, mono=False):
    for piece in INLINE.split(text):
        if not piece:
            continue
        b, m, t = bold, mono, piece
        if piece.startswith("**") and piece.endswith("**"):
            b, t = True, piece[2:-2].replace("`", "")      # code inside bold text: no stray backticks
        elif piece.startswith("`") and piece.endswith("`"):
            m, t = True, piece[1:-1]
        elif piece.startswith("[") and "](" in piece:
            t = piece[1:piece.index("](")]
        for part in HEBREW.split(t):      # a Hebrew phrase, inner spaces included, is one right-to-left run
            if not part:
                continue
            run = par.add_run(part)
            run.bold = b
            run.font.size = Pt(size)
            if m:
                run.font.name = "Consolas"
                run._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
            if HEBREW.fullmatch(part):
                run._element.get_or_add_rPr().append(OxmlElement("w:rtl"))


def shade(cell, hex_fill):
    tc = cell._element.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hex_fill)
    tc.append(shd)


def add_table(doc, rows):
    cells = [[c.strip() for c in r.strip().strip("|").split("|")] for r in rows]
    cells = [r for r in cells if not all(re.fullmatch(r":?-{2,}:?", c) for c in r)]
    width = max(len(r) for r in cells)
    table = doc.add_table(rows=0, cols=width)
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    for i, r in enumerate(cells):
        tr = table.add_row()
        tr_pr = tr._tr.get_or_add_trPr()
        no_split = OxmlElement("w:cantSplit")
        tr_pr.append(no_split)
        if i == 0:
            tr_pr.append(OxmlElement("w:tblHeader"))
        row = tr.cells
        for j in range(width):
            par = row[j].paragraphs[0]
            add_runs(par, r[j] if j < len(r) else "", size=9, bold=(i == 0))
            if i == 0:
                shade(row[j], "D9E2F3")
    doc.add_paragraph()


def add_figure(doc, path, caption):
    """A picture 15 cm wide, or less so that it is never taller than the text area; the caption stays with it."""
    with Image.open(path) as im:
        w, h = im.size
    if PICTURE_WIDTH_CM * h / w > PICTURE_MAX_HEIGHT_CM:
        doc.add_picture(str(path), height=Cm(PICTURE_MAX_HEIGHT_CM))
    else:
        doc.add_picture(str(path), width=Cm(PICTURE_WIDTH_CM))
    pic = doc.paragraphs[-1]
    pic.alignment = WD_ALIGN_PARAGRAPH.CENTER
    pic.paragraph_format.keep_with_next = True
    cap = doc.add_paragraph()
    add_runs(cap, caption, size=9)
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER


def with_graphs(lines):
    """White Box part: drops ```mermaid blocks and makes sure every test has its graph as a picture.

    A Mermaid block followed by a picture is just dropped. A Mermaid block without one is replaced by the
    fallback picture of that test. A test with no graph at all (it shares another test's method) gets its
    fallback picture before its coverage line. A test that ends up with no picture is listed in MISSING."""
    out, test, has_picture, i = [], None, False, 0

    def fallback():
        found = sorted(GRAPHS.glob(f"{test}_*.png")) if test else []
        if found:
            return f"![Control-flow graph of {test}, with the path of its test case in blue]({found[0].resolve()})"
        MISSING.append(test)
        return f"**[missing control-flow graph picture: {test}]**"

    def close():
        if test and not has_picture:
            out.append(fallback())

    while i < len(lines):
        s = lines[i].strip()
        if (m := re.match(r"^###\s+(WB-[A-Z0-9-]+)", s)):
            close()
            test, has_picture = m.group(1), False
        elif s.startswith("```mermaid"):
            i += 1
            while i < len(lines) and not lines[i].strip().startswith("```"):
                i += 1
            j = i + 1
            while j < len(lines) and not lines[j].strip():
                j += 1
            if not (j < len(lines) and lines[j].strip().startswith("![")):
                out.append(fallback())
                has_picture = True
            i += 1
            continue
        elif s.startswith("!["):
            has_picture = True
        elif s.startswith("- **Coverage type:**") and test and not has_picture:
            out.append(fallback())
            has_picture = True
        out.append(lines[i])
        i += 1
    close()
    return out


def render(doc, lines, base, heading_shift=0):
    """Renders Markdown lines: headings, paragraphs, lists, tables, code blocks and images."""
    i = 0
    while i < len(lines):
        line = lines[i]
        s = line.strip()
        if s.startswith("```"):
            code = []
            i += 1
            while i < len(lines) and not lines[i].strip().startswith("```"):
                code.append(lines[i])
                i += 1
            par = doc.add_paragraph()
            par.paragraph_format.left_indent = Cm(0.4)
            run = par.add_run("\n".join(code))
            run.font.name = "Consolas"
            run.font.size = Pt(8.5)
            i += 1
            continue
        if s.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                rows.append(lines[i])
                i += 1
            add_table(doc, rows)
            continue
        m = re.match(r"^(#{3,6})\s+(.*)", s)
        if m:
            level = min(len(m.group(1)) + heading_shift, 4)
            doc.add_heading(m.group(2).replace("`", ""), level=level)
        elif (img := re.match(r"!\[([^\]]*)\]\(([^)]+)\)", s)):
            path = (base / img.group(2)).resolve()
            if path.exists():
                add_figure(doc, path, img.group(1))
            else:
                add_runs(doc.add_paragraph(), f"[missing figure: {img.group(2)}]")
                MISSING.append(img.group(2))
        elif (li := re.match(r"^(\s*)([-*]|\d+\.)\s+(.*)", line)):
            depth = len(li.group(1)) // 2
            style = "List Number" if li.group(2)[0].isdigit() else ("List Bullet 2" if depth else "List Bullet")
            par = doc.add_paragraph(style=style)
            add_runs(par, li.group(3))
            if "control-flow graph" in li.group(3).lower() and li.group(3).rstrip("*").endswith(":"):
                par.paragraph_format.keep_with_next = True      # the "Control-flow graph:" line stays with it
        elif s in ("---", "") or s.startswith("<"):
            pass
        elif len(s) > 2 and s[0] == "_" and s[-1] == "_":
            par = doc.add_paragraph()
            add_runs(par, s[1:-1])
            for run in par.runs:
                run.italic = True
        else:
            par = doc.add_paragraph()
            add_runs(par, s)
            if "control-flow graph" in s.lower() and s.rstrip("*").endswith(":"):
                par.paragraph_format.keep_with_next = True
        i += 1


# ------------------------------------------------------------------ counting (for the summary)
def ids(lines, prefix):
    found = []
    for line in lines:
        m = re.match(r"^###\s+((?:WB|BB)-[A-Z0-9-]+)\s*[:.]?\s*(.*)", line.strip())
        if m and m.group(1).startswith(prefix):
            found.append((m.group(1), m.group(2)))
    return found


def junit_rows(lines):
    """Rows of the JUnit results table(s): the lines of a table whose first cell is a test ID."""
    rows = []
    for line in lines:
        s = line.strip()
        if s.startswith("|"):
            first = s.strip("|").split("|")[0].strip().strip("`*")
            if re.match(r"^(JU|HS|JU-[A-Z])[-A-Z0-9]*\d", first):
                rows.append(first)
    return rows


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--final", action="store_true")
    ap.add_argument("--date", default=datetime.date.today().strftime("%d/%m/%Y"))
    ap.add_argument("--run", default="", help="the last full test run, e.g. 'iteration-3 abc1234: 812/812'")
    ap.add_argument("--docs", type=Path, default=DOCS, help="folder with the three test designs")
    ap.add_argument("--out", type=Path, default=OUT)
    args = ap.parse_args()

    data = []
    for name, file, cls in MEMBERS:
        path = args.docs / file
        if not path.exists():
            sys.exit(f"Missing {path}: merge the member's PR first.")
        data.append((name, path, cls, sections(path.read_text(encoding="utf-8"))))

    doc = Document()
    st = doc.styles["Normal"]
    st.font.name = "Calibri"
    st.font.size = Pt(10.5)
    for sec in doc.sections:
        sec.page_width, sec.page_height = Cm(21), Cm(29.7)     # A4, like the system report it is submitted with
        sec.left_margin = sec.right_margin = Cm(2)

    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = title.add_run("Sharks - Educational Ludo\nIteration 3 Tests Report")
    r.bold, r.font.size, r.font.color.rgb = True, Pt(24), ACCENT
    sub = doc.add_paragraph()
    sub.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_runs(sub, "iteration3_tests_Sharks  |  Assignment 6, section 6  |  " + args.date, size=12)
    team = doc.add_paragraph()
    team.alignment = WD_ALIGN_PARAGRAPH.CENTER
    add_runs(team, "Mohamed Zereny, Rakan Ziyan, Shafeek Saif", size=12)
    if not args.final:
        banner = doc.add_paragraph()
        banner.alignment = WD_ALIGN_PARAGRAPH.CENTER
        add_runs(banner, "**DRAFT** - generated from the members' test designs on the branches under review; "
                         "the final version is built after every test PR is merged.", size=11)

    # 1. Summary
    doc.add_heading("1. Summary", level=1)
    add_runs(doc.add_paragraph(),
             "The brief requires 8 White Box tests and 8 Black Box tests for the group, at least 2 of each "
             "designed by every member, and for every member one class with at least 10 distinct JUnit tests. "
             "Each test below is the work of the developer named; its actual result is in the member's section.")
    rows = ["| Member | White Box | Black Box | JUnit class | JUnit tests |", "|---|---|---|---|---|"]
    totals = [0, 0, 0]
    problems = []                 # what makes the report incomplete; --final refuses to write it
    for name, path, cls, secs in data:
        wb = ids(part_of(secs, r"white box")[1], "WB")
        bb = ids(part_of(secs, r"black box")[1], "BB")
        ju = junit_rows(part_of(secs, r"junit")[1])
        totals[0] += len(wb)
        totals[1] += len(bb)
        totals[2] += len(ju)
        if len(wb) < 2 or len(bb) < 2 or len(ju) < 10:
            problems.append(f"{name}: {len(wb)} WB, {len(bb)} BB, {len(ju)} JUnit (at least 2, 2 and 10)")
        rows.append(f"| {name} | {len(wb)}: {', '.join(i for i, _ in wb)} | {len(bb)}: {', '.join(i for i, _ in bb)}"
                    f" | `{cls}` | {len(ju)} |")
    rows.append(f"| **Group** | **{totals[0]}** (required 8) | **{totals[1]}** (required 8) | 3 classes | **{totals[2]}** |")
    add_table(doc, rows)
    if args.run:
        add_runs(doc.add_paragraph(), "**Last full run of the automated tests:** " + args.run)

    # 2-4. The parts, grouped by kind
    for number, (label, pattern) in enumerate(PARTS, start=2):
        doc.add_heading(f"{number}. {label} tests", level=1).paragraph_format.page_break_before = True
        for name, path, cls, secs in data:
            heading, lines = part_of(secs, pattern)
            title = heading.replace("`", "") if label == "JUnit" and heading else label
            doc.add_heading(f"{name}: {title}", level=2)
            src = doc.add_paragraph()
            add_runs(src, f"Source: `Iteration3/docs/{path.name}` (author: {name}).", size=9)
            render(doc, with_graphs(lines) if label == "White Box" else lines, path.parent)

    doc.add_heading("5. AI assistance (academic disclosure)", level=1).paragraph_format.page_break_before = True
    add_runs(doc.add_paragraph(),
             "Each member's test design states its own AI assistance. This file was assembled from those "
             "designs by tools/make_tests_docx.py, written with Claude Code for Mohamed (Scrum Master, N3-04); "
             "the script changes only the format, not the content or the results. The control-flow graphs of "
             "Rakan's and Shafeek's White Box tests are their own pictures; Mohamed's three were drawn from the "
             "Mermaid graphs of his design by Iteration3/docs/images/draw_wb_graphs_t303.py, written with "
             "Claude Code for Mohamed after the drawing code of Shafeek's script.")

    if totals[0] < 8 or totals[1] < 8:
        problems.append(f"group: {totals[0]} WB and {totals[1]} BB (8 of each required)")
    if MISSING:
        problems.append("graphs or figures missing: " + ", ".join(MISSING))
    if args.final and args.docs.resolve() != DOCS.resolve():
        problems.append("--final reads only the merged designs in Iteration3/docs, not --docs")
    for p in problems:
        print("INCOMPLETE: " + p, file=sys.stderr)
    if args.final and problems:
        sys.exit("Not written: the final report would be incomplete.")
    doc.save(args.out)
    print(f"Wrote {args.out.name}: WB {totals[0]}, BB {totals[1]}, JUnit rows {totals[2]}"
          + (" (DRAFT, incomplete)" if problems else ""))


if __name__ == "__main__":
    main()
