"""Run: python Iteration3/docs/images/draw_wb_graphs_t303.py Iteration3/docs/images  (needs matplotlib).
Draws the control-flow graphs of Mohamed's White Box tests (T3-03, N3-04) for the Word tests report.
The graphs are the Mermaid graphs of T3-03_TestDesign.md, node for node and edge for edge.
WB-M-01 and WB-M-02 test the same method, so they share one graph; each picture shows its own test path.
Same look as Rakan's draw_wb_graphs.py and Shafeek's draw_wb_graphs_t305.py: the test case's path is blue
(nodes and edges), the other edges are grey; decisions are diamonds, statements are boxes. The drawing code
follows Shafeek's script (#165). Coordinates are in cm and the figure is drawn at its real size."""
import sys
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Polygon, FancyBboxPatch

BLUE, GREY, BLUE_FILL = "#1d4ed8", "#8a8a8a", "#dbeafe"
DW, DH = 4.2, 1.9       # diamond width and height (cm)
BH = 0.9                # box height (cm)
FONT = 8.5

# AdminAuthenticator.login, lines 89-112 (WB-M-01, WB-M-02)
LOGIN_NODES = {
    "N1": ("b", (4.5, 0.0), "N1: now = clock", 3.6),
    "D1": ("d", (4.5, -2.3), "D1\nnow <\nlockedUntil?"),
    "N2": ("b", (11.5, -2.3), "N2: return LOCKED", 4.0),
    "N3": ("b", (4.5, -4.6), "N3: match = user & password", 5.4),
    "D2": ("d", (4.5, -6.9), "D2\nmatch?"),
    "N4": ("b", (11.5, -6.9), "N4: reset, session, return SUCCESS", 6.4),
    "N5": ("b", (4.5, -9.2), "N5: failures++", 3.2),
    "D3": ("d", (4.5, -11.5), "D3\nfailures >= 3?"),
    "N6": ("b", (11.5, -11.5), "N6: lock 30 s, return LOCKED", 5.4),
    "N7": ("b", (4.5, -13.9), "N7: return FAILED", 3.8),
    "N8": ("b", (11.5, -13.9), "N8: wipe password, exit", 4.8),
}
# (from, to, label, side of from, side of to, waypoints)
LOGIN_EDGES = [
    ("N1", "D1", "", "b", "t", []),
    ("D1", "N2", "T", "r", "l", []),
    ("D1", "N3", "F", "b", "t", []),
    ("N3", "D2", "", "b", "t", []),
    ("D2", "N4", "T", "r", "l", []),
    ("D2", "N5", "F", "b", "t", []),
    ("N5", "D3", "", "b", "t", []),
    ("D3", "N6", "T", "r", "l", []),
    ("D3", "N7", "F", "b", "t", []),
    ("N2", "N8", "", "r", "rd", [(16.3, -2.3), (16.3, -14.12)]),
    ("N4", "N8", "", "r", "ru", [(15.5, -6.9), (15.5, -13.68)]),
    ("N6", "N8", "", "b", "t", []),
    ("N7", "N8", "", "r", "l", []),
]

GRAPHS = {
    "WB-M-01_login": dict(
        nodes=LOGIN_NODES, edges=LOGIN_EDGES,
        # N1 -> D1 (F) -> N3 -> D2 (F) -> N5 -> D3 (T) -> N6 -> N8
        path_nodes={"N1", "D1", "N3", "D2", "N5", "D3", "N6", "N8"},
        path_edges={("N1", "D1"), ("D1", "N3"), ("N3", "D2"), ("D2", "N5"), ("N5", "D3"), ("D3", "N6"),
                    ("N6", "N8")}),
    "WB-M-02_lockedLogin": dict(
        nodes=LOGIN_NODES, edges=LOGIN_EDGES,
        # N1 -> D1 (T) -> N2 -> N8
        path_nodes={"N1", "D1", "N2", "N8"},
        path_edges={("N1", "D1"), ("D1", "N2"), ("N2", "N8")}),
    # PasswordPolicy.problem, lines 34-48 (WB-M-03)
    "WB-M-03_problem": dict(
        nodes={
            "D1": ("d", (4.5, 0.0), "D1\nnull or\nlength < 8?"),
            "N2": ("b", (11.5, 0.0), "N2: return TOO_SHORT", 4.4),
            "N3": ("b", (4.5, -2.4), "N3: letter = digit = false", 5.0),
            "D2": ("d", (4.5, -4.8), "D2\nanother\ncharacter?"),
            "N4": ("b", (11.5, -4.8), "N4: update letter, digit", 4.8),
            "D3": ("d", (4.5, -7.8), "D3\nno letter?"),
            "N5": ("b", (11.5, -7.8), "N5: return NO_LETTER", 4.6),
            "D4": ("d", (4.5, -10.4), "D4\ndigit?"),
            "N6": ("b", (11.5, -10.4), "N6: return null", 3.6),
            "N7": ("b", (4.5, -12.8), "N7: return NO_DIGIT", 4.4),
        },
        edges=[
            ("D1", "N2", "T", "r", "l", []),
            ("D1", "N3", "F", "b", "t", []),
            ("N3", "D2", "", "b", "t", []),
            ("D2", "N4", "T", "r", "l", []),
            ("N4", "D2", "next character", "b", "br", [(11.5, -6.2), (5.55, -6.2)]),
            ("D2", "D3", "F", "b", "t", []),
            ("D3", "N5", "T", "r", "l", []),
            ("D3", "D4", "F", "b", "t", []),
            ("D4", "N6", "T", "r", "l", []),
            ("D4", "N7", "F", "b", "t", []),
        ],
        # D1 (F) -> N3 -> [D2 (T) -> N4] x 8 -> D2 (F) -> D3 (T) -> N5
        path_nodes={"D1", "N3", "D2", "N4", "D3", "N5"},
        path_edges={("D1", "N3"), ("N3", "D2"), ("D2", "N4"), ("N4", "D2"), ("D2", "D3"), ("D3", "N5")}),
}


def anchor(node, side):
    """A point on the border of a node: t, b, l, r, ru/rd (right side, upper/lower third of a box),
    or br (middle of a diamond's lower right side)."""
    kind, (x, y) = node[0], node[1]
    w, h = (DW, DH) if kind == "d" else (node[3], BH)
    if side == "br":
        return (x + w / 4, y - h / 4)
    if side in ("ru", "rd"):
        return (x + w / 2, y + (0.22 if side == "ru" else -0.22))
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
            ax.add_patch(Polygon([(x, y + DH / 2), (x + DW / 2, y), (x, y - DH / 2), (x - DW / 2, y)], closed=True,
                                 **style))
            xs += [x - DW / 2, x + DW / 2]
            ys += [y - DH / 2, y + DH / 2]
        else:
            w = node[3]
            ax.add_patch(FancyBboxPatch((x - w / 2, y - BH / 2), w, BH, boxstyle="round,pad=0,rounding_size=0.15",
                                        **style))
            xs += [x - w / 2, x + w / 2]
            ys += [y - BH / 2, y + BH / 2]
        ax.text(x, y, text, ha="center", va="center", fontsize=FONT, zorder=4, linespacing=1.15,
                fontweight="bold" if hit else "normal")
    for a, b, label, sa, sb, via in g["edges"]:
        hit = (a, b) in g["path_edges"]
        col, lw = (BLUE, 2.2) if hit else (GREY, 1.1)
        pts = [anchor(g["nodes"][a], sa)] + via + [anchor(g["nodes"][b], sb)]
        for (x1, y1), (x2, y2) in zip(pts[:-2], pts[1:-1]):
            ax.plot([x1, x2], [y1, y2], color=col, lw=lw, solid_capstyle="round", zorder=2 if not hit else 2.5)
        ax.annotate("", xy=pts[-1], xytext=pts[-2], zorder=2 if not hit else 2.5,
                    arrowprops=dict(arrowstyle="-|>", color=col, lw=lw, shrinkA=0, shrinkB=0, mutation_scale=12))
        xs += [p[0] for p in pts]
        ys += [p[1] for p in pts]
        if not label:
            continue
        (x1, y1), (x2, y2) = pts[0], pts[1]
        if x1 == x2:                             # vertical: label to the right of the middle
            lx, ly, ha = x1 + 0.18, (y1 + y2) / 2, "left"
        else:                                    # horizontal: label above the middle
            lx, ly, ha = (x1 + x2) / 2, y1 + 0.25, "center"
        if via:                                  # a loop: label on its horizontal segment
            (x1, y1), (x2, y2) = pts[1], pts[2]
            lx, ly, ha = (x1 + x2) / 2, y1 - 0.3, "center"
        ax.text(lx, ly, label, fontsize=FONT, color="#111" if hit else "#555", va="center", ha=ha, zorder=5,
                fontweight="bold" if hit else "normal",
                bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.9))
    pad = 0.5
    x0, x1, y0, y1 = min(xs) - pad, max(xs) + pad, min(ys) - pad, max(ys) + pad
    ax.set_xlim(x0, x1)
    ax.set_ylim(y0, y1)
    fig.set_size_inches((x1 - x0) / 2.54, (y1 - y0) / 2.54)
    fig.savefig(out, dpi=300, facecolor="white")
    plt.close(fig)
    print(name, "%.1f x %.1f cm; at 15 cm wide: %.1f cm tall" % (x1 - x0, y1 - y0, 15 * (y1 - y0) / (x1 - x0)))


if __name__ == "__main__":
    for name, g in GRAPHS.items():
        draw(name, g, f"{sys.argv[1]}/{name}.png")
