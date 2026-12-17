"""Run: python Iteration3/docs/images/draw_wb_graphs_t305.py Iteration3/docs/images  (needs matplotlib).
Draws the control-flow graphs of Shafeek's White Box tests (T3-05, N3-04) for the Word report.
Same look as Rakan's draw_wb_graphs.py: the test case's path is blue (nodes and edges), the other edges are grey.
Decisions are diamonds and statements are boxes, as in the Mermaid graphs of T3-05_TestDesign.md.
Coordinates are in cm and the figure is drawn at its real size (about 15 cm wide), so it fits a Word page as is."""
import sys
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Polygon, FancyBboxPatch

BLUE, GREY, BLUE_FILL = "#1d4ed8", "#8a8a8a", "#dbeafe"
DW, DH = 4.2, 1.9       # diamond width and height (cm)
BH = 0.9                # box height (cm)
FONT = 8.5

# kind: "d" = decision (diamond), "b" = statement (box, with its width in cm)
GRAPHS = {
  "WB-S-01_games": dict(
    nodes={
      "D1":  ("d", (5.0,  0.0),  "D1\nlevel == null?"),
      "N1":  ("b", (11.6, 0.0),  "N1: return every game", 4.4),
      "D2":  ("d", (5.0, -2.7),  "D2\nanother game?"),
      "N4":  ("b", (11.6, -2.7), "N4: return the kept games", 5.2),
      "D3a": ("d", (5.0, -5.4),  "D3a\nlevel == null?"),
      "N2":  ("b", (11.6, -5.4), "N2: keep the game", 4.4),
      "D3b": ("d", (5.0, -8.1),  "D3b\ngame's level\n== level?"),
      "N3":  ("b", (5.0, -10.6), "N3: skip the game", 3.6),
    },
    # (from, to, label, label position, side of from, side of to, waypoints)
    edges=[
      ("D1", "N1", "T", "mid", "r", "l", []),
      ("D1", "D2", "F", "mid", "b", "t", []),
      ("D2", "D3a", "T", "mid", "b", "t", []),
      ("D2", "N4", "F", "mid", "r", "l", []),
      ("D3a", "N2", "T", "mid", "r", "l", []),
      ("D3a", "D3b", "F", "mid", "b", "t", []),
      ("D3b", "N2", "T", "mid", "r", "b", []),
      ("D3b", "N3", "F", "mid", "b", "t", []),
      ("N2", "D2", "next game", "mid", "t", "br", [(11.6, -4.1), (6.05, -4.1)]),
      ("N3", "D2", "next game", "left", "l", "l", [(1.0, -10.6), (1.0, -2.7)]),
    ],
    path_nodes={"D1", "D2", "D3a", "D3b", "N2", "N3", "N4"},
    path_edges={("D1", "D2"), ("D2", "D3a"), ("D2", "N4"), ("D3a", "D3b"), ("D3b", "N2"),
                ("D3b", "N3"), ("N2", "D2"), ("N3", "D2")}),
  "WB-S-02_emptyMessage": dict(
    nodes={
      "D1":  ("d", (5.0,  0.0),  "D1\nhistory could not\nbe read?"),
      "N1":  ("b", (11.4, 0.0),  "N1: 'could not be read'", 4.4),
      "D2a": ("d", (5.0, -2.7),  "D2a\nno level chosen?"),
      "N2":  ("b", (11.4, -4.05), "N2: 'No completed games yet.'", 5.4),
      "D2b": ("d", (5.0, -5.4),  "D2b\nhistory empty?"),
      "N3":  ("b", (5.0, -7.9),  "N3: 'No completed (level) games yet.'", 7.0),
    },
    edges=[
      ("D1", "N1", "T", "mid", "r", "l", []),
      ("D1", "D2a", "F", "mid", "b", "t", []),
      ("D2a", "N2", "T", "mid", "r", "l", [(8.0, -2.7), (8.0, -4.05)]),
      ("D2a", "D2b", "F", "mid", "b", "t", []),
      ("D2b", "N2", "T", "mid", "r", "l", [(8.0, -5.4), (8.0, -4.05)]),
      ("D2b", "N3", "F", "mid", "b", "t", []),
    ],
    path_nodes={"D1", "D2a", "D2b", "N3"},
    path_edges={("D1", "D2a"), ("D2a", "D2b"), ("D2b", "N3")}),
}


def anchor(node, side):
    """A point on the border of a node: t, b, l, r, or br (middle of a diamond's lower right side)."""
    kind, (x, y) = node[0], node[1]
    w, h = (DW, DH) if kind == "d" else (node[3], BH)
    if side == "br":
        return (x + w / 4, y - h / 4)
    return {"t": (x, y + h / 2), "b": (x, y - h / 2), "l": (x - w / 2, y), "r": (x + w / 2, y)}[side]


def draw(name, g, out):
    fig = plt.figure()
    ax = fig.add_axes([0, 0, 1, 1])
    ax.set_aspect("equal")
    ax.axis("off")
    xs, ys = [], []
    for key, node in g["nodes"].items():
        kind, (x, y), text = node[0], node[1], node[2]
        hit = key in g["path_nodes"]
        style = dict(fc=BLUE_FILL if hit else "white", ec=BLUE if hit else "#555", lw=1.8 if hit else 1.0, zorder=3)
        if kind == "d":
            ax.add_patch(Polygon([(x, y + DH / 2), (x + DW / 2, y), (x, y - DH / 2), (x - DW / 2, y)], closed=True, **style))
            xs += [x - DW / 2, x + DW / 2]; ys += [y - DH / 2, y + DH / 2]
        else:
            w = node[3]
            ax.add_patch(FancyBboxPatch((x - w / 2, y - BH / 2), w, BH, boxstyle="round,pad=0,rounding_size=0.15", **style))
            xs += [x - w / 2, x + w / 2]; ys += [y - BH / 2, y + BH / 2]
        ax.text(x, y, text, ha="center", va="center", fontsize=FONT, zorder=4, linespacing=1.15,
                fontweight="bold" if hit else "normal")
    for a, b, label, where, sa, sb, via in g["edges"]:
        hit = (a, b) in g["path_edges"]
        col, lw = (BLUE, 2.2) if hit else (GREY, 1.1)
        pts = [anchor(g["nodes"][a], sa)] + via + [anchor(g["nodes"][b], sb)]
        for (x1, y1), (x2, y2) in zip(pts[:-2], pts[1:-1]):
            ax.plot([x1, x2], [y1, y2], color=col, lw=lw, solid_capstyle="round", zorder=2)
        ax.annotate("", xy=pts[-1], xytext=pts[-2], zorder=2,
                    arrowprops=dict(arrowstyle="-|>", color=col, lw=lw, shrinkA=0, shrinkB=0, mutation_scale=12))
        xs += [p[0] for p in pts]; ys += [p[1] for p in pts]
        (x1, y1), (x2, y2) = pts[0], pts[1]
        rot = 0
        if where == "left":                      # along the long vertical segment of a loop drawn on the left
            (x1, y1), (x2, y2) = pts[1], pts[2]
            lx, ly, ha, rot = x1 - 0.3, (y1 + y2) / 2, "center", 90
            xs.append(lx - 0.3)
        elif x1 == x2:                           # vertical: label to the right of the middle
            lx, ly, ha = x1 + 0.18, (y1 + y2) / 2, "left"
        elif y1 == y2:                           # horizontal: label above the middle
            lx, ly, ha = (x1 + x2) / 2, y1 + 0.25, "center"
        else:                                    # sloped: label above and left of the middle, off the line
            lx, ly, ha = (x1 + x2) / 2 - 0.35, (y1 + y2) / 2 + 0.35, "center"
        ax.text(lx, ly, label, fontsize=FONT, color="#111" if hit else "#555", va="center", ha=ha, zorder=5, rotation=rot,
                fontweight="bold" if hit else "normal",
                bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.9))
    pad = 0.5
    x0, x1, y0, y1 = min(xs) - pad, max(xs) + pad, min(ys) - pad, max(ys) + pad
    ax.set_xlim(x0, x1); ax.set_ylim(y0, y1)
    fig.set_size_inches((x1 - x0) / 2.54, (y1 - y0) / 2.54)
    fig.savefig(out, dpi=300, facecolor="white")
    print(name, "%.1f x %.1f cm; at 15 cm wide: %.1f cm tall" % (x1 - x0, y1 - y0, 15 * (y1 - y0) / (x1 - x0)))


if __name__ == "__main__":
    for name, g in GRAPHS.items():
        draw(name, g, f"{sys.argv[1]}/{name}.png")
