#!/usr/bin/env python3
"""
Builds iteration3_report_Sharks.docx, deliverable 3 of Assignment 6 (task N3-05): the system report.

The brief (Exercise6-Iter3, section 3) asks for the same file as Iterations 1 and 2, continued with this
iteration's additions. So the report has two parts:
  - Part A is iteration2_report_Sharks.docx as submitted, unchanged, from its first numbered section onward
    (that report already continued the Iteration 1 report);
  - Part B is Iteration3/docs/N3-05_SystemReport.md, the Iteration 3 additions, 3(a) to 3(e), one section per
    member, unchanged in substance (Mohamed: T3-01, T3-03, T3-04; Rakan: T3-02, T3-07; Shafeek: T3-05).
The script only converts and assembles: nothing is invented, and every number is in one of the two sources.

Trial evidence and release evidence are kept apart. A draft (the default) says on its title page and in its first
section that its results come from PR branches and local trial integrations, and that the release candidate has
not yet been checked on two computers (T3-09, NFR-10). --final requires the real
release evidence, checked by the script (release_evidence): the ZIP itself, whose SHA-256 is computed here, and
the t3_09_results.md of at least two different computers, each confirming that SHA-256 with no unexpected
failure; plus --release, the manual checks 5-10. Without all of it, nothing is written.

Part A is inserted by Microsoft Word (through pywin32), which keeps that report's pictures, lists and tables as
they are; Word also fills in the contents and page numbers, and --pdf saves a PDF copy. --no-previous leaves
Part A out (a quick preview without Word); --final refuses it.

Run from the repository root on Windows with Word (Python 3.10+, python-docx, Pillow, pywin32):
    python tools/make_iteration3_report_docx.py [--date dd/mm/yyyy] [--out file] [--pdf]
    python tools/make_iteration3_report_docx.py --final --zip <iteration3_Sharks.zip>
        --results <computer 1>/t3_09_results.md --results <computer 2>/t3_09_results.md
        --release "<the manual checks 5-10 of T3-09, as recorded>"
"""
import argparse
import datetime
import hashlib
import re
import sys
from pathlib import Path

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt

sys.path.insert(0, str(Path(__file__).resolve().parent))
import make_tests_docx as base     # noqa: E402  the same Markdown, table and figure rendering as the tests report

ROOT = base.ROOT
SOURCE = ROOT / "Iteration3" / "docs" / "N3-05_SystemReport.md"
PREVIOUS = ROOT / "iteration2_report_Sharks.docx"
OUT = ROOT / "iteration3_report_Sharks.docx"
TEAM = "Mohamed Zereny, Rakan Ziyan, Shafeek Saif"
MARKER = "[[PART A: iteration2_report_Sharks]]"
MEMBER_TITLES = {0: "Mohamed's sections: the question database, the administrator login and question "
                    "management (T3-01, T3-03, T3-04)"}


def field(paragraph, instruction):
    """A Word field (TOC, PAGE) that Word fills in when it updates the document."""
    run = paragraph.add_run()
    for kind, text in (("begin", None), (None, instruction), ("separate", None), ("end", None)):
        if kind:
            el = OxmlElement("w:fldChar")
            el.set(qn("w:fldCharType"), kind)
            if kind == "begin":
                el.set(qn("w:dirty"), "true")
        else:
            el = OxmlElement("w:instrText")
            el.set(qn("xml:space"), "preserve")
            el.text = text
        run._r.append(el)


def parts(md):
    """Splits the source on its level-1 headings: [(title, lines)]. The first part is Mohamed's."""
    out = []
    for line in md.splitlines():
        if line.startswith("# "):
            out.append([line[2:].strip(), []])
        elif out:
            out[-1][1].append(line)
    return out


def render_part(doc, lines, number):
    """Renders one member's part; its level-2 headings become numbered subsections (B1.1, B1.2, ...)."""
    chunk, sub = [], 0
    for line in lines + ["## "]:
        if line.startswith("## "):
            base.render(doc, chunk, SOURCE.parent, heading_shift=0)
            chunk = []
            title = line[3:].strip()
            if title:
                sub += 1
                doc.add_heading(f"{number}.{sub} {title.replace('`', '')}", level=2)
        else:
            chunk.append(line)


def release_evidence(zip_path, results):
    """Checks the real release evidence for --final: (SHA-256, [(file, table lines)], problems).

    The ZIP's SHA-256 is computed here. Each results file is the t3_09_results.md that
    tools/t3_09_check_windows.ps1 saved on one computer (T3-09). Every file must report row 1 as
    "PASS: <this SHA-256>", have rows 2-4, have no FAIL other than "FAIL, as expected" and nothing
    "not run", and come from a different computer (row 0). At least two computers (NFR-10)."""
    problems = []
    if not zip_path or not zip_path.is_file():
        return None, [], [f"--zip: no release ZIP at {zip_path}"]
    sha = hashlib.sha256(zip_path.read_bytes()).hexdigest()
    if len(results) < 2:
        problems.append(f"--results: {len(results)} results file(s); NFR-10 needs two computers")
    tables, computers = [], {}
    for path in results:
        if not path.is_file():
            problems.append(f"--results: no file at {path}")
            continue
        lines = [l for l in path.read_text(encoding="utf-8-sig").splitlines() if l.startswith("|")]
        rows = {}
        for line in lines[2:]:
            cells = [c.strip() for c in line.strip().strip("|").split("|")]
            if len(cells) >= 3:
                rows.setdefault(cells[0], []).append(cells[2])
        name = path.name if path.name != "t3_09_results.md" else str(path)
        computer = (rows.get("0") or [""])[0]
        if not computer:
            problems.append(f"{name}: no row 0 (computer)")
        elif computer in computers:
            problems.append(f"{name}: row 0 is the same computer as {computers[computer]}")
        computers[computer] = name
        if (rows.get("1") or [""])[0] != f"PASS: {sha}":
            problems.append(f"{name}: row 1 is not 'PASS: {sha}' (the ZIP given with --zip)")
        problems += [f"{name}: no row {k}" for k in ("2", "3", "4") if k not in rows]
        for key, results_of_row in rows.items():
            for text in results_of_row:
                if (text.startswith("FAIL") and not text.startswith("FAIL, as expected")) \
                        or text.lower().startswith("not run"):
                    problems.append(f"{name}: row {key}: {text[:90]}")
        tables.append((name, lines))
    return sha, tables, problems


def build(args, sections):
    doc = Document()
    st = doc.styles["Normal"]
    st.font.name = "Calibri"
    st.font.size = Pt(10.5)
    for sec in doc.sections:
        sec.page_width, sec.page_height = Cm(21), Cm(29.7)     # A4, like iteration2_report_Sharks.docx, which this file continues
        sec.left_margin = sec.right_margin = Cm(2)
        foot = sec.footer.paragraphs[0]
        foot.alignment = WD_ALIGN_PARAGRAPH.CENTER
        base.add_runs(foot, "iteration3_report_Sharks  |  page ", size=9)
        field(foot, "PAGE")

    # Title page
    for _ in range(6):
        doc.add_paragraph()
    title = doc.add_paragraph()
    title.alignment = WD_ALIGN_PARAGRAPH.CENTER
    r = title.add_run("Sharks - Educational Ludo\nSystem Report - Iteration 3")
    r.bold, r.font.size, r.font.color.rgb = True, Pt(26), base.ACCENT
    for text in ("iteration3_report_Sharks  |  Assignment 6, deliverable 3  |  " + args.date,
                 TEAM,
                 "Continues iteration2_report_Sharks (Iterations 1 and 2) with the Iteration 3 additions",
                 "https://github.com/shafeekseef81-svg/Sharks"):
        par = doc.add_paragraph()
        par.alignment = WD_ALIGN_PARAGRAPH.CENTER
        base.add_runs(par, text, size=12)
    banner = doc.add_paragraph()
    banner.alignment = WD_ALIGN_PARAGRAPH.CENTER
    if args.final:
        base.add_runs(banner, "Final version, after the release check (T3-09).", size=11)
    else:
        base.add_runs(banner, "**DRAFT, not the submitted version.** Its Iteration 3 results come from PR branches "
                              "and local trial integrations. The release candidate has not yet been checked on two "
                              "computers (T3-09, NFR-10), so no result here is a release acceptance result.",
                      size=11)
    banner.runs[-1].add_break(WD_BREAK.PAGE)

    doc.add_heading("Contents", level=1)
    field(doc.add_paragraph(), 'TOC \\o "1-2" \\h \\z \\u')

    # About this report
    h = doc.add_heading("About this report and its evidence", level=1)
    h.paragraph_format.page_break_before = True
    for text in (
            "The assignment asks for the same report as in Iterations 1 and 2, continued with this iteration's "
            "additions. **Part A** is that report, iteration2_report_Sharks, exactly as submitted for Iteration 2: "
            "the whole game as it was then. **Part B** adds what Iteration 3 changed and added, in the required "
            "structure 3(a) to 3(e): how to run the system, the inputs, the expected results in different "
            "scenarios, what the user can do, and how we tested it.",
            "Part B has one section per developer, each written by its owner: B1 Mohamed, B2 Rakan, B3 Shafeek. "
            "Every status in a section is factual as of the date that section gives. Where Part B differs from "
            "Part A, Part B is the current behaviour."):
        base.add_runs(doc.add_paragraph(), text)
    doc.add_heading("Which results are which", level=2)
    if args.final:
        base.add_runs(doc.add_paragraph(),
                      f"**Release ZIP:** `{args.zip.name}`, SHA-256 `{args.sha256}` (computed from the file "
                      "when this report was built).")
        for name, lines in args.evidence:
            base.add_runs(doc.add_paragraph(), f"**Checks 0-4 by tools/t3_09_check_windows.ps1:** `{name}`")
            base.add_table(doc, lines)
        base.add_runs(doc.add_paragraph(), "**The other release checks (T3-09):** " + args.release.strip())
        base.add_runs(doc.add_paragraph(),
                      "Results in Part B marked as from a PR branch or a local integration are evidence from "
                      "development; the release checks above are the acceptance result.")
    else:
        for text in (
                "**Part A:** the Iteration 2 results, as submitted on 03/12/2026.",
                "**Trial evidence (Part B):** every test count, start-up time and screenshot comes from a PR "
                "branch, from CI, or from a local trial integration that was not pushed. Each one says which.",
                "**Release acceptance evidence:** not yet available. The release ZIP is built after the feature "
                "freeze (17/12) and checked by its SHA-256 on two computers (T3-09, NFR-10). macOS is checked "
                "only if a Mac is available (NFR-21). Those results replace this paragraph in the final version."):
            base.add_runs(doc.add_paragraph(style="List Bullet"), text)

    # Part A: filled in by Word
    h = doc.add_heading("Part A - The system after Iteration 2 (iteration2_report_Sharks, unchanged)", level=1)
    h.paragraph_format.page_break_before = True
    base.add_runs(doc.add_paragraph(),
                  "This part is iteration2_report_Sharks exactly as submitted for Iteration 2 on 03/12/2026, from "
                  "its section 1 to its section 8; its title page and contents are left out. Its section numbers, "
                  "figure numbers, dates and statuses are its own. Part B, after it, records what Iteration 3 "
                  "changed and added.")
    if args.no_previous:
        base.add_runs(doc.add_paragraph(), "**[Part A left out of this preview (--no-previous).]**")
    else:
        doc.add_paragraph(MARKER)

    # Part B: the members' sections, as written
    h = doc.add_heading("Part B - Iteration 3 additions", level=1)
    h.paragraph_format.page_break_before = True
    base.add_runs(doc.add_paragraph(),
                  "Source: Iteration3/docs/N3-05_SystemReport.md. Each section below is its owner's text, "
                  "converted to Word without changes in substance.")
    for i, (heading, lines) in enumerate(sections):
        number = f"B{i + 1}"
        title_text = MEMBER_TITLES.get(i, heading.replace("`", ""))
        doc.add_heading(f"{number}. {title_text}", level=1).paragraph_format.page_break_before = True
        render_part(doc, lines, number)
    return doc


def word_finish(out, previous, pdf):
    """Inserts Part A with Word, updates the contents and page numbers, and optionally saves a PDF."""
    import win32com.client
    word = win32com.client.DispatchEx("Word.Application")
    word.Visible, word.DisplayAlerts = False, 0
    try:
        src = word.Documents.Open(str(previous.resolve()), False, True)
        start = next((p.Range.Start for p in src.Paragraphs if p.OutlineLevel == 1), None)
        if start is None:
            raise SystemExit(f"No numbered section found in {previous.name}.")
        dst = word.Documents.Open(str(out.resolve()))
        target = dst.Content
        if not target.Find.Execute(MARKER):
            raise SystemExit("Part A marker not found.")
        target.Expand(4)                      # wdParagraph: the whole marker paragraph
        target.FormattedText = src.Range(start, src.Content.End).FormattedText
        src.Close(0)
        for toc in dst.TablesOfContents:
            toc.Update()
        dst.Fields.Update()
        pages = dst.ComputeStatistics(2)      # wdStatisticPages
        dst.Save()
        if pdf:
            dst.ExportAsFixedFormat(str(out.with_suffix(".pdf").resolve()), 17)   # wdExportFormatPDF
        dst.Close(0)
        return pages
    finally:
        word.Quit()


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--final", action="store_true")
    ap.add_argument("--release", default="", help="--final: the manual release checks 5-10 (T3-09), as recorded")
    ap.add_argument("--zip", type=Path, help="--final: the release ZIP that was checked")
    ap.add_argument("--results", type=Path, action="append", default=[],
                    help="--final: t3_09_results.md of one computer; give it once per computer (at least two)")
    ap.add_argument("--date", default=datetime.date.today().strftime("%d/%m/%Y"))
    ap.add_argument("--out", type=Path, default=OUT)
    ap.add_argument("--pdf", action="store_true", help="also save a PDF next to the .docx")
    ap.add_argument("--no-previous", action="store_true", help="leave Part A out (preview without Word)")
    args = ap.parse_args()
    if args.final:
        args.sha256, args.evidence, problems = release_evidence(args.zip, args.results)
        if not args.release.strip():
            problems.append("--release: the manual checks 5-10 of T3-09, as recorded")
        if problems:
            for p in problems:
                print("NO RELEASE EVIDENCE: " + p, file=sys.stderr)
            sys.exit("Not written: --final needs the real release evidence (--zip, --results from two computers, "
                     "--release). A draft never claims a release result.")
    if args.final and args.no_previous:
        sys.exit("Not written: the final report needs Part A (the brief asks for the same file, continued).")
    if not args.no_previous and not PREVIOUS.exists():
        sys.exit(f"Missing {PREVIOUS.name}.")

    md = SOURCE.read_text(encoding="utf-8")
    sections = parts(md)
    if len(sections) < 3:
        sys.exit(f"Expected Mohamed's, Rakan's and Shafeek's parts in {SOURCE.name}, found {len(sections)}.")
    doc = build(args, sections)
    for p in base.MISSING:
        print("MISSING FIGURE: " + p, file=sys.stderr)
    if args.final and base.MISSING:
        sys.exit("Not written: figures are missing.")
    doc.save(args.out)
    pages = None if args.no_previous else word_finish(args.out, PREVIOUS, args.pdf)
    figures = len(re.findall(r"^!\[", md, re.M))
    print(f"Wrote {args.out.name}: Part A {'left out' if args.no_previous else 'from ' + PREVIOUS.name}, "
          f"Part B {len(sections)} member sections and {figures} figures"
          + (f", {pages} pages" if pages else "") + ("" if args.final else " (DRAFT)"))


if __name__ == "__main__":
    main()
