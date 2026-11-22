#!/usr/bin/env python3
"""B-57: reads a device run's metrics.csv and scenes.csv and prints the per-scene table and the verdicts.

    python3 scripts/device_report.py logs/b-57/<run>
"""
import csv
import sys
from pathlib import Path

ANIMATING = {"Tap", "Wake", "Swell", "Control", "KitScroll"}
BREATHING = {"Breathe", "KitIdle"}
WAVE = {"Tap", "Wake", "Swell", "KitScroll"}


def pct(xs, q):
    if not xs:
        return float("nan")
    s = sorted(xs)
    return s[min(len(s) - 1, int((len(s) - 1) * q))]


def main(run: Path):
    rows = [r for r in csv.DictReader(l for l in open(run / "metrics.csv") if not l.startswith("#"))]
    header = [l.rstrip() for l in open(run / "metrics.csv") if l.startswith("#")]
    scenes = [r for r in csv.DictReader(l for l in open(run / "scenes.csv") if not l.startswith("#"))]
    print("\n".join(header))
    by = {}
    for r in rows:
        if r["scene"] in ("start", "between") or r["first"] == "1" or int(r["since_ns"]) < 0:
            continue
        by.setdefault(r["scene"], []).append(r)
    order = ["Blank", "Breathe", "Tap", "Wake", "Swell", "Control", "KitIdle", "KitScroll"]
    stats = {}
    print()
    per = next(int(l.split("seconds a scene:")[1]) for l in open(run / "scenes.csv") if "seconds a scene" in l)
    print("| Scene | frames/s | anim p50 | layout p50 | draw p50 | main p50 | main p95 | main p99 | render p50 | render p95 | GPU p50 | GPU p95 | missed vsyncs |")
    print("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
    for name in order:
        if name not in by and any(s["scene"] == name for s in scenes):
            print(f"| {name} | 0 | — | — | — | — | — | — | — | — | — | — | — |")
    for name in order:
        rs = by.get(name, [])
        if not rs:
            continue
        main_ = [(int(r["animation_ns"]) + int(r["layout_ns"]) + int(r["draw_ns"])) / 1e6 for r in rs]
        render = [(int(r["sync_ns"]) + int(r["command_ns"]) + int(r["swap_ns"])) / 1e6 for r in rs]
        gpu = [int(r["gpu_ns"]) / 1e6 for r in rs]
        missed = 0
        period = None
        rounds = {}
        for r in rs:
            rounds.setdefault(r["round"], []).append(int(r["vsync_ns"]))
        gaps = []
        for vs in rounds.values():
            vs.sort()
            gaps += [b - a for a, b in zip(vs, vs[1:])]
        period = pct(gaps, 0.5) / 1e6 if gaps else float("nan")
        if name in ANIMATING:
            missed = sum(1 for g in gaps if g > 1.5 * 16_666_667)
        n_rounds = len(rounds)
        secs = sum(1 for s in scenes if s["scene"] == name) * per
        fps = len(rs) / secs if secs else float("nan")
        share = missed / len(rs) * 100 if name in ANIMATING else float("nan")
        stats[name] = dict(main50=pct(main_, 0.5), main95=pct(main_, 0.95), render95=pct(render, 0.95), gpu95=pct(gpu, 0.95), missed=share)
        print(
            f"| {name} | {fps:.1f} | {pct([int(r['animation_ns'])/1e6 for r in rs], .5):.2f} | "
            f"{pct([int(r['layout_ns'])/1e6 for r in rs], .5):.2f} | {pct([int(r['draw_ns'])/1e6 for r in rs], .5):.2f} | {pct(main_, .5):.2f} | {pct(main_, .95):.2f} | {pct(main_, .99):.2f} | "
            f"{pct(render, .5):.2f} | {pct(render, .95):.2f} | {pct(gpu, .5):.2f} | {pct(gpu, .95):.2f} | "
            + (f"{missed} ({share:.2f} %)" if name in ANIMATING else "—")
            + " |"
        )
    print()
    th = [(s["scene"], s["thermal_start"], s["thermal_end"]) for s in scenes]
    print("thermal (start→end) max:", max(int(t[2]) for t in th))
    if "Control" in stats and "Tap" in stats:
        rise = stats["Control"]["main50"] - stats["Tap"]["main50"]
        ok = 4.5 <= rise <= 6.0
        print(f"control: main p50 rose by {rise:.2f} ms over Tap for 5.000 ms — {'the harness sees it' if ok else 'THE HARNESS DOES NOT SEE IT'}")
    for name in order:
        if name not in stats:
            continue
        s = stats[name]
        lines = []
        if name in BREATHING:
            lines.append(("main p95 < 4", s["main95"] < 4, s["main95"]))
        if name in WAVE:
            lines.append(("main p95 < 8", s["main95"] < 8, s["main95"]))
            lines.append(("missed < 1 %", s["missed"] < 1, s["missed"]))
        if name != "Control":
            lines.append(("render p95 < 8", s["render95"] < 8, s["render95"]))
        if s["gpu95"] > 16.7:
            lines.append(("GPU p95 < 16.7", False, s["gpu95"]))
        for what, ok, v in lines:
            print(f"verdict: {name} {what}: {v:.2f} — {'green' if ok else 'red'}")


if __name__ == "__main__":
    main(Path(sys.argv[1]))
