"""Run: python Iteration3/docs/images/draw_wb_graphs.py Iteration3/docs/images  (needs matplotlib).
Draws the control-flow graphs of Rakan's White Box tests (N3-04) at a size that fits a Word page.
The test case's path is blue (nodes and edges); the other edges are grey."""
import sys
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Circle

BLUE, GREY = "#1d4ed8", "#8a8a8a"
DX, DY, R = 2.4, 1.75, 0.42          # cm between columns, rows; node radius (cm)

GRAPHS = {
  "WB-R1_append": dict(
    pos={1:(1,0),2:(1,1),3:(0,2),4:(1,3),5:(1,4),6:(0,5),7:(2,5),8:(2.7,6),9:(1,7),10:(1,8),11:(0,9),12:(2,9),13:(1,10)},
    edges=[(1,2,"E1",0),(2,3,"E2 T",0),(2,4,"E3 F",0),(3,4,"E4",0),(4,5,"E5",0),(5,6,"E6 T",0),(5,7,"E7 F",0),
           (6,9,"E8",0),(7,8,"E9 T",0),(7,9,"E10 F",0),(8,9,"E11",0),(9,10,"E12",0),(10,11,"E13 T",0),
           (10,12,"E14 F",0),(11,13,"E15",0),(12,13,"E16",0)],
    path=[1,2,3,4,5,7,8,9,10,12,13],
    labels={(7,9):(1.38,6.0,"right"),(8,9):(1.95,6.62,"left")}),
  "WB-R2_escape": dict(
    pos={1:(1,0),2:(1,1),3:(0.4,2),4:(0,3),5:(2,3)},
    edges=[(1,2,"E1",0),(2,3,"E2 T: no comma",0),(2,5,"E3 F: comma",0),(3,4,"E4 T: no quote",0),(3,5,"E5 F: quote",0)],
    path=[1,2,3,5],
    labels={(3,5):(1.15,2.72,"right")}),
  "WB-R3_gameOver": dict(
    pos={1:(1,0),2:(1,1),3:(0,2),4:(2,2),5:(1,3),6:(1,4),7:(0,5),8:(0,6),9:(0,7),10:(1,8)},
    edges=[(1,2,"E1",0),(2,3,"E2 T: already saved",0),(2,4,"E3 F: not saved yet",0),(3,5,"E4",0),(4,5,"E5",0),
           (5,6,"E6 pause",0),(6,7,"E7 T: still on the board",0),(6,10,"E8 F: board left",-0.5),(7,8,"E9",0),
           (8,9,"E10 T: save failed",0),(8,10,"E11 F: saved",0),(9,10,"E12",0)],
    path=[1,2,4,5,6,7,8,9,10],
    labels={(6,10):(2.1,6.0,"left"),(8,9):(-0.18,6.5,"right"),(8,10):(0.62,7.0,"left")}),
}

def draw(name, g, out):
    pos = {n:(x*DX, -y*DY) for n,(x,y) in g["pos"].items()}
    on = set(zip(g["path"], g["path"][1:]))
    xs=[p[0] for p in pos.values()]; ys=[p[1] for p in pos.values()]
    pad_l, pad_r, pad_v = 4.4, 4.4, 0.7
    w = max(xs)-min(xs)+pad_l+pad_r; h = max(ys)-min(ys)+2*pad_v
    fig = plt.figure(figsize=(w/2.54, h/2.54), dpi=300)
    ax = fig.add_axes([0,0,1,1]); ax.set_xlim(min(xs)-pad_l, max(xs)+pad_r); ax.set_ylim(min(ys)-pad_v, max(ys)+pad_v)
    ax.set_aspect("equal"); ax.axis("off")
    shrink = R/2.54*72 + 1
    for a,b,label,rad in g["edges"]:
        hit = (a,b) in on
        col = BLUE if hit else GREY
        ax.annotate("", xy=pos[b], xytext=pos[a], arrowprops=dict(arrowstyle="-|>", color=col, lw=2.2 if hit else 1.1,
                    shrinkA=shrink, shrinkB=shrink, mutation_scale=12, connectionstyle=f"arc3,rad={rad}"))
        if (a,b) in g.get("labels",{}):
            lx,ly,ha = g["labels"][(a,b)]
            ax.text(lx*DX, -ly*DY, label, fontsize=9, color="#111" if hit else "#555", va="center", ha=ha,
                    fontweight="bold" if hit else "normal", bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.85))
            continue
        (x1,y1),(x2,y2) = pos[a],pos[b]
        mx,my = (x1+x2)/2,(y1+y2)/2
        if rad: mx += rad*(y2-y1)/2*-1; my += rad*(x2-x1)/2
        side = 1 if x2 >= x1 else -1
        dx = 0.18 if x1 == x2 else 0.18*side
        ax.text(mx+dx, my, label, fontsize=9, color="#111" if hit else "#555", va="center",
                ha="left" if dx > 0 else "right", fontweight="bold" if hit else "normal",
                bbox=dict(boxstyle="round,pad=0.12", fc="white", ec="none", alpha=0.85))
    for n,(x,y) in pos.items():
        hit = n in g["path"]
        ax.add_patch(Circle((x,y), R, fc="#dbeafe" if hit else "white", ec=BLUE if hit else "#555", lw=1.8 if hit else 1.0, zorder=3))
        ax.text(x, y, f"N{n}", ha="center", va="center", fontsize=10, zorder=4, fontweight="bold" if hit else "normal")
    fig.savefig(out, dpi=300, facecolor="white", bbox_inches="tight", pad_inches=0.08)
    print(name, "%.1f x %.1f cm" % (w, h))

if __name__ == "__main__":
    for name, g in GRAPHS.items():
        draw(name, g, f"{sys.argv[1]}/{name}.png")
