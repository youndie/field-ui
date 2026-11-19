#!/usr/bin/env python3
"""B-02: fetch Roboto from google/fonts at one commit and cut its static instances.

    python3 -m venv .venv && .venv/bin/pip install fonttools==4.68.0
    .venv/bin/python scripts/fonts.py           # fetch, cut, write
    .venv/bin/python scripts/fonts.py --report  # print what the variable file carries, write nothing

The design draws in Roboto, variable (tokens.json `typography.family`), at weights 300, 400, 500
and 700 across its seven type roles. google/fonts publishes Roboto only as a variable font with
`wdth` and `wght`; a `wght` setting needs Android API 26, under which the file's default instance
draws, so a weight the kit asks for would silently fall back at minSdk 24 (research §1.6, D9). The
four weights are therefore cut here with fontTools' instancer, `wdth` pinned at its default. Roboto
is under the OFL with no Reserved Font Name, so the instances keep the family name; the OFL text
ships beside them.

Every fetched file is checked against `scripts/fonts.lock`, so a changed upstream file stops the
script instead of quietly changing the kit. The instances keep the upstream `head.modified`, so a
second run is byte-identical.
"""
import hashlib
import io
import pathlib
import sys
import urllib.request

from fontTools.ttLib import TTFont
from fontTools.varLib import instancer

# The google/fonts commit plakat-ui's and mutant-ui's fonts were read at; Roboto is in ofl/ there.
COMMIT = "2fe1e8c6b137fb13041a7cfca6fdcd8a910ea4dc"
BASE = f"https://raw.githubusercontent.com/google/fonts/{COMMIT}/ofl"
ROBOTO = "roboto/Roboto%5Bwdth%2Cwght%5D.ttf"
ROBOTO_OFL = "roboto/OFL.txt"
ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "field-core/src/commonMain/composeResources"
FONTS = RES / "font"
LICENCES = RES / "files/licences"
LOCK = ROOT / "scripts/fonts.lock"
# The weights of the seven type roles (tokens.json `typography.roles`).
STATICS = [
    (300, "roboto_light"),
    (400, "roboto_regular"),
    (500, "roboto_medium"),
    (700, "roboto_bold"),
]


def fetch(path: str) -> bytes:
    with urllib.request.urlopen(f"{BASE}/{path}") as r:
        return r.read()


def axes(font: TTFont) -> str:
    return ", ".join(f"{a.axisTag} {a.minValue:g}..{a.maxValue:g} (default {a.defaultValue:g})" for a in font["fvar"].axes)


def main() -> None:
    report = "--report" in sys.argv
    lock = {}
    if LOCK.exists():
        for line in LOCK.read_text().splitlines():
            digest, path = line.split("  ", 1)
            lock[path] = digest
    data = {}
    for path in (ROBOTO, ROBOTO_OFL):
        body = fetch(path)
        digest = hashlib.sha256(body).hexdigest()
        if path in lock and lock[path] != digest:
            sys.exit(f"{path}: upstream changed ({digest} != {lock[path]}); review it, then delete scripts/fonts.lock")
        lock[path] = digest
        data[path] = body

    if report:
        font = TTFont(io.BytesIO(data[ROBOTO]))
        print(f"{ROBOTO}: {len(data[ROBOTO])} bytes; axes {axes(font)}; {len(font.getBestCmap())} code points")
        return

    LOCK.write_text("".join(f"{d}  {p}\n" for p, d in sorted(lock.items())))
    FONTS.mkdir(parents=True, exist_ok=True)
    LICENCES.mkdir(parents=True, exist_ok=True)
    (LICENCES / "roboto-OFL.txt").write_bytes(data[ROBOTO_OFL])

    for weight, name in STATICS:
        variable = TTFont(io.BytesIO(data[ROBOTO]))
        modified = variable["head"].modified
        # Every axis but wght pinned at its default, so the instance is fully static.
        location = {a.axisTag: a.defaultValue for a in variable["fvar"].axes}
        location["wght"] = weight
        static = instancer.instantiateVariableFont(variable, location, updateFontNames=True)
        static["OS/2"].usWeightClass = weight
        static["head"].modified = modified
        static.recalcTimestamp = False
        out = io.BytesIO()
        static.save(out, reorderTables=True)
        (FONTS / f"{name}.ttf").write_bytes(out.getvalue())
        print(f"{name}.ttf  {location}  {len(out.getvalue())} bytes")


if __name__ == "__main__":
    main()
