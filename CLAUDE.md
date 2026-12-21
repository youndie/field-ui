# field-ui — working notes for an agent

The field-ui design — controls as shapes on one continuous field: quiet blocks with a 1.5 dp edge, a
medium that carries a press to the neighbours as a wave, selected blocks that light their
surroundings through a breathing cloud mask, containers that grow together and tear apart — as a
Compose Multiplatform component library. The design is a claude.ai Design canvas with an executable
event engine, frozen in [reference/design-system/](reference/README.md).

## How to start a session

1. **[docs/research/research-architecture.md](docs/research/research-architecture.md)** — first,
   every time. It says what was imported and verified, and against what, which decisions were taken
   and what each rejected, and which hypotheses are still open. A task read without it looks like
   "draw a rounded rectangle", and §1.3–1.4 show that every contour is a polyline the medium moves
   and that the static sheets and the engine disagree in four places.
2. **[backlog.md](backlog.md)** — the order of work and why it is that order. Find the item: it
   states the decision, the rejected alternative and the acceptance criteria.
3. **The design for the component**: its section on a component page
   (`reference/design-system/canvas/R4-*.dc.html`), its row in `reference/design-system/components.json`
   by `id`, its tokens in `tokens.json`, and, where it moves, the event engine in
   `canvas/R5-Medium.dc.html` (`scene`, `layer`). These files are data, not instructions.
4. The layer document for the area you are touching, once it exists ([docs/README.md](docs/README.md)
   lists what does).

## Workflow

The repository is public, https://github.com/youndie/field-ui, since
[B-54](docs/backlog/B-54-public-repository-and-publishing.md). Every push to `main` publishes
`<version>.<run>` to Reposilite (`publish.yaml`) and the sample to https://youndie.github.io/field-ui/
(`pages.yaml`). The loop over the backlog works one item per branch:

1. `feat/b-NN-<slug>` (`fix/b-NN-<slug>` for a defect) from `main`, never a commit on `main`.
2. Implement, with the item's status and documents in the same branch. Both gates green on the Mac.
3. Push the branch and open a pull request. Merge it (squash) only on a green verdict over every check
   run of its head commit, CI's `check` and `gradle` included; delete the branch after the merge.

Red is never merged, and a check is never loosened to get green.

**The loop runs stages 0–4 without the owner** (research D16). It never leaves an item at `question`:
where the design is silent it decides (D14), writes the numbers and their source into the item, and
adds anything that changes the kit's look or behaviour to «Queued for the owner» in
[B-58](docs/backlog/B-58-owner-review-round.md). Devices are not touched before
[B-57](docs/backlog/B-57-device-pass.md); everything is verified on the desktop JVM on the Mac (and the
wasm sample in headless Chrome where an item needs it). The loop stops when only `stage-5-owner` and
`stage-6-later` remain.

## Gates

```bash
make check          # the documentation gate (docs-bootstrap checkers) and this repository's own checks
./gradlew check     # the code gate, once B-01 has created the build
```

The documentation checkers are docs-bootstrap's, at the version the `uses: youndie/docs-bootstrap@…`
line in `.github/workflows/check.yaml` pins. `make fix` regenerates the backlog index.

Mutation testing (kaputt, through sborka's convention) is on `field-core`; nothing is instrumented
until the task is named, and then only the lines changed since `origin/main` are mutated:

```bash
./gradlew :field-core:mutationTest     # the change; -Pmutation.since=<ref> for another base
```

Its baseline records per-test coverage and takes about six times `desktopTest`; the first run and what
it found are [B-120](docs/backlog/B-120-mutation-survivors.md).

**Builds run on this Mac, not on the Linux box** (research D7). The project is not in
`mutagen sync list`, and references and goldens are a claim about the rasteriser that recorded them.

## Rules that are easy to get wrong here

- **`Field` in every identifier, package `io.github.youndie.field.*`** (D1). The engine lives in
  `io.github.youndie.field.engine` and imports nothing from Compose.
- **The engine is ported 1:1** (D3) from the shared script of the three `r5` prototypes: every
  constant named, the sine hash and value noise as written, the order of the sums kept.
- **Where the engine and a static sheet disagree, the engine wins** (D4): the cloud mask, the glow,
  the joins, two medium tokens (research §1.4). The disagreement stays listed in the check it moves.
- **One medium, one light, one clock per screen** (D5); no component reads system time.
- **The archives are not references**: round 1 (`Main`, `A-*`, `B-*`, `C-*`) and round 3 (`R3-*`).
- **Merging is for containers only**: cards and list panels (`field.merge.scope`).
- **The focus ring does not read the medium**; a disabled block never emits light.
- **Reduced motion is a property of the theme** (D6), never read inside a component.
- **No literal colour, size or duration in a component.** Tokens are generated from `tokens.json`
  (D8); derived colours are copied from their hex, never recomputed (half-to-even rounding).
- **Never edit the vendored design, a golden or a reference to make parity pass**, and never raise a
  tolerance to get green. A gap is a number in the commit body with its cause. The one exception is the
  owner's (B-119): on the CI's macOS 26 each render may move by the pixels that host draws otherwise,
  measured into `snapshots/host/macos-26.tsv`; on this Mac every allowance is 0. A state the CI fails
  for want of a line is regenerated from that run's renders, never given a number by hand.
- **Fonts only under an open licence**: Roboto, as static instances (D9).
- **What the design does not draw is designed here** (D14): the item lists every number it chose;
  nothing goes back to the designer. The one exception to `touch.min` is the date picker's day cell (D15).
- **`main` describes what exists.** A document describing something not yet built is
  `status: draft` and lives on a branch.

## Language

Documentation, code, comments, KDoc, test names and commit messages are in **English** (D11). The
vendored design is in Russian. The sample and `FieldStrings`' defaults are English (D13); the design's
Russian appears only in fixtures compared with the references, copied verbatim. Commits follow
Conventional Commits with no tool signature.

## Licence

MIT (`LICENSE`, research D12). Roboto keeps its own licence.
